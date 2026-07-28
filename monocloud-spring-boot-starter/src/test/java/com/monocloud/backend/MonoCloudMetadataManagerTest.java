package com.monocloud.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class MonoCloudMetadataManagerTest {

    @Test
    void testStaticMetadataMode() {
        MonoCloudProviderMetadata metadata = new MonoCloudProviderMetadata(
            "https://tenant.monocloud.com",
            "https://tenant.monocloud.com/.well-known/jwks.json",
            "https://tenant.monocloud.com/oauth/introspect",
            "https://tenant.monocloud.com/oauth/token",
            Map.of("introspection_endpoint", "https://mtls.tenant.monocloud.com/oauth/introspect")
        );

        MonoCloudMetadataManager manager = new MonoCloudMetadataManager(metadata);

        assertThat(manager.getIssuer()).isEqualTo("https://tenant.monocloud.com");
        assertThat(manager.getJwksUri()).isEqualTo("https://tenant.monocloud.com/.well-known/jwks.json");
        assertThat(manager.getIntrospectionEndpoint()).isEqualTo("https://tenant.monocloud.com/oauth/introspect");
        assertThat(manager.getTokenEndpoint()).isEqualTo("https://tenant.monocloud.com/oauth/token");
        assertThat(manager.getMtlsEndpointAliases()).containsEntry("introspection_endpoint", "https://mtls.tenant.monocloud.com/oauth/introspect");
    }

    @Test
    void testFallbackUrlGeneration_whenServerUnreachable() {
        MonoCloudMetadataManager manager = new MonoCloudMetadataManager("https://unreachable.monocloud.com");

        assertThat(manager.getIssuer()).isEqualTo("https://unreachable.monocloud.com");
        assertThat(manager.getJwksUri()).isEqualTo("https://unreachable.monocloud.com/.well-known/jwks.json");
        assertThat(manager.getIntrospectionEndpoint()).isEqualTo("https://unreachable.monocloud.com/oauth/introspect");
        assertThat(manager.getTokenEndpoint()).isEqualTo("https://unreachable.monocloud.com/oauth/token");
    }
}
