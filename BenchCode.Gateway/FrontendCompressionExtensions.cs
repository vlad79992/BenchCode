using System.IO.Compression;
using Microsoft.AspNetCore.ResponseCompression;
using Microsoft.AspNetCore.StaticFiles;

namespace BenchCode.Gateway;

public static class FrontendCompressionExtensions
{
    public static IServiceCollection AddFrontendCompression(this IServiceCollection services)
    {
        services.AddResponseCompression(options =>
        {
            options.EnableForHttps = true;
            options.Providers.Add<BrotliCompressionProvider>();
            options.Providers.Add<GzipCompressionProvider>();
            options.MimeTypes = ResponseCompressionDefaults.MimeTypes.Concat(new[] { "application/wasm" });
        });
        services.Configure<BrotliCompressionProviderOptions>(options =>
            options.Level = CompressionLevel.Optimal);
        services.Configure<GzipCompressionProviderOptions>(options =>
            options.Level = CompressionLevel.Optimal);

        return services;
    }

    public static WebApplication UseFrontendCompression(this WebApplication app)
    {
        var contentTypeProvider = new FileExtensionContentTypeProvider();
        contentTypeProvider.Mappings[".br"] = "application/octet-stream";
        contentTypeProvider.Mappings[".wasm"] = "application/wasm";

        app.UseWhen(
            context => !context.Request.Path.StartsWithSegments("/api") &&
                       !context.Request.Path.StartsWithSegments("/auth"),
            frontend => frontend.UseResponseCompression());
        app.UseDefaultFiles();
        app.Use(async (context, next) =>
        {
            var request = context.Request;
            if ((!HttpMethods.IsGet(request.Method) && !HttpMethods.IsHead(request.Method)) ||
                request.Path.StartsWithSegments("/api") ||
                request.Path.StartsWithSegments("/auth") ||
                !AcceptsBrotli(request))
            {
                await next();
                return;
            }

            var originalPath = request.Path;
            var assetPath = originalPath.Value;
            if (string.IsNullOrEmpty(assetPath) ||
                assetPath.EndsWith(".br", StringComparison.OrdinalIgnoreCase) ||
                !contentTypeProvider.TryGetContentType(assetPath, out _))
            {
                await next();
                return;
            }

            var compressedFile = app.Environment.WebRootFileProvider.GetFileInfo(
                $"{assetPath.TrimStart('/')}.br");
            if (!compressedFile.Exists || compressedFile.IsDirectory)
            {
                await next();
                return;
            }

            request.Path = new PathString($"{assetPath}.br");
            try
            {
                await next();
            }
            finally
            {
                request.Path = originalPath;
            }
        });
        app.UseStaticFiles(new StaticFileOptions
        {
            ContentTypeProvider = contentTypeProvider,
            OnPrepareResponse = fileContext =>
            {
                var response = fileContext.Context.Response;
                var path = fileContext.Context.Request.Path.Value;
                if (path is null)
                    return;

                var isBrotli = path.EndsWith(".br", StringComparison.OrdinalIgnoreCase);
                var originalPath = isBrotli ? path[..^3] : path;
                if (!contentTypeProvider.TryGetContentType(originalPath, out var contentType))
                    return;

                response.Headers.Vary = "Accept-Encoding";
                if (isBrotli)
                {
                    response.ContentType = contentType;
                    response.Headers.ContentEncoding = "br";
                }
            }
        });

        return app;
    }

    private static bool AcceptsBrotli(HttpRequest request) =>
        request.GetTypedHeaders().AcceptEncoding?.Any(encoding =>
            encoding.Value.ToString().Equals("br", StringComparison.OrdinalIgnoreCase) &&
            encoding.Quality.GetValueOrDefault(1) > 0) == true;
}
