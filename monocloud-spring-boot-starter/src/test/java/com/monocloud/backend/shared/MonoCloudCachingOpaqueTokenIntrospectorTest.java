package com.monocloud.backend.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;

class MonoCloudCachingOpaqueTokenIntrospectorTest {

    private OpaqueTokenIntrospector delegate;
    private CacheManager cacheManager;
    private Cache cache;
    private OAuth2AuthenticatedPrincipal principal;

    @BeforeEach
    void setUp() {
        delegate = mock(OpaqueTokenIntrospector.class);
        cacheManager = mock(CacheManager.class);
        cache = mock(Cache.class);
        principal = mock(OAuth2AuthenticatedPrincipal.class);
    }

    @Test
    void testIntrospect_withNullCache_callsDelegate() {
        when(cacheManager.getCache("monocloud-introspection")).thenReturn(null);
        MonoCloudCachingOpaqueTokenIntrospector introspector = new MonoCloudCachingOpaqueTokenIntrospector(
            delegate,
            cacheManager
        );

        when(delegate.introspect("token123")).thenReturn(principal);

        OAuth2AuthenticatedPrincipal result = introspector.introspect("token123");

        assertThat(result).isEqualTo(principal);
        verify(delegate).introspect("token123");
    }

    @Test
    void testIntrospect_withCacheMiss_callsDelegateAndPutsInCache() {
        when(cacheManager.getCache("monocloud-introspection")).thenReturn(cache);
        MonoCloudCachingOpaqueTokenIntrospector introspector = new MonoCloudCachingOpaqueTokenIntrospector(
            delegate,
            cacheManager
        );

        String cacheKey = introspector.generateCacheKey("token123");
        when(cache.get(eq(cacheKey), eq(OAuth2AuthenticatedPrincipal.class))).thenReturn(null);
        when(delegate.introspect("token123")).thenReturn(principal);

        OAuth2AuthenticatedPrincipal result = introspector.introspect("token123");

        assertThat(result).isEqualTo(principal);
        verify(delegate).introspect("token123");
        verify(cache).put(eq(cacheKey), eq(principal));
    }

    @Test
    void testIntrospect_withCacheHit_returnsFromCacheWithoutCallingDelegate() {
        when(cacheManager.getCache("monocloud-introspection")).thenReturn(cache);
        MonoCloudCachingOpaqueTokenIntrospector introspector = new MonoCloudCachingOpaqueTokenIntrospector(
            delegate,
            cacheManager
        );

        String cacheKey = introspector.generateCacheKey("token123");
        when(cache.get(eq(cacheKey), eq(OAuth2AuthenticatedPrincipal.class))).thenReturn(principal);

        OAuth2AuthenticatedPrincipal result = introspector.introspect("token123");

        assertThat(result).isEqualTo(principal);
        verify(delegate, never()).introspect(anyString());
        verify(cache, never()).put(anyString(), any());
    }

    @Test
    void testIntrospect_whenCacheThrows_fallsBackToDelegate() {
        when(cacheManager.getCache("monocloud-introspection")).thenReturn(cache);
        MonoCloudCachingOpaqueTokenIntrospector introspector = new MonoCloudCachingOpaqueTokenIntrospector(
            delegate,
            cacheManager
        );

        when(cache.get(anyString(), eq(OAuth2AuthenticatedPrincipal.class))).thenThrow(new RuntimeException("Cache store down"));
        when(delegate.introspect("token123")).thenReturn(principal);

        OAuth2AuthenticatedPrincipal result = introspector.introspect("token123");

        assertThat(result).isEqualTo(principal);
        verify(delegate).introspect("token123");
    }
}
