package com.monocloud.backend.shared;

import jakarta.servlet.http.HttpServletRequest;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class CertificateBindingValidator implements OAuth2TokenValidator<Jwt> {

    private final Predicate<HttpServletRequest> requireBindingPredicate;
    private final List<CertificateRetriever> certificateRetrievers;

    public CertificateBindingValidator() {
        this(false);
    }

    public CertificateBindingValidator(boolean requireBinding) {
        this(request -> requireBinding, defaultRetrievers());
    }

    public CertificateBindingValidator(
        Predicate<HttpServletRequest> requireBindingPredicate,
        List<CertificateRetriever> certificateRetrievers
    ) {
        this.requireBindingPredicate = requireBindingPredicate != null ? requireBindingPredicate : request -> false;
        this.certificateRetrievers = certificateRetrievers != null && !certificateRetrievers.isEmpty()
            ? certificateRetrievers
            : defaultRetrievers();
    }

    public static List<CertificateRetriever> defaultRetrievers() {
        return List.of(
            new CertificateRetriever.ServletAttribute(),
            new CertificateRetriever.EnvoyXfcc(),
            new CertificateRetriever.Rfc9440()
        );
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Map<String, Object> cnf = jwt.getClaimAsMap("cnf");
        return validateCnfClaim(cnf, getCurrentHttpRequest());
    }

    public OAuth2TokenValidatorResult validateCnfClaim(Map<String, Object> cnf, HttpServletRequest request) {
        boolean bindingRequired = requireBindingPredicate.test(request);

        if (cnf == null || !cnf.containsKey("x5t#S256")) {
            if (bindingRequired) {
                return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Certificate binding required but cnf claim missing", null)
                );
            }
            return OAuth2TokenValidatorResult.success();
        }

        Object x5tObj = cnf.get("x5t#S256");
        if (!(x5tObj instanceof String expectedThumbprint) || expectedThumbprint.isBlank()) {
            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", "Invalid x5t#S256 claim in cnf object", null)
            );
        }

        X509Certificate cert = resolveCertificate(request);
        if (cert == null) {
            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", "Certificate-bound token presented without client certificate", null)
            );
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] actualHash = digest.digest(cert.getEncoded());
            byte[] expectedHash = Base64.getUrlDecoder().decode(expectedThumbprint);

            if (MessageDigest.isEqual(actualHash, expectedHash)) {
                return OAuth2TokenValidatorResult.success();
            } else {
                return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "Client certificate thumbprint mismatch", null)
                );
            }
        } catch (IllegalArgumentException e) {
            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("invalid_token", "Malformed base64url thumbprint in token", null)
            );
        } catch (Exception e) {
            return OAuth2TokenValidatorResult.failure(
                new OAuth2Error("server_error", "Failed to compute certificate thumbprint: " + e.getMessage(), null)
            );
        }
    }

    public X509Certificate resolveCertificate(HttpServletRequest request) {
        if (request == null) {
            request = getCurrentHttpRequest();
        }
        if (request == null) {
            return null;
        }

        for (CertificateRetriever retriever : certificateRetrievers) {
            X509Certificate cert = retriever.getCertificate(request);
            if (cert != null) {
                return cert;
            }
        }
        return null;
    }

    private HttpServletRequest getCurrentHttpRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }
}
