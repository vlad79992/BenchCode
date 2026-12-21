using System.Diagnostics;
using System.Runtime.InteropServices;
using Aspire.Hosting.Eventing;
using Microsoft.Extensions.Hosting;
using Scalar.Aspire;

var builder = DistributedApplication.CreateBuilder(args);
var repositoryRoot = Path.GetFullPath(
    Path.Combine(builder.Environment.ContentRootPath, ".."));
var composeWebAppDirectory = Path.Combine(repositoryRoot, "BenchCode.ComposeWebApp");
var webRootDirectory = Path.Combine(repositoryRoot, "BenchCode.Gateway", "wwwroot");
var composeWasmVariant = builder.Configuration["Compose:Variant"]
                             ?.Trim()
                             .ToLowerInvariant()
                         ?? (builder.Environment.IsDevelopment() ? "debug" : "release");

if (composeWasmVariant is not ("debug" or "release"))
{
    throw new InvalidOperationException(
        $"Unsupported Compose:Variant '{composeWasmVariant}'. Use 'debug' or 'release'.");
}

var composeWasmBuild = builder.AddExecutable(
    "compose-wasm-build",
    "docker",
    repositoryRoot,
    [
        "buildx",
        "build",
        "--progress=plain",
        "--file",
        Path.Combine(composeWebAppDirectory, "Dockerfile"),
        "--target",
        "frontend-export",
        "--build-arg",
        $"COMPOSE_WASM_VARIANT={composeWasmVariant}",
        "--output",
        $"type=local,dest={webRootDirectory}",
        composeWebAppDirectory
    ]);

var certbotEnabled = bool.TryParse(builder.Configuration["Certbot:Enabled"], out var configuredCertbotEnabled) &&
                     configuredCertbotEnabled;
var certbotDomain = builder.Configuration["Certbot:Domain"] ?? "benchcode.ru";
var certbotEmail = builder.Configuration["Certbot:Email"];
var certbotDataDirectory = Path.GetFullPath(
    builder.Configuration["Certbot:DataDirectory"] ??
    Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), ".benchcode", "certbot"));
var gatewayCertificatePath = builder.Configuration["Gateway:Certificate:Path"];

string? certbotEtcDirectory = null;
string? certbotVarDirectory = null;
if (certbotEnabled)
{
    if (string.IsNullOrWhiteSpace(certbotEmail))
        throw new InvalidOperationException("Certbot:Email must be configured when Certbot:Enabled is true.");

    if (string.IsNullOrWhiteSpace(certbotDomain) || certbotDomain.Contains('/'))
        throw new InvalidOperationException("Certbot:Domain must be a DNS name.");

    certbotEtcDirectory = Path.Combine(certbotDataDirectory, "etc");
    certbotVarDirectory = Path.Combine(certbotDataDirectory, "var");
    Directory.CreateDirectory(certbotEtcDirectory);
    Directory.CreateDirectory(certbotVarDirectory);

    if (string.IsNullOrWhiteSpace(gatewayCertificatePath))
        gatewayCertificatePath = Path.Combine(certbotDataDirectory, "gateway.pfx");
}

var postgres = builder.AddPostgres("postgres")
                      .WithImageTag("19.0")
                      .WithDataVolume();

var rabbitmq = builder.AddRabbitMQ("rabbitmq");

var authDb = postgres.AddDatabase("authdb");
var authService = builder.AddDotnetProject("auth", "../BenchCode.AuthService/BenchCode.AuthService.csproj")
    .WaitFor(authDb)
    .WithReference(authDb)
    .WithEnvironment("OpenIddict__Issuer", "https://localhost:7231/");
var authIssuer = authService.GetEndpoint("https");
authService.WithEnvironment("OpenIddict__Issuer", authIssuer);

var competitionsDb = postgres.AddDatabase("competitionsdb");

var programRunnerService = builder.AddDotnetProject("programRunner", "../BenchCode.ProgramRunnerService/BenchCode.ProgramRunnerService.csproj")
    .WaitFor(competitionsDb);

var competitionService = builder.AddDotnetProject("competition", "../BenchCode.CompetitionService/BenchCode.CompetitionService.csproj")
    .WaitFor(competitionsDb)
    .WithReference(competitionsDb)
    .WaitFor(rabbitmq)
    .WithReference(rabbitmq)
    .WaitFor(programRunnerService)
    .WithReference(programRunnerService);

var gateway = builder.AddDotnetProject("gateway", "../BenchCode.Gateway/BenchCode.Gateway.csproj")
    .WithReference(authService)
    .WithReference(competitionService)
    .WithEnvironment("OpenIddict__Issuer", authIssuer)
    .WaitForCompletion(composeWasmBuild);
gateway.WithEndpoint("https", endpoint =>
{
    endpoint.Port = 7443;
    endpoint.TargetPort = 7443;
    endpoint.TargetHost = "0.0.0.0";
    endpoint.IsProxied = false;
    endpoint.IsExternal = true;
});
gateway.WithEndpoint("http", endpoint => endpoint.IsExternal = false);

