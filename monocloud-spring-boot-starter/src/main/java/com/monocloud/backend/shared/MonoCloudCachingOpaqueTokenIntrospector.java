package com.monocloud.backend.shared;

import com.monocloud.backend.MonoCloudProperties;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;

public class MonoCloudCachingOpaqueTokenIntrospector implements OpaqueTokenIntrospector {

    private static final Logger log = LoggerFactory.getLogger(MonoCloudCachingOpaqueTokenIntrospector.class);

    private final OpaqueTokenIntrospector delegate;
    private final Cache cache;
    private final String registrationId;
    private final String keyPrefix;
    private final Duration configuredCacheDuration;

    public MonoCloudCachingOpaqueTokenIntrospector(
        OpaqueTokenIntrospector delegate,
        CacheManager cacheManager
    ) {
        this(delegate, cacheManager, "monocloud", "", Duration.ofMinutes(5));
    }

    public MonoCloudCachingOpaqueTokenIntrospector(
        OpaqueTokenIntrospector delegate,
        CacheManager cacheManager,
        MonoCloudProperties properties
    ) {
        this(
            delegate,
            cacheManager,
            "monocloud",
            properties != null ? properties.getCacheKeyPrefix() : "",
            properties != null ? properties.getCacheDuration() : Duration.ofMinutes(5)
        );
    }

    public MonoCloudCachingOpaqueTokenIntrospector(
        OpaqueTokenIntrospector delegate,
        CacheManager cacheManager,
        String registrationId,
        String keyPrefix,
        Duration configuredCacheDuration
    ) {
        this.delegate = delegate;
        this.cache = cacheManager != null ? cacheManager.getCache("monocloud-introspection") : null;
        this.registrationId = registrationId != null ? registrationId : "monocloud";
        this.keyPrefix = keyPrefix != null ? keyPrefix : "";
        this.configuredCacheDuration = configuredCacheDuration != null ? configuredCacheDuration : Duration.ofMinutes(5);
    }

    @Override
    public OAuth2AuthenticatedPrincipal introspect(String token) {
        if (cache == null) {
            return delegate.introspect(token);
        }

        String cacheKey = generateCacheKey(token);

        try {
            OAuth2AuthenticatedPrincipal cachedPrincipal = cache.get(cacheKey, OAuth2AuthenticatedPrincipal.class);
            if (cachedPrincipal != null) {
                return cachedPrincipal;
            }
        } catch (Exception e) {
            log.warn("Failed to read introspection result from cache for key: {}, error: {}", cacheKey, e.getMessage());
        }

        OAuth2AuthenticatedPrincipal principal = delegate.introspect(token);

        if (principal != null) {
            try {
                cache.put(cacheKey, principal);
            } catch (Exception e) {
                log.warn("Failed to write introspection result to cache for key: {}, error: {}", cacheKey, e.getMessage());
            }
        }

        return principal;
    }

    public String generateCacheKey(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String rawKey = registrationId + "|" + token;
            byte[] hash = digest.digest(rawKey.getBytes(StandardCharsets.UTF_8));
            return keyPrefix + Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception e) {
            return keyPrefix + registrationId + "_" + token.hashCode();
        }
    }

    public OpaqueTokenIntrospector getDelegate() {
        return delegate;
    }
}
