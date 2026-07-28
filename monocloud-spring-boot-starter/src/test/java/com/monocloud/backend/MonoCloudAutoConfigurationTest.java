package com.monocloud.backend;

import static org.assertj.core.api.Assertions.assertThat;

import com.monocloud.backend.shared.MonoCloudCachingOpaqueTokenIntrospector;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;

class MonoCloudAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withConfiguration(AutoConfigurations.of(MonoCloudAutoConfiguration.class))
        .withUserConfiguration(TestConfiguration.class);

    @Configuration
    static class TestConfiguration {

        @Bean
        public CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("monocloud-introspection");
        }

        @Bean
        public MonoCloudProviderMetadata staticMetadata() {
            MonoCloudProviderMetadata metadata = new MonoCloudProviderMetadata();
            metadata.setIssuer("https://test.monocloud.com");
            metadata.setJwksUri("https://test.monocloud.com/.well-known/jwks.json");
            metadata.setIntrospectionEndpoint("https://test.monocloud.com/oauth/introspect");
            metadata.setTokenEndpoint("https://test.monocloud.com/oauth/token");
            return metadata;
        }

        @Bean
        public JwtDecoder jwtDecoder() {
            return org.mockito.Mockito.mock(JwtDecoder.class);
        }
    }

    @Test
    void testAutoConfiguration_beansAreCreated() {
        contextRunner
            .withPropertyValues(
                "monocloud.auth.tenant-domain=https://test.monocloud.com",
                "monocloud.auth.audience=test-api",
                "monocloud.auth.client-id=client-123",
                "monocloud.auth.client-secret=secret-xyz"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(MonoCloudProperties.class);
                assertThat(context).hasSingleBean(MonoCloudMetadataManager.class);
                assertThat(context).hasSingleBean(JwtDecoder.class);
                assertThat(context).hasSingleBean(OpaqueTokenIntrospector.class);
                assertThat(context).hasSingleBean(AuthenticationManagerResolver.class);

                OpaqueTokenIntrospector introspector = context.getBean(OpaqueTokenIntrospector.class);
                assertThat(introspector).isNotInstanceOf(MonoCloudCachingOpaqueTokenIntrospector.class);
            });
    }

    @Test
    void testAutoConfiguration_withCachingEnabled_createsCachingIntrospector() {
        contextRunner
            .withPropertyValues(
                "monocloud.auth.tenant-domain=https://test.monocloud.com",
                "monocloud.auth.audience=test-api",
                "monocloud.auth.client-id=client-123",
                "monocloud.auth.client-secret=secret-xyz",
                "monocloud.auth.enable-caching=true"
            )
            .run(context -> {
                assertThat(context).hasSingleBean(OpaqueTokenIntrospector.class);

                OpaqueTokenIntrospector introspector = context.getBean(OpaqueTokenIntrospector.class);
                assertThat(introspector).isInstanceOf(MonoCloudCachingOpaqueTokenIntrospector.class);
            });
    }

    @Test
    void testDirectMethodCalls() {
        MonoCloudAutoConfiguration config = new MonoCloudAutoConfiguration();
        MonoCloudProperties props = new MonoCloudProperties();
        props.setTenantDomain("https://test.monocloud.com/");
        props.setClientID("client");
        props.setClientSecret("secret");

        MonoCloudMetadataManager metadataManager = new MonoCloudMetadataManager(props.getTenantDomain());
        org.springframework.beans.factory.ObjectProvider<Object> provider = new org.springframework.beans.factory.ObjectProvider<>() {
            @Override public Object getObject() { return null; }
            @Override public Object getObject(Object... args) { return null; }
            @Override public Object getIfAvailable() { return null; }
            @Override public Object getIfUnique() { return null; }
        };
        OpaqueTokenIntrospector introspector = config.opaqueTokenIntrospector(
            props,
            metadataManager,
            (org.springframework.beans.factory.ObjectProvider) provider,
            (org.springframework.beans.factory.ObjectProvider) provider,
            (org.springframework.beans.factory.ObjectProvider) provider
        );
        assertThat(introspector).isNotNull();
    }
}
