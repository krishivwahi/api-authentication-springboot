package com.example.sample;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.monocloud.backend.MonoCloudProviderMetadata;
import com.monocloud.backend.shared.MonoCloudJwtAuthenticationConverter;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
    "monocloud.auth.tenant-domain=https://test.monocloud.com",
    "monocloud.auth.audience=test-api"
})
@AutoConfigureMockMvc
class SampleApplicationTest {

    @Autowired
    private MockMvc mockMvc;

    @TestConfiguration
    static class TestConfig {

        @Bean
        public MonoCloudProviderMetadata staticMetadata() {
            MonoCloudProviderMetadata metadata = new MonoCloudProviderMetadata();
            metadata.setIssuer("https://test.monocloud.com");
            metadata.setJwksUri("https://test.monocloud.com/.well-known/jwks.json");
            metadata.setIntrospectionEndpoint("https://test.monocloud.com/oauth/introspect");
            metadata.setTokenEndpoint("https://test.monocloud.com/oauth/token");
            return metadata;
        }

        @Bean
        public JwtDecoder jwtDecoder() {
            return org.mockito.Mockito.mock(JwtDecoder.class);
        }
    }

    private final MonoCloudJwtAuthenticationConverter converter = new MonoCloudJwtAuthenticationConverter();

    @Test
    void testPublicEndpoint_accessibleWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/public"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("This is a public endpoint accessible without authentication"));
    }

    @Test
    void testUserEndpoint_withoutAuth_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/user"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void testUserEndpoint_withReadScope_returnsOk() throws Exception {
        mockMvc.perform(get("/api/user").with(jwt().jwt(jwt -> jwt.claim("scope", "read")).authorities(converter.extractAuthorities(
            org.springframework.security.oauth2.jwt.Jwt.withTokenValue("token").header("alg", "none").claim("scope", "read").build()
        ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("SCOPE_read")));
    }

    @Test
    void testAdminEndpoint_withAdminGroup_returnsOk() throws Exception {
        mockMvc.perform(get("/api/admin").with(jwt().jwt(jwt -> jwt.claim("groups", List.of("admin"))).authorities(converter.extractAuthorities(
            org.springframework.security.oauth2.jwt.Jwt.withTokenValue("token").header("alg", "none").claim("groups", List.of("admin")).build()
        ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("GROUP_admin")));
    }

    @Test
    void testAdminEndpoint_withoutAdminGroup_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin").with(jwt().jwt(jwt -> jwt.claim("groups", List.of("user")))))
            .andExpect(status().isForbidden());
    }
}
