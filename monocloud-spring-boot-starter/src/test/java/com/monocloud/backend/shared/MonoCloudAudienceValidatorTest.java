package com.monocloud.backend.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class MonoCloudAudienceValidatorTest {

    private MonoCloudAudienceValidator validator;

    @BeforeEach
    void setUp() {
        validator = new MonoCloudAudienceValidator("expected-api");
    }

    @Test
    void testValidate_withValidAudience_returnsSuccess() {
        Jwt jwt = Jwt.withTokenValue("token")
            .header("alg", "none")
            .audience(List.of("other-api", "expected-api"))
            .build();

        OAuth2TokenValidatorResult result = validator.validate(jwt);
        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    void testValidate_withInvalidAudience_returnsFailure() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").audience(List.of("other-api")).build();

        OAuth2TokenValidatorResult result = validator.validate(jwt);
        assertThat(result.hasErrors()).isTrue();
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getErrors().iterator().next().getDescription()).isEqualTo(
            "the required audience is missing or does not match"
        );
    }

    @Test
    void testValidate_withMissingAudience_returnsFailure() {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "none").claim("sub", "user").build();

        OAuth2TokenValidatorResult result = validator.validate(jwt);
        assertThat(result.hasErrors()).isTrue();
    }
}
