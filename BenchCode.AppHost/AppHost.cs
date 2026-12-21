using System.Diagnostics;
using System.Runtime.InteropServices;
using Aspire.Hosting;
using Aspire.Hosting.Docker.Resources.ServiceNodes;
using Aspire.Hosting.Eventing;
using Microsoft.Extensions.Hosting;
using Scalar.Aspire;

var builder = DistributedApplication.CreateBuilder(args);
var publishMode = builder.ExecutionContext.IsPublishMode;

builder.AddDockerComposeEnvironment("compose");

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

var postgres = builder.AddPostgres("postgres")
                      .WithImageTag("19.0")
                      .WithDataVolume();

var rabbitmq = builder.AddRabbitMQ("rabbitmq");

var authDb = postgres.AddDatabase("authdb");
var competitionsDb = postgres.AddDatabase("competitionsdb");

var authService = builder.AddDotnetProject(
        "auth",
        "../BenchCode.AuthService/BenchCode.AuthService.csproj",
        options =>
        {
            options.ExcludeLaunchProfile = publishMode;
            options.ExcludeKestrelEndpoints = publishMode;
        })
    .WaitFor(authDb)
    .WithReference(authDb);

var programRunnerService = builder.AddDotnetProject(
    "programRunner",
    "../BenchCode.ProgramRunnerService/BenchCode.ProgramRunnerService.csproj",
    options =>
    {
        options.ExcludeLaunchProfile = publishMode;
        options.ExcludeKestrelEndpoints = publishMode;
    });

var competitionService = builder.AddDotnetProject(
        "competition",
        "../BenchCode.CompetitionService/BenchCode.CompetitionService.csproj",
        options =>
        {
            options.ExcludeLaunchProfile = publishMode;
            options.ExcludeKestrelEndpoints = publishMode;
        })
    .WaitFor(competitionsDb)
    .WithReference(competitionsDb)
    .WaitFor(rabbitmq)
    .WithReference(rabbitmq)
    .WaitFor(programRunnerService)
    .WithReference(programRunnerService);

var gateway = builder.AddDotnetProject(
        "gateway",
        "../BenchCode.Gateway/BenchCode.Gateway.csproj",
        options =>
        {
            options.ExcludeLaunchProfile = publishMode;
            options.ExcludeKestrelEndpoints = publishMode;
        })
    .WithReference(authService)
    .WithReference(competitionService);

if (!publishMode)
{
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

    gateway.WaitForCompletion(composeWasmBuild);

    authService.WithEnvironment("OpenIddict__Issuer", "https://localhost:7231/");

    var authIssuer = authService.GetEndpoint("https");

    authService.WithEnvironment("OpenIddict__Issuer", authIssuer);
    gateway.WithEnvironment("OpenIddict__Issuer", authIssuer);

    gateway.WithEndpoint("https", endpoint =>
    {
        endpoint.Port = 7443;
        endpoint.TargetPort = 7443;
        endpoint.TargetHost = "0.0.0.0";
        endpoint.IsProxied = false;
        endpoint.IsExternal = true;
    });

    gateway.WithEndpoint("http", endpoint => endpoint.IsExternal = false);

    // ===== certbot-блок из master, живёт только в run mode =====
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
}
else
{
    var publicDomain = builder.AddParameter("public-domain");
    var publicUrl = builder.AddParameter("public-url");
    var caddyTlsDirective = builder.AddParameter("caddy-tls-directive");

    var signingCertificatePassword = builder.AddParameter(
        "openiddict-signing-cert-password", secret: true);

    var encryptionCertificatePassword = builder.AddParameter(
        "openiddict-encryption-cert-password", secret: true);

    var imageTag = Environment.GetEnvironmentVariable("APP_VERSION");

    if (string.IsNullOrWhiteSpace(imageTag))
    {
        imageTag = "latest";
    }

#pragma warning disable ASPIRECOMPUTE003, ASPIREPIPELINES003

    var registry = builder.AddContainerRegistry("ghcr", "ghcr.io", "vlad79992");

    authService.WithContainerRegistry(registry)
        .WithRemoteImageName("benchcode-auth")
        .WithRemoteImageTag(imageTag);

    competitionService.WithContainerRegistry(registry)
        .WithRemoteImageName("benchcode-competition")
        .WithRemoteImageTag(imageTag);

    programRunnerService.WithContainerRegistry(registry)
        .WithRemoteImageName("benchcode-runner")
        .WithRemoteImageTag(imageTag);

    gateway.WithContainerRegistry(registry)
        .WithRemoteImageName("benchcode-gateway")
        .WithRemoteImageTag(imageTag);

#pragma warning restore ASPIRECOMPUTE003, ASPIREPIPELINES003

    authService.WithHttpEndpoint(name: "http", targetPort: 8080)
        .WithEndpoint("http", endpoint => endpoint.IsExternal = false)
        .WithEnvironment("ASPNETCORE_HTTP_PORTS", "8080")
        .WithEnvironment("ASPNETCORE_ENVIRONMENT", "Production")
        .WithEnvironment("ASPNETCORE_FORWARDEDHEADERS_ENABLED", "true")
        .WithEnvironment("OpenIddict__Issuer", publicUrl)
        .WithEnvironment("OpenIddict__Certificates__Signing__Path", "/certs/signing.pfx")
        .WithEnvironment("OpenIddict__Certificates__Signing__Password", signingCertificatePassword)
        .WithEnvironment("OpenIddict__Certificates__Encryption__Path", "/certs/encryption.pfx")
        .WithEnvironment("OpenIddict__Certificates__Encryption__Password", encryptionCertificatePassword);

    competitionService.WithHttpEndpoint(name: "http", targetPort: 8080)
        .WithEndpoint("http", endpoint => endpoint.IsExternal = false)
        .WithEnvironment("ASPNETCORE_HTTP_PORTS", "8080")
        .WithEnvironment("ASPNETCORE_ENVIRONMENT", "Production")
        .WithEnvironment("ASPNETCORE_FORWARDEDHEADERS_ENABLED", "true")
        .WithEnvironment("OpenApi__GatewayUrl", publicUrl);

    programRunnerService.WithHttpEndpoint(name: "http", targetPort: 8080)
        .WithEndpoint("http", endpoint => endpoint.IsExternal = false)
        .WithEnvironment("ASPNETCORE_HTTP_PORTS", "8080")
        .WithEnvironment("ASPNETCORE_ENVIRONMENT", "Production");

    gateway.WithHttpEndpoint(name: "http", targetPort: 8080)
        .WithEndpoint("http", endpoint => endpoint.IsExternal = false)
        .WithEnvironment("ASPNETCORE_HTTP_PORTS", "8080")
        .WithEnvironment("ASPNETCORE_ENVIRONMENT", "Production")
        .WithEnvironment("ASPNETCORE_FORWARDEDHEADERS_ENABLED", "true")
        .WithEnvironment("OpenIddict__Issuer", publicUrl)
        .WithEnvironment("SSL_CERT_FILE", "/certs/ca-bundle.crt");

    authService.PublishAsDockerComposeService((_, service) =>
    {
        service.Restart = "unless-stopped";

        service.AddVolume(new Volume
        {
            Name = "auth-signing-certificate",
            Type = "bind",
            Source = "./certs/signing.pfx",
            Target = "/certs/signing.pfx",
            ReadOnly = true
        });

        service.AddVolume(new Volume
        {
            Name = "auth-encryption-certificate",
            Type = "bind",
            Source = "./certs/encryption.pfx",
            Target = "/certs/encryption.pfx",
            ReadOnly = true
        });
    });

    competitionService.PublishAsDockerComposeService((_, service) =>
    {
        service.Restart = "unless-stopped";
    });

    programRunnerService.PublishAsDockerComposeService((_, service) =>
    {
        service.Restart = "unless-stopped";
        service.User = "0:0";

        service.AddEnvironmentalVariable(
            "DOCKER_HOST",
            "unix:///var/run/docker.sock");

        service.AddVolume(new Volume
        {
            Name = "program-runner-docker-socket",
            Type = "bind",
            Source = "/var/run/docker.sock",
            Target = "/var/run/docker.sock"
        });
    });

    gateway.PublishAsDockerComposeService((_, service) =>
    {
        service.Restart = "unless-stopped";

        service.AddVolume(new Volume
        {
            Name = "gateway-ca-bundle",
            Type = "bind",
            Source = "./certs/ca-bundle.crt",
            Target = "/certs/ca-bundle.crt",
            ReadOnly = true
        });
    });

    var caddy = builder.AddContainer("caddy", "caddy:2-alpine")
        .WithEnvironment("PUBLIC_DOMAIN", publicDomain)
        .WithEnvironment("CADDY_TLS_DIRECTIVE", caddyTlsDirective)
        .WaitFor(gateway)
        .WaitFor(authService);

    caddy.PublishAsDockerComposeService((_, service) =>
    {
        service.Restart = "unless-stopped";
        service.Ports = ["80:80", "443:443"];

        service.AddVolume(new Volume
        {
            Name = "caddyfile",
            Type = "bind",
            Source = "./Caddyfile",
            Target = "/etc/caddy/Caddyfile",
            ReadOnly = true
        });

        service.AddVolume(new Volume
        {
            Name = "caddy-data",
            Type = "bind",
            Source = "./caddy_data",
            Target = "/data"
        });

        service.AddVolume(new Volume
        {
            Name = "caddy-config",
            Type = "bind",
            Source = "./caddy_config",
            Target = "/config"
        });
    });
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
