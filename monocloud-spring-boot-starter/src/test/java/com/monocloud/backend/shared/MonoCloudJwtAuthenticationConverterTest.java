package com.monocloud.backend.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class MonoCloudJwtAuthenticationConverterTest {

    private MonoCloudJwtAuthenticationConverter converter;

    @BeforeEach
    void setUp() {
        converter = new MonoCloudJwtAuthenticationConverter();
    }

    @Test
    void testConvert_withScopesAndGroups() {
        Jwt jwt = Jwt.withTokenValue("token")
            .header("alg", "none")
            .claim("sub", "user")
            .claim("scope", "read write")
            .claim("groups", List.of("admin", "user"))
            .build();

        AbstractAuthenticationToken token = converter.convert(jwt);

        assertThat(token).isNotNull();
        Collection<GrantedAuthority> authorities = token.getAuthorities();

        assertThat(authorities).hasSize(4);
        assertThat(authorities)
            .extracting(GrantedAuthority::getAuthority)
            .containsExactlyInAnyOrder("SCOPE_read", "SCOPE_write", "GROUP_admin", "GROUP_user");
    }

    @Test
    void testConvert_withMissingClaims() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("sub", "user").build();

        AbstractAuthenticationToken token = converter.convert(jwt);

        assertThat(token).isNotNull();
        assertThat(token.getAuthorities()).isEmpty();
    }

    @Test
    void testConvert_withNullScopeValue() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("scope", null).build();

        AbstractAuthenticationToken token = converter.convert(jwt);

        assertThat(token).isNotNull();
        assertThat(token.getAuthorities()).isEmpty();
    }

    @Test
    void testConvert_withNullGroupsValue() {
        Jwt jwt = Jwt.withTokenValue("token")
            .header("alg", "none")
            .claim("sub", "user")
            .claim("groups", java.util.Collections.emptyList())
            .build();

        AbstractAuthenticationToken token = converter.convert(jwt);

        assertThat(token).isNotNull();
        assertThat(token.getAuthorities()).isEmpty();
    }
}
