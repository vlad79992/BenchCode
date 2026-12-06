using BenchCode.CompetitionService;
using BenchCode.CompetitionService.Services;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Hosting;
using Microsoft.Extensions.ServiceDiscovery;
using Microsoft.OpenApi;

var builder = WebApplication.CreateBuilder(args);

builder.AddNpgsqlDbContext<CompetitionDbContext>(connectionName: "competitionsdb");
builder.AddRabbitMQClient(connectionName: "rabbitmq");
builder.Services.Configure<SubmissionQueueOptions>(
    builder.Configuration.GetSection("RabbitMQ"));
builder.Services.Configure<SubmissionOutboxOptions>(
    builder.Configuration.GetSection("SubmissionOutbox"));
builder.Services.AddServiceDiscovery();
builder.Services.AddHttpClient<ISubmissionRunner, RunnerClient>(client =>
{
    client.BaseAddress = new Uri(builder.Configuration["Runner:Address"]!);
}).AddServiceDiscovery();
builder.Services.AddSingleton<ISubmissionQueue, SubmissionQueueClient>();
builder.Services.AddHostedService<FastCheckQueueWorker>();
builder.Services.AddHostedService<FullSubmissionQueueWorker>();
builder.Services.AddHostedService<SubmissionOutboxPublisher>();
builder.Services.AddControllers();
builder.Services.AddOpenApi(options =>
{
    options.AddDocumentTransformer((document, _, _) =>
    {
        var gatewayUrl = builder.Configuration["OpenApi:GatewayUrl"];
        if (Uri.TryCreate(gatewayUrl, UriKind.Absolute, out var gatewayUri))
        {
            document.Servers = [new OpenApiServer { Url = $"{gatewayUri.GetLeftPart(UriPartial.Authority)}/api" }];
        }

        return Task.CompletedTask;
    });
});

var app = builder.Build();

await using (var scope = app.Services.CreateAsyncScope())
{
    var db = scope.ServiceProvider.GetRequiredService<CompetitionDbContext>();
    await db.Database.EnsureCreatedAsync();
    await db.Database.ExecuteSqlRawAsync("""
        ALTER TABLE "Runs"
            ADD COLUMN IF NOT EXISTS "MemoryBytes" bigint NOT NULL DEFAULT 0;
        """);
    await db.Database.ExecuteSqlRawAsync("""
        ALTER TABLE "Submissions"
            ADD COLUMN IF NOT EXISTS "IsLate" boolean NOT NULL DEFAULT false;
        """);
}

if (app.Environment.IsDevelopment())
{
    app.MapOpenApi();
}

app.UseHttpsRedirection();
app.MapControllers();

app.Run();