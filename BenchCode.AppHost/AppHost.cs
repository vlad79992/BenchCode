using Aspire.Hosting;
using Aspire.Hosting.Docker.Resources.ServiceNodes;
using Microsoft.Extensions.Hosting;
using Scalar.Aspire;

var builder = DistributedApplication.CreateBuilder(args);
var publishMode = builder.ExecutionContext.IsPublishMode;

// Docker Compose is the production deployment target. It is not started when using `aspire run`.
builder.AddDockerComposeEnvironment("compose");

var repositoryRoot = Path.GetFullPath(
    Path.Combine(builder.Environment.ContentRootPath, ".."));
var composeWebAppDirectory = Path.Combine(repositoryRoot, "BenchCode.ComposeWebApp");
var webRootDirectory = Path.Combine(repositoryRoot, "BenchCode.Gateway", "wwwroot");

// Keep the existing Kotlin/Wasm build for local Aspire development.
// In Publish mode, CI builds the same existing Dockerfile before `aspire publish`.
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

// During local development, keep using the launch profiles and the existing Aspire endpoints.
// During publishing, disable launch-profile/Kestrel endpoint discovery and expose only internal HTTP:8080.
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
    // Existing local-development flow: build WASM in a one-shot Docker build and
    // make Gateway wait until the files have been exported to wwwroot.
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

    var gatewayCertificatePath = builder.Configuration["Gateway:Certificate:Path"];
    if (!string.IsNullOrWhiteSpace(gatewayCertificatePath))
    {
        var gatewayCertificatePassword = builder.AddParameter("gateway-certificate-password", secret: true);
        gateway.WithEnvironment("Kestrel__Certificates__Default__Path", gatewayCertificatePath)
            .WithEnvironment("Kestrel__Certificates__Default__Password", gatewayCertificatePassword);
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
    // These are Aspire parameters. `aspire publish` writes the unresolved values
    // to the generated .env file; the release setup script fills the secrets.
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

    // AddContainerRegistry is currently experimental in Aspire 17.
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

    // Every .NET service listens on HTTP inside the Compose network.
    // Caddy is the only service with public ports and terminates HTTPS.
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

    // Mount the two production OpenIddict certificates into AuthService.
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

    // ProgramRunner controls the host Docker daemon to create isolated compiler
    // containers. This is intentionally only mounted in the production Compose output.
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

    // Caddy obtains and renews the public TLS certificate. It routes the OIDC
    // discovery/JWKS and token endpoint directly to AuthService; all other traffic
    // goes through the existing Gateway, so Program.cs files remain untouched.
    var caddy = builder.AddContainer("caddy", "caddy:2-alpine")
        .WithContainerNetworkAlias("benchcode.ru")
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
