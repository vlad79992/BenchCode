using System.Security.Cryptography.X509Certificates;

namespace BenchCode.Gateway;

internal sealed class ReloadableCertificateProvider : IDisposable
{
    private readonly string _certificatePath;
    private readonly string? _password;
    private readonly ILogger<ReloadableCertificateProvider> _logger;
    private readonly object _reloadLock = new();
    private readonly List<X509Certificate2> _retiredCertificates = [];
    private readonly Timer _reloadTimer;
    private readonly FileSystemWatcher _watcher;
    private X509Certificate2 _currentCertificate;
    private DateTime _lastWriteTimeUtc;
    private long _fileLength;
    private bool _disposed;

    public ReloadableCertificateProvider(
        string certificatePath,
        string? password,
        ILogger<ReloadableCertificateProvider> logger)
    {
        _certificatePath = Path.GetFullPath(certificatePath);
        _password = password;
        _logger = logger;
        _currentCertificate = LoadCertificate();
        UpdateFileSnapshot();
        _reloadTimer = new Timer(ReloadCertificate, null, Timeout.Infinite, Timeout.Infinite);

        var directory = Path.GetDirectoryName(_certificatePath)
                        ?? throw new InvalidOperationException("The certificate path has no parent directory.");
        _watcher = new FileSystemWatcher(directory, Path.GetFileName(_certificatePath))
        {
            NotifyFilter = NotifyFilters.LastWrite | NotifyFilters.Size | NotifyFilters.CreationTime | NotifyFilters.FileName
        };
        _watcher.Changed += OnCertificateFileChanged;
        _watcher.Created += OnCertificateFileChanged;
        _watcher.Deleted += OnCertificateFileChanged;
        _watcher.Renamed += OnCertificateFileChanged;
        _watcher.EnableRaisingEvents = true;
    }

    public X509Certificate2 GetCertificate()
    {
        lock (_reloadLock)
        {
            ObjectDisposedException.ThrowIf(_disposed, this);
            ReloadIfChanged();
            return _currentCertificate;
        }
    }

    private X509Certificate2 LoadCertificate()
    {
        var certificate = X509CertificateLoader.LoadPkcs12FromFile(_certificatePath, _password);
        if (!certificate.HasPrivateKey)
        {
            certificate.Dispose();
            throw new InvalidOperationException("The configured Gateway certificate has no private key.");
        }

        return certificate;
    }

    private void OnCertificateFileChanged(object sender, FileSystemEventArgs args)
    {
        try
        {
            _reloadTimer.Change(TimeSpan.FromMilliseconds(500), Timeout.InfiniteTimeSpan);
        }
        catch (ObjectDisposedException)
        {
        }
    }

    private void ReloadCertificate(object? state)
    {
        lock (_reloadLock)
        {
            if (!_disposed)
                ReloadIfChanged();
        }
    }

    private void ReloadIfChanged()
    {
        var file = new FileInfo(_certificatePath);
        file.Refresh();
        if (!file.Exists ||
            (file.LastWriteTimeUtc == _lastWriteTimeUtc && file.Length == _fileLength))
        {
            return;
        }

        try
        {
            var replacement = LoadCertificate();
            UpdateFileSnapshot(file);
            if (replacement.Thumbprint == _currentCertificate.Thumbprint)
            {
                replacement.Dispose();
                return;
            }

            var current = Interlocked.Exchange(ref _currentCertificate, replacement);
            _retiredCertificates.Add(current);
            _logger.LogInformation(
                "Reloaded Gateway TLS certificate {Thumbprint}, expires {NotAfterUtc}",
                replacement.Thumbprint,
                replacement.NotAfter.ToUniversalTime());
        }
        catch (Exception exception)
        {
            _logger.LogError(exception, "Failed to reload the Gateway TLS certificate from {CertificatePath}", _certificatePath);
        }
    }

    private void UpdateFileSnapshot(FileInfo? file = null)
    {
        file ??= new FileInfo(_certificatePath);
        file.Refresh();
        _lastWriteTimeUtc = file.LastWriteTimeUtc;
        _fileLength = file.Length;
    }

    public void Dispose()
    {
        _watcher.Dispose();
        lock (_reloadLock)
        {
            if (_disposed)
                return;

            _disposed = true;
            _reloadTimer.Dispose();
            _currentCertificate.Dispose();
            foreach (var certificate in _retiredCertificates)
                certificate.Dispose();
            _retiredCertificates.Clear();
        }
    }
}
