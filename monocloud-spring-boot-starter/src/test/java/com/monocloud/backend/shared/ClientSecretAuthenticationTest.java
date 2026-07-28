package com.monocloud.backend.shared;

import static org.assertj.core.api.Assertions.assertThat;

import com.monocloud.backend.MonoCloudProperties;
import com.monocloud.backend.shared.clientauth.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

class ClientSecretAuthenticationTest {

    @Test
    void testPostAuthentication_addsFormData() {
        MonoCloudProperties props = new MonoCloudProperties();
        props.setClientID("client-123");
        props.setClientSecret("secret-xyz");

        HttpHeaders headers = new HttpHeaders();
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();

        ClientAuthenticationContext ctx = new ClientAuthenticationContext(props, headers, formData, "monocloud", null);

        ClientSecretAuthentication auth = ClientSecretAuthentication.post("client-123", "secret-xyz");
        auth.apply(ctx);

        assertThat(formData.getFirst("client_id")).isEqualTo("client-123");
        assertThat(formData.getFirst("client_secret")).isEqualTo("secret-xyz");
        assertThat(headers.containsKey("Authorization")).isFalse();
    }

    @Test
    void testBasicAuthentication_setsAuthorizationHeader() {
        MonoCloudProperties props = new MonoCloudProperties();
        props.setClientID("client-123");
        props.setClientSecret("secret-xyz");

        HttpHeaders headers = new HttpHeaders();
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();

        ClientAuthenticationContext ctx = new ClientAuthenticationContext(props, headers, formData, "monocloud", null);

        ClientSecretAuthentication auth = ClientSecretAuthentication.basic("client-123", "secret-xyz");
        auth.apply(ctx);

        assertThat(headers.containsKey("Authorization")).isTrue();
        assertThat(headers.getFirst("Authorization")).startsWith("Basic ");
    }
}
