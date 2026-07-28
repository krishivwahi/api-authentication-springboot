package com.monocloud.backend;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;

public class MonoCloudAuthenticationManagerResolver implements AuthenticationManagerResolver<HttpServletRequest> {

    private final AuthenticationManager jwtAuthenticationManager;
    private final AuthenticationManager opaqueTokenAuthenticationManager;
    private final boolean introspectJwtTokens;
    private final BearerTokenResolver bearerTokenResolver;

    public MonoCloudAuthenticationManagerResolver(
        AuthenticationManager jwtAuthenticationManager,
        AuthenticationManager opaqueTokenAuthenticationManager,
        boolean introspectJwtTokens
    ) {
        this(jwtAuthenticationManager, opaqueTokenAuthenticationManager, introspectJwtTokens, new DefaultBearerTokenResolver());
    }

    public MonoCloudAuthenticationManagerResolver(
        AuthenticationManager jwtAuthenticationManager,
        AuthenticationManager opaqueTokenAuthenticationManager,
        boolean introspectJwtTokens,
        BearerTokenResolver bearerTokenResolver
    ) {
        this.jwtAuthenticationManager = jwtAuthenticationManager;
        this.opaqueTokenAuthenticationManager = opaqueTokenAuthenticationManager;
        this.introspectJwtTokens = introspectJwtTokens;
        this.bearerTokenResolver = bearerTokenResolver != null ? bearerTokenResolver : new DefaultBearerTokenResolver();
    }

    @Override
    public AuthenticationManager resolve(HttpServletRequest request) { 
        // if SDK is configured for introspection of ALL tokens
        if (introspectJwtTokens) {
            return this.opaqueTokenAuthenticationManager;
        }

        // extract the token from "Authorization: Bearer...." header
        String token = this.bearerTokenResolver.resolve(request);

        // auto-detecting the token format
        if (token != null && isJwt(token)) {
            // token = Jwt, route to local Jwt validation
            return this.jwtAuthenticationManager;
        }

        // default to opaque validation (make an API call to MonoCloud)
        return this.opaqueTokenAuthenticationManager;
    }

    /**
     * Check if a string looks like a JWT JWS (3 dot-separated base64url segments).
     */
    private boolean isJwt(String token) {
        if (token == null) {
            return false;
        }
        String[] parts = token.split("\\.", -1);
        return parts.length == 3 && !parts[0].isBlank() && !parts[1].isBlank();
    }
}

