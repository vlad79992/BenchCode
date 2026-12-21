using OpenIddict.Validation.AspNetCore;
using Microsoft.Extensions.Http;

namespace Microsoft.Extensions.DependencyInjection;

public static class OpenIddictServiceCollectionExtensions
{
    public static IServiceCollection AddOpenIddictTokenValidation(
        this IServiceCollection services,
        Uri issuer,
        string audience,
        Uri? backchannelBaseAddress = null)
    {
        ArgumentNullException.ThrowIfNull(issuer);
        ArgumentException.ThrowIfNullOrWhiteSpace(audience);

        if (!issuer.IsAbsoluteUri)
        {
            throw new ArgumentException("The issuer must be an absolute URI.", nameof(issuer));
        }

        services.AddAuthentication(options =>
            {
                options.DefaultAuthenticateScheme = OpenIddictValidationAspNetCoreDefaults.AuthenticationScheme;
                options.DefaultChallengeScheme = OpenIddictValidationAspNetCoreDefaults.AuthenticationScheme;
            });

        services.AddOpenIddict()
            .AddValidation(options =>
            {
                options.SetIssuer(issuer);
                options.AddAudiences(audience);
                options.UseSystemNetHttp();
                options.UseAspNetCore();
            });

        if (backchannelBaseAddress is not null)
        {
            services.ConfigureAll<HttpClientFactoryOptions>(options =>
                options.HttpMessageHandlerBuilderActions.Add(builder =>
                    builder.AdditionalHandlers.Add(
                        new BackchannelRewriteHandler(issuer, backchannelBaseAddress))));
        }

        services.AddAuthorization();

        return services;
    }

    private sealed class BackchannelRewriteHandler(Uri publicOrigin, Uri internalBase) : DelegatingHandler
    {
        protected override Task<HttpResponseMessage> SendAsync(
            HttpRequestMessage request,
            CancellationToken cancellationToken)
        {
            var uri = request.RequestUri;
            if (uri is not null &&
                uri.Scheme.Equals(publicOrigin.Scheme, StringComparison.OrdinalIgnoreCase) &&
                uri.Host.Equals(publicOrigin.Host, StringComparison.OrdinalIgnoreCase) &&
                uri.Port == publicOrigin.Port)
            {
                request.RequestUri = new UriBuilder(internalBase)
                {
                    Path = uri.AbsolutePath,
                    Query = uri.Query
                }.Uri;
            }

            return base.SendAsync(request, cancellationToken);
        }
    }
}