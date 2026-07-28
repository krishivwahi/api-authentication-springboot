package com.monocloud.backend;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import org.springframework.web.client.RestClient;

public class MonoCloudMetadataManager {

    private static final Duration DEFAULT_REFRESH_INTERVAL = Duration.ofHours(12);
    private static final Duration MIN_REFRESH_FLOOR = Duration.ofSeconds(30);

    private final String tenantDomain;
    private final RestClient restClient;
    private final boolean staticMode;

    private volatile MonoCloudProviderMetadata cachedMetadata;
    private volatile Instant lastFetchTime = Instant.EPOCH;

    public MonoCloudMetadataManager(String tenantDomain) {
        this(tenantDomain, RestClient.create(), null);
    }

    public MonoCloudMetadataManager(String tenantDomain, RestClient restClient) {
        this(tenantDomain, restClient, null);
    }

    public MonoCloudMetadataManager(MonoCloudProviderMetadata staticMetadata) {
        this(staticMetadata != null ? staticMetadata.getIssuer() : null, RestClient.create(), staticMetadata);
    }

    public MonoCloudMetadataManager(String tenantDomain, RestClient restClient, MonoCloudProviderMetadata staticMetadata) {
        this.tenantDomain = tenantDomain;
        this.restClient = restClient != null ? restClient : RestClient.create();
        if (staticMetadata != null) {
            this.cachedMetadata = staticMetadata;
            this.staticMode = true;
        } else {
            this.staticMode = false;
        }
    }

    public MonoCloudProviderMetadata getMetadata() {
        if (staticMode && cachedMetadata != null) {
            return cachedMetadata;
        }
        Instant now = Instant.now();
        if (cachedMetadata == null || Duration.between(lastFetchTime, now).compareTo(DEFAULT_REFRESH_INTERVAL) > 0) {
            synchronized (this) {
                if (cachedMetadata == null || Duration.between(lastFetchTime, now).compareTo(DEFAULT_REFRESH_INTERVAL) > 0) {
                    fetchMetadata();
                }
            }
        }
        return cachedMetadata;
    }

    public synchronized void refreshMetadata() {
        if (staticMode) {
            return;
        }
        Instant now = Instant.now();
        if (Duration.between(lastFetchTime, now).compareTo(MIN_REFRESH_FLOOR) >= 0) {
            fetchMetadata();
        }
    }

    @SuppressWarnings("unchecked")
    private void fetchMetadata() {
        if (tenantDomain == null || tenantDomain.isBlank()) {
            throw new IllegalStateException("Tenant domain must be specified for dynamic metadata discovery");
        }

        String base = tenantDomain.endsWith("/") ? tenantDomain.substring(0, tenantDomain.length() - 1) : tenantDomain;
        String discoveryUrl = base + "/.well-known/openid-configuration";

        try {
            Map<String, Object> response = restClient.get()
                .uri(discoveryUrl)
                .retrieve()
                .body(Map.class);

            if (response != null) {
                this.cachedMetadata = parseMetadata(response, base);
                this.lastFetchTime = Instant.now();
            }
        } catch (Exception e) {
            // Try fallback path if primary failed
            String fallbackUrl = base + "/.well-known/oauth-authorization-server";
            try {
                Map<String, Object> response = restClient.get()
                    .uri(fallbackUrl)
                    .retrieve()
                    .body(Map.class);
                if (response != null) {
                    this.cachedMetadata = parseMetadata(response, base);
                    this.lastFetchTime = Instant.now();
                    return;
                }
            } catch (Exception ignored) {
            }
            if (this.cachedMetadata == null) {
                // If no cached metadata exists yet, construct defaults from tenantDomain
                MonoCloudProviderMetadata fallback = new MonoCloudProviderMetadata();
                fallback.setIssuer(base);
                fallback.setJwksUri(base + "/.well-known/jwks.json");
                fallback.setIntrospectionEndpoint(base + "/oauth/introspect");
                fallback.setTokenEndpoint(base + "/oauth/token");
                this.cachedMetadata = fallback;
                this.lastFetchTime = Instant.now();
            }
        }
    }

    @SuppressWarnings("unchecked")
    private MonoCloudProviderMetadata parseMetadata(Map<String, Object> map, String defaultBase) {
        MonoCloudProviderMetadata metadata = new MonoCloudProviderMetadata();
        metadata.setIssuer((String) map.getOrDefault("issuer", defaultBase));
        metadata.setJwksUri((String) map.getOrDefault("jwks_uri", defaultBase + "/.well-known/jwks.json"));
        metadata.setIntrospectionEndpoint((String) map.getOrDefault("introspection_endpoint", defaultBase + "/oauth/introspect"));
        metadata.setTokenEndpoint((String) map.getOrDefault("token_endpoint", defaultBase + "/oauth/token"));

        if (map.containsKey("mtls_endpoint_aliases")) {
            Object aliases = map.get("mtls_endpoint_aliases");
            if (aliases instanceof Map) {
                metadata.setMtlsEndpointAliases((Map<String, String>) aliases);
            }
        }
        return metadata;
    }

    public String getIssuer() {
        return getMetadata().getIssuer();
    }

    public String getJwksUri() {
        return getMetadata().getJwksUri();
    }

    public String getIntrospectionEndpoint() {
        return getMetadata().getIntrospectionEndpoint();
    }

    public String getTokenEndpoint() {
        return getMetadata().getTokenEndpoint();
    }

    public Map<String, String> getMtlsEndpointAliases() {
        return getMetadata().getMtlsEndpointAliases();
    }
}
