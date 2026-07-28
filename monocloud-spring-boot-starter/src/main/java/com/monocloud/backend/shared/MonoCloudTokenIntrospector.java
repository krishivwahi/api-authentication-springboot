package com.monocloud.backend.shared;

import com.monocloud.backend.MonoCloudProperties;
import com.monocloud.backend.shared.clientauth.*;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.security.core.GrantedAuthority;

import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;

import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.oauth2.server.resource.introspection.OAuth2IntrospectionAuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.OAuth2IntrospectionException;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;

import org.springframework.util.LinkedMultiValueMap;

import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class MonoCloudTokenIntrospector implements OpaqueTokenIntrospector {

    private final String introspectionUri;
    private final MonoCloudProperties properties;
    private final MonoCloudClientAuthentication clientAuthentication;
    private final RestClient restClient;
    private final String registrationId;
    private final MonoCloudJwtAuthenticationConverter authorityConverter;

    public MonoCloudTokenIntrospector(
        String introspectionUri,
        MonoCloudProperties properties
    ) {
        this(introspectionUri, properties, null, RestClient.create(), "monocloud");
    }

    public MonoCloudTokenIntrospector(
        String introspectionUri,
        MonoCloudProperties properties,
        MonoCloudClientAuthentication clientAuthentication,
        RestClient restClient,
        String registrationId
    ) {
        this.introspectionUri = introspectionUri;
        this.properties = properties != null ? properties : new MonoCloudProperties();
        this.clientAuthentication = clientAuthentication != null
            ? clientAuthentication
            : resolveDefaultClientAuth(this.properties);
        this.restClient = restClient != null ? restClient : RestClient.create();
        this.registrationId = registrationId != null ? registrationId : "monocloud";
        this.authorityConverter = new MonoCloudJwtAuthenticationConverter(this.properties);
    }

    private static MonoCloudClientAuthentication resolveDefaultClientAuth(MonoCloudProperties properties) {
        String method = properties.getClientAuthenticationMethod();
        if ("basic".equalsIgnoreCase(method)) {
            return ClientSecretAuthentication.basic(properties.getClientID(), properties.getClientSecret());
        }
        return ClientSecretAuthentication.post(properties.getClientID(), properties.getClientSecret());
    }

    @Override
    public OAuth2AuthenticatedPrincipal introspect(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidBearerTokenException("Token must not be null or empty");
        }

        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.set("token", token);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        HttpServletRequest currentRequest = getCurrentHttpRequest();

        ClientAuthenticationContext authContext = new ClientAuthenticationContext(
            properties,
            headers,
            formData,
            registrationId,
            currentRequest
        );

        clientAuthentication.apply(authContext);

        Map<String, Object> response;
        try {
            response = restClient.post()
                .uri(introspectionUri)
                .headers(h -> h.addAll(headers))
                .body(formData)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new OAuth2IntrospectionException("Error occurred while introspecting token with MonoCloud server: " + e.getMessage(), e);
        }

        if (response == null) {
            throw new OAuth2IntrospectionException("MonoCloud introspection endpoint returned null response");
        }

        return parseIntrospectionResponse(response);
    }

    private OAuth2AuthenticatedPrincipal parseIntrospectionResponse(Map<String, Object> response) {
        Object activeObj = response.get("active");
        boolean active = Boolean.TRUE.equals(activeObj);
        if (!active) {
            throw new BadOpaqueTokenException("Provided token is not active");
        }

        Map<String, Object> claims = new HashMap<>();
        for (Map.Entry<String, Object> entry : response.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();

            if ("iss".equals(key) && value != null && !(value instanceof String)) {
                // skip non-string iss leniently
                continue;
            }

            if ("scope".equals(key) && value instanceof List) {
                // Leniently filter list elements to valid strings
                List<?> list = (List<?>) value;
                List<String> validScopes = new ArrayList<>();
                for (Object item : list) {
                    if (item instanceof String s) {
                        validScopes.add(s);
                    }
                }
                claims.put(key, String.join(" ", validScopes));
                continue;
            }

            if ("exp".equals(key) && value != null) {
                if (value instanceof Number num) {
                    claims.put(key, Instant.ofEpochSecond(num.longValue()));
                } else if (value instanceof String str) {
                    try {
                        claims.put(key, Instant.ofEpochSecond(Long.parseLong(str)));
                    } catch (NumberFormatException ignored) {
                    }
                }
                continue;
            }

            claims.put(key, value);
        }

        String nameClaimType = properties.getNameClaimType();
        String name = (String) claims.getOrDefault(nameClaimType, claims.getOrDefault("sub", "unknown"));

        Collection<GrantedAuthority> authorities = authorityConverter.extractAuthoritiesFromMap(claims);

        return new OAuth2IntrospectionAuthenticatedPrincipal(name, claims, authorities);
    }

    private HttpServletRequest getCurrentHttpRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }

    public String getRegistrationId() {
        return registrationId;
    }

    public MonoCloudProperties getProperties() {
        return properties;
    }
}
