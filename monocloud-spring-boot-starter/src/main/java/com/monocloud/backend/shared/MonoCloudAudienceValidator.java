package com.monocloud.backend.shared;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

public class MonoCloudAudienceValidator implements OAuth2TokenValidator<Jwt> {

    private final String expectedAudience;

    public MonoCloudAudienceValidator(String expectedAudience) {
        this.expectedAudience = expectedAudience;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        // check if the jwt's audience list contains our expected API identifier
        if (jwt.getAudience() != null && jwt.getAudience().contains(expectedAudience)) {
            return OAuth2TokenValidatorResult.success();
        }
        // if it doesn't match, reject token
        OAuth2Error error = new OAuth2Error(
            "invalid_token",
            "the required audience is missing or does not match",
            null
        );
        return OAuth2TokenValidatorResult.failure(error);
    }
}
