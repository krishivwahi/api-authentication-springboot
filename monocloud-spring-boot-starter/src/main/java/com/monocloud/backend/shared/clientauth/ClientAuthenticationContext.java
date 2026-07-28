package com.monocloud.backend.shared.clientauth;

import com.monocloud.backend.MonoCloudProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

public class ClientAuthenticationContext {

    private final MonoCloudProperties properties;
    private final HttpHeaders headers;
    private final MultiValueMap<String, String> formData;
    private final String registrationId;
    private final HttpServletRequest request;

    public ClientAuthenticationContext(MonoCloudProperties properties) {
        this(properties, new HttpHeaders(), new LinkedMultiValueMap<>(), "monocloud", null);
    }

    public ClientAuthenticationContext(
        MonoCloudProperties properties,
        HttpHeaders headers,
        MultiValueMap<String, String> formData
    ) {
        this(properties, headers, formData, "monocloud", null);
    }

    public ClientAuthenticationContext(
        MonoCloudProperties properties,
        HttpHeaders headers,
        MultiValueMap<String, String> formData,
        String registrationId,
        HttpServletRequest request
    ) {
        this.properties = properties != null ? properties : new MonoCloudProperties();
        this.headers = headers != null ? headers : new HttpHeaders();
        this.formData = formData != null ? formData : new LinkedMultiValueMap<>();
        this.registrationId = registrationId != null ? registrationId : "monocloud";
        this.request = request;
    }

    public MonoCloudProperties getProperties() {
        return properties;
    }

    public HttpHeaders getHeaders() {
        return headers;
    }

    public MultiValueMap<String, String> getFormData() {
        return formData;
    }

    public String getRegistrationId() {
        return registrationId;
    }

    public HttpServletRequest getRequest() {
        return request;
    }
}