if (!string.IsNullOrWhiteSpace(gatewayCertificatePath))
{
    gatewayCertificatePath = Path.GetFullPath(gatewayCertificatePath);
    var gatewayCertificatePassword = builder.AddParameter("gateway-certificate-password", secret: true);
    gateway.WithEnvironment("Gateway__Certificate__Path", gatewayCertificatePath)
        .WithEnvironment("Gateway__Certificate__Password", gatewayCertificatePassword);

    if (certbotEnabled)
    {
        var certbotDirectory = Path.Combine(repositoryRoot, "BenchCode.Certbot");
        var certbotImage = "benchcode-certbot:local";
        var gatewayCertificateDirectory = Path.GetDirectoryName(gatewayCertificatePath)!;
        Directory.CreateDirectory(gatewayCertificateDirectory);

        // Docker keeps detached containers alive when the AppHost is stopped. Remove the
        // containers left by a previous run so the initial issuance can bind port 80 again.
        builder.Eventing.Subscribe<BeforeStartEvent>((_, _) =>
        {
            DockerContainers.TryRemoveAll("benchcode-certbot-issue", "benchcode-certbot-renewal");
            return Task.CompletedTask;
        });

        var certbotImageBuild = builder.AddExecutable(
            "certbot-image-build",
            "docker",
            repositoryRoot,
            [
                "build",
                "--progress=plain",
                "--file",
                Path.Combine(certbotDirectory, "Dockerfile"),
                "--tag",
                certbotImage,
                certbotDirectory
            ]);

        var dockerUserArguments = new List<string>();
        if (OperatingSystem.IsLinux())
        {
            dockerUserArguments.Add("--user");
            dockerUserArguments.Add($"{UnixIdentity.GetUserId()}:{UnixIdentity.GetGroupId()}");
        }

        var dockerVolumeArguments = new[]
        {
            "--volume", $"{certbotEtcDirectory}:/etc/letsencrypt",
            "--volume", $"{certbotVarDirectory}:/var/lib/letsencrypt",
            "--volume", $"{gatewayCertificateDirectory}:/cert-output"
        };
        var dockerEnvironmentArguments = new[]
        {
            "--env", "CERTBOT_DOMAIN",
            "--env", "CERTBOT_EMAIL",
            "--env", "PFX_PASSWORD",
            "--env", "PFX_FILE_NAME"
        };

        string[] certbotIssueArguments =
        [
            "run", "--rm", "--name", "benchcode-certbot-issue", "--publish", "80:8080",
            .. dockerUserArguments,
            .. dockerVolumeArguments,
            .. dockerEnvironmentArguments,
            certbotImage, "issue"
        ];

        var certbotIssue = builder.AddExecutable(
            "certbot-issue",
            "docker",
            repositoryRoot,
            certbotIssueArguments);
        certbotIssue.WithEnvironment("CERTBOT_DOMAIN", certbotDomain)
            .WithEnvironment("CERTBOT_EMAIL", certbotEmail)
            .WithEnvironment("PFX_PASSWORD", gatewayCertificatePassword)
            .WithEnvironment("PFX_FILE_NAME", Path.GetFileName(gatewayCertificatePath));
        certbotIssue.WaitForCompletion(certbotImageBuild);

        string[] certbotRenewArguments =
        [
            "run", "--rm", "--name", "benchcode-certbot-renewal", "--publish", "80:8080",
            .. dockerUserArguments,
            .. dockerVolumeArguments,
            .. dockerEnvironmentArguments,
            certbotImage, "renew"
        ];

        var certbotRenewal = builder.AddExecutable(
            "certbot-renewal",
            "docker",
            repositoryRoot,
            certbotRenewArguments);
        certbotRenewal.WithEnvironment("CERTBOT_DOMAIN", certbotDomain)
            .WithEnvironment("CERTBOT_EMAIL", certbotEmail)
            .WithEnvironment("PFX_PASSWORD", gatewayCertificatePassword)
            .WithEnvironment("PFX_FILE_NAME", Path.GetFileName(gatewayCertificatePath));
        certbotRenewal.WaitForCompletion(certbotImageBuild);
        certbotRenewal.WaitForCompletion(certbotIssue);

        gateway.WaitForCompletion(certbotIssue);
        gateway.WaitFor(certbotRenewal);
    }
}

authService.WithEnvironment("OpenApi__GatewayUrl", gateway.GetEndpoint("https"));
competitionService.WithEnvironment("OpenApi__GatewayUrl", gateway.GetEndpoint("https"));

if (builder.Environment.IsDevelopment())
{
    var scalar = builder.AddScalarApiReference(opt =>
    {
        opt.PreferHttpsEndpoint();
        opt.AllowSelfSignedCertificates();
    });

    scalar.WithApiReference(authService)
        .WithApiReference(competitionService);
    gateway.WithEnvironment("Cors__ScalarOrigin", scalar.GetEndpoint("http"));
}

builder.Build().Run();

internal static class UnixIdentity
{
    [DllImport("libc", EntryPoint = "getuid")]
    private static extern uint GetUid();

    [DllImport("libc", EntryPoint = "getgid")]
    private static extern uint GetGid();

    public static uint GetUserId() => GetUid();

    public static uint GetGroupId() => GetGid();
}

internal static class DockerContainers
{
    public static void TryRemoveAll(params string[] names)
    {
        try
        {
            var startInfo = new ProcessStartInfo("docker")
            {
                RedirectStandardOutput = true,
                RedirectStandardError = true,
                UseShellExecute = false,
                CreateNoWindow = true
            };
            startInfo.ArgumentList.Add("rm");
            startInfo.ArgumentList.Add("-f");
            foreach (var name in names)
                startInfo.ArgumentList.Add(name);

            using var process = Process.Start(startInfo);
            process?.WaitForExit();
        }
        catch (Exception)
        {
            // Docker may still be starting. The certbot resource reports the real error.
        }
    }
}