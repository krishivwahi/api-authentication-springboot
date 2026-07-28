package com.monocloud.backend.shared;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.security.oauth2.core.OAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;

public class DedupingOpaqueTokenIntrospector implements OpaqueTokenIntrospector {

    private final OpaqueTokenIntrospector delegate;
    private final ConcurrentMap<String, CompletableFuture<OAuth2AuthenticatedPrincipal>> inFlightMap = new ConcurrentHashMap<>();

    public DedupingOpaqueTokenIntrospector(OpaqueTokenIntrospector delegate) {
        this.delegate = delegate;
    }

    @Override
    public OAuth2AuthenticatedPrincipal introspect(String token) {
        boolean createdNew = false;
        CompletableFuture<OAuth2AuthenticatedPrincipal> future = inFlightMap.get(token);

        if (future == null) {
            CompletableFuture<OAuth2AuthenticatedPrincipal> newFuture = new CompletableFuture<>();
            CompletableFuture<OAuth2AuthenticatedPrincipal> existing = inFlightMap.putIfAbsent(token, newFuture);

            if (existing == null) {
                future = newFuture;
                createdNew = true;
            } else {
                future = existing;
            }
        }

        if (createdNew) {
            try {
                OAuth2AuthenticatedPrincipal result = delegate.introspect(token);
                future.complete(result);
                return result;
            } catch (Throwable t) {
                future.completeExceptionally(t);
                if (t instanceof RuntimeException re) {
                    throw re;
                }
                throw new RuntimeException(t);
            } finally {
                inFlightMap.remove(token, future);
            }
        } else {
            try {
                return future.join();
            } catch (Exception e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                if (cause instanceof RuntimeException re) {
                    throw re;
                }
                throw new RuntimeException(cause);
            }
        }
    }

    public OpaqueTokenIntrospector getDelegate() {
        return delegate;
    }
}
