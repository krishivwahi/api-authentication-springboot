package com.monocloud.backend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MonoCloudPropertiesTest {

    @Test
    void testGettersAndSetters() {
        MonoCloudProperties properties = new MonoCloudProperties();

        properties.setTenantDomain("https://test.monocloud.com");
        assertThat(properties.getTenantDomain()).isEqualTo("https://test.monocloud.com");

        properties.setAudience("test-api");
        assertThat(properties.getAudience()).isEqualTo("test-api");

        properties.setClientID("client-123");
        assertThat(properties.getClientID()).isEqualTo("client-123");

        properties.setClientSecret("secret-xyz");
        assertThat(properties.getClientSecret()).isEqualTo("secret-xyz");

        properties.setIntrospectJwtTokens(true);
        assertThat(properties.getIntrospectJwtTokens()).isTrue();

        properties.setEnableCaching(true);
        assertThat(properties.getEnableCaching()).isTrue();
    }
}
