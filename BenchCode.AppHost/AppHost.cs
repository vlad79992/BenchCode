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

builder.Build().Run();