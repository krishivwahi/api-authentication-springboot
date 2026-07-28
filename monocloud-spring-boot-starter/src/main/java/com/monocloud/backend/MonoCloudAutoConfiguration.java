package com.monocloud.backend;

import com.monocloud.backend.shared.CertificateBindingValidator;
import com.monocloud.backend.shared.DedupingOpaqueTokenIntrospector;
import com.monocloud.backend.shared.MonoCloudAudienceValidator;
import com.monocloud.backend.shared.MonoCloudCachingOpaqueTokenIntrospector;
import com.monocloud.backend.shared.clientauth.MonoCloudClientAuthentication;
import com.monocloud.backend.shared.MonoCloudJwtAuthenticationConverter;
import com.monocloud.backend.shared.MonoCloudTokenIntrospector;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.authentication.OpaqueTokenAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.web.client.RestClient;

@AutoConfiguration
@EnableConfigurationProperties(MonoCloudProperties.class)
public class MonoCloudAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public MonoCloudMetadataManager monoCloudMetadataManager(
        MonoCloudProperties properties,
        ObjectProvider<MonoCloudProviderMetadata> staticMetadataProvider,
        ObjectProvider<RestClient> restClientProvider
    ) {
        MonoCloudProviderMetadata staticMetadata = staticMetadataProvider.getIfAvailable();
        RestClient restClient = restClientProvider.getIfAvailable(RestClient::create);
        return new MonoCloudMetadataManager(properties.getTenantDomain(), restClient, staticMetadata);
    }

    @Bean
    @ConditionalOnMissingBean
    public JwtDecoder jwtDecoder(
        MonoCloudProperties properties,
        MonoCloudMetadataManager metadataManager,
        ObjectProvider<MonoCloudAuthOptionsCustomizer> customizers
    ) {
        customizers.orderedStream().forEach(c -> c.customize(properties));

        String jwksUri = metadataManager.getJwksUri();
        NimbusJwtDecoder jwtDecoder = NimbusJwtDecoder.withJwkSetUri(jwksUri)
            .jwtProcessorCustomizer(processor -> {
                processor.setJWSTypeVerifier(new com.nimbusds.jose.proc.DefaultJOSEObjectTypeVerifier<>(
                    com.nimbusds.jose.JOSEObjectType.JWT,
                    new com.nimbusds.jose.JOSEObjectType("at+jwt"),
                    new com.nimbusds.jose.JOSEObjectType("application/at+jwt"),
                    null
                ));
            })
            .build();

        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();

        if (properties.getClockSkew() != null) {
            validators.add(new JwtTimestampValidator(properties.getClockSkew()));
        } else {
            validators.add(new JwtTimestampValidator());
        }

        String issuer = metadataManager.getIssuer();
        if (issuer != null && !issuer.isBlank()) {
            validators.add(new JwtIssuerValidator(issuer));
        }

        if (properties.getAudience() != null && !properties.getAudience().isBlank()) {
            validators.add(new MonoCloudAudienceValidator(properties.getAudience()));
        }

        if (properties.getValidateCertificateBinding()) {
            validators.add(new CertificateBindingValidator(true));
        }

        jwtDecoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators));
        return jwtDecoder;
    }

    @Bean
    @ConditionalOnMissingBean
    public OpaqueTokenIntrospector opaqueTokenIntrospector(
        MonoCloudProperties properties,
        MonoCloudMetadataManager metadataManager,
        ObjectProvider<CacheManager> cacheManagerProvider,
        ObjectProvider<MonoCloudClientAuthentication> clientAuthProvider,
        ObjectProvider<RestClient> restClientProvider
    ) {
        String introspectionUri = metadataManager.getIntrospectionEndpoint();
        MonoCloudClientAuthentication clientAuth = clientAuthProvider.getIfAvailable();
        RestClient restClient = restClientProvider.getIfAvailable(RestClient::create);

        OpaqueTokenIntrospector introspector = new MonoCloudTokenIntrospector(
            introspectionUri,
            properties,
            clientAuth,
            restClient,
            "monocloud"
        );

        introspector = new DedupingOpaqueTokenIntrospector(introspector);

        if (properties.getEnableCaching()) {
            CacheManager cacheManager = cacheManagerProvider.getIfAvailable();
            introspector = new MonoCloudCachingOpaqueTokenIntrospector(introspector, cacheManager, properties);
        }

        return introspector;
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthenticationManagerResolver<HttpServletRequest> monoCloudAuthenticationManagerResolver(
        MonoCloudProperties properties,
        JwtDecoder jwtDecoder,
        OpaqueTokenIntrospector opaqueTokenIntrospector,
        ObjectProvider<BearerTokenResolver> bearerTokenResolverProvider
    ) {
        JwtAuthenticationProvider jwtProvider = new JwtAuthenticationProvider(jwtDecoder);
        jwtProvider.setJwtAuthenticationConverter(new MonoCloudJwtAuthenticationConverter(properties));

        AuthenticationManager jwtManager = jwtProvider::authenticate;

        OpaqueTokenAuthenticationProvider opaqueProvider = new OpaqueTokenAuthenticationProvider(opaqueTokenIntrospector);
        AuthenticationManager opaqueManager = opaqueProvider::authenticate;

        BearerTokenResolver bearerTokenResolver = bearerTokenResolverProvider.getIfAvailable();

        return new MonoCloudAuthenticationManagerResolver(
            jwtManager,
            opaqueManager,
            properties.getIntrospectJwtTokens(),
            bearerTokenResolver
        );
    }
}

