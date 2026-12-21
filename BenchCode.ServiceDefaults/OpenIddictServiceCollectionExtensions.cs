using OpenIddict.Validation.AspNetCore;
using OpenIddict.Validation;
using OpenIddict.Validation.SystemNetHttp;
using Microsoft.Extensions.Options;
using System.Net.Http;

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

                if (backchannelBaseAddress is not null)
                {
                    options.AddEventHandler<OpenIddictValidationEvents.ApplyConfigurationRequestContext>(
                        descriptor => descriptor
                            .UseSingletonHandler(provider =>
                                new ConfigurationBackchannelHandler(
                                    provider.GetRequiredService<IOptions<BackchannelOptions>>().Value))
                            .SetOrder(int.MaxValue - 150_001)
                            .SetType(OpenIddictValidationHandlerType.Custom));

                    options.AddEventHandler<OpenIddictValidationEvents.ApplyJsonWebKeySetRequestContext>(
                        descriptor => descriptor
                            .UseSingletonHandler(provider =>
                                new JsonWebKeySetBackchannelHandler(
                                    provider.GetRequiredService<IOptions<BackchannelOptions>>().Value))
                            .SetOrder(int.MaxValue - 150_001)
                            .SetType(OpenIddictValidationHandlerType.Custom));
                }
            });

        if (backchannelBaseAddress is not null)
        {
            services.Configure<BackchannelOptions>(options =>
            {
                options.PublicOrigin = issuer;
                options.InternalBaseAddress = backchannelBaseAddress;
            });
        }

        services.AddAuthorization();

        return services;
    }

    private sealed class BackchannelOptions
    {
        public Uri PublicOrigin { get; set; } = null!;
        public Uri InternalBaseAddress { get; set; } = null!;
    }

    private sealed class ConfigurationBackchannelHandler(BackchannelOptions options) :
        IOpenIddictValidationHandler<OpenIddictValidationEvents.ApplyConfigurationRequestContext>
    {
        public ValueTask HandleAsync(OpenIddictValidationEvents.ApplyConfigurationRequestContext context)
        {
            Rewrite(context.Transaction.GetHttpRequestMessage());
            return ValueTask.CompletedTask;
        }

        private void Rewrite(HttpRequestMessage? request)
        {
            var uri = request?.RequestUri;
            if (uri is not null &&
                uri.Scheme.Equals(options.PublicOrigin.Scheme, StringComparison.OrdinalIgnoreCase) &&
                uri.Host.Equals(options.PublicOrigin.Host, StringComparison.OrdinalIgnoreCase) &&
                uri.Port == options.PublicOrigin.Port)
            {
                request!.RequestUri = new UriBuilder(options.InternalBaseAddress)
                {
                    Path = uri.AbsolutePath,
                    Query = uri.Query
                }.Uri;
            }
        }
    }

    private sealed class JsonWebKeySetBackchannelHandler(BackchannelOptions options) :
        IOpenIddictValidationHandler<OpenIddictValidationEvents.ApplyJsonWebKeySetRequestContext>
    {
        public ValueTask HandleAsync(OpenIddictValidationEvents.ApplyJsonWebKeySetRequestContext context)
        {
            Rewrite(context.Transaction.GetHttpRequestMessage());
            return ValueTask.CompletedTask;
        }

        private void Rewrite(HttpRequestMessage? request)
        {
            var uri = request?.RequestUri;
            if (uri is not null &&
                uri.Scheme.Equals(options.PublicOrigin.Scheme, StringComparison.OrdinalIgnoreCase) &&
                uri.Host.Equals(options.PublicOrigin.Host, StringComparison.OrdinalIgnoreCase) &&
                uri.Port == options.PublicOrigin.Port)
            {
                request!.RequestUri = new UriBuilder(options.InternalBaseAddress)
                {
                    Path = uri.AbsolutePath,
                    Query = uri.Query
                }.Uri;
            }
        }
    }
}