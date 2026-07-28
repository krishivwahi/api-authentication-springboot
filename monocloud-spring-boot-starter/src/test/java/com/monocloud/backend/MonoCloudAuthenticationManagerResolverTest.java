package com.monocloud.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;

class MonoCloudAuthenticationManagerResolverTest {

    private AuthenticationManager jwtManager;
    private AuthenticationManager opaqueManager;

    @BeforeEach
    void setUp() {
        jwtManager = mock(AuthenticationManager.class);
        opaqueManager = mock(AuthenticationManager.class);
    }

    @Test
    void testResolve_withIntrospectJwtTokensTrue_returnsOpaqueManager() {
        MonoCloudAuthenticationManagerResolver resolver = new MonoCloudAuthenticationManagerResolver(
            jwtManager,
            opaqueManager,
            true
        );
        HttpServletRequest request = mock(HttpServletRequest.class);

        AuthenticationManager resolvedManager = resolver.resolve(request);
        assertThat(resolvedManager).isEqualTo(opaqueManager);
    }

    @Test
    void testResolve_withJwtToken_returnsJwtManager() {
        MonoCloudAuthenticationManagerResolver resolver = new MonoCloudAuthenticationManagerResolver(
            jwtManager,
            opaqueManager,
            false
        );
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn("Bearer aaaa.bbbb.cccc");

        AuthenticationManager resolvedManager = resolver.resolve(request);
        assertThat(resolvedManager).isEqualTo(jwtManager);
    }

    @Test
    void testResolve_withOpaqueToken_returnsOpaqueManager() {
        MonoCloudAuthenticationManagerResolver resolver = new MonoCloudAuthenticationManagerResolver(
            jwtManager,
            opaqueManager,
            false
        );
        HttpServletRequest request = mock(HttpServletRequest.class);
        // Not 3 parts
        when(request.getHeader("Authorization")).thenReturn("Bearer abcdefgh");

        AuthenticationManager resolvedManager = resolver.resolve(request);
        assertThat(resolvedManager).isEqualTo(opaqueManager);
    }

    @Test
    void testResolve_withNullToken_returnsOpaqueManager() {
        MonoCloudAuthenticationManagerResolver resolver = new MonoCloudAuthenticationManagerResolver(
            jwtManager,
            opaqueManager,
            false
        );
        HttpServletRequest request = mock(HttpServletRequest.class);
        // No Authorization header
        when(request.getHeader("Authorization")).thenReturn(null);

        AuthenticationManager resolvedManager = resolver.resolve(request);
        assertThat(resolvedManager).isEqualTo(opaqueManager);
    }
}
