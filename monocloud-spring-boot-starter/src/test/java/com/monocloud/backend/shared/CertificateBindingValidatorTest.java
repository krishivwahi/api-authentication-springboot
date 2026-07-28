package com.monocloud.backend.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import jakarta.servlet.http.HttpServletRequest;
import java.io.ByteArrayInputStream;
import java.security.MessageDigest;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Base64;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

class CertificateBindingValidatorTest {

    private static final String DUMMY_CERT_BASE64 =
        "MIICwzCCAaugAwIBAgIINRxs+geNE4AwDQYJKoZIhvcNAQEMBQAwEDEOMAwGA1UE" +
        "AxMFZHVtbXkwHhcNMjYwNzE3MDg1NDE2WhcNMjYxMDE1MDg1NDE2WjAQMQ4wDAYD" +
        "VQQDEwVkdW1teTCCASIwDQYJKoZIhvcNAQEBBQADggEPADCCAQoCggEBALyasYH7" +
        "iQp1Uyhv8mwhNV6PckzqgFnAbvjU5snhg7mAoA5HAs+BQfQfHhZ0aXZ1ci5Mcpg7" +
        "S1NZvsI9MUgMHMXEq9g4ALqvNi0v3OrdYQL2o1tQu7lZ5A8AcLgoGupezTMJjtxs" +
        "5CTocGTrC3TfDCSecOJVoT/BPm8FZ3eSJlRF8e0cYHUxMX9ND0zXLDqwGkXLDx4y" +
        "YMEMD30nmBce9nzLxFN6KfNrawveKLsuolNDI1pKyzzokhvpSAjxfHqHWggNoxlR" +
        "9u1d5I47IBm5ymh4WubpH6Djy91WhcH0ZzM8XJSFD3MdkMiwDEeg6P3CPjDR3AY/" +
        "r8xmg5uR5VX7EI8CAwEAAaMhMB8wHQYDVR0OBBYEFGjY27ofuuuIaChETNd23fs5" +
        "mUbVMA0GCSqGSIb3DQEBDAUAA4IBAQA21RB5P1IXdqJd/dz5EX+aQvFVcOT3ehHR" +
        "qVLdAlKyYfL/io7JT1Rdqz4AFOVKVO6hT1q9DUwfDAqQUCIyYdds0W5p/qckCvnr" +
        "20oSKV0vCY3nEwI50fAwCNqL+v/eNu1ZIxv6qHSy5bPzAqZcweCQlHGBwGtzv5CR" +
        "MQ0pWfDBSv1oeaKV97J1bVl7LbHk9X/K2gVPiYwVuZCPa4FTVI+ykDJ5lacglOYg" +
        "X3G0Vu3NCC3jdowwqBY4+t9rXia051qhn/mGYTA0nI8lvcNpVOgDvleF/TDUcwkC" +
        "TYiwwLsO65V7pddKel/c1yydyLldxf2Qk+syYzUNd+bXdmqYR4eo";

    private CertificateBindingValidator validator;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        validator = new CertificateBindingValidator(false);
        request = mock(HttpServletRequest.class);
    }

    private X509Certificate getDummyCertificate() throws Exception {
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        return (X509Certificate) cf.generateCertificate(
            new ByteArrayInputStream(Base64.getDecoder().decode(DUMMY_CERT_BASE64))
        );
    }

    @Test
    void testValidate_whenNoCnfClaimAndBindingNotRequired_returnsSuccess() {
        Jwt jwt = Jwt.withTokenValue("token")
            .header("alg", "none")
            .claim("sub", "user")
            .build();

        OAuth2TokenValidatorResult result = validator.validate(jwt);
        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    void testValidate_whenNoCnfClaimAndBindingRequired_returnsError() {
        CertificateBindingValidator strictValidator = new CertificateBindingValidator(true);
        Jwt jwt = Jwt.withTokenValue("token")
            .header("alg", "none")
            .claim("sub", "user")
            .build();

        OAuth2TokenValidatorResult result = strictValidator.validate(jwt);
        assertThat(result.hasErrors()).isTrue();
        assertThat(result.getErrors()).anyMatch(e -> e.getDescription().contains("Certificate binding required"));
    }

    @Test
    void testValidateCnfClaim_withMatchingCertificate_returnsSuccess() throws Exception {
        X509Certificate realCert = getDummyCertificate();
        byte[] certBytes = realCert.getEncoded();

        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(certBytes);
        String thumbprint = Base64.getUrlEncoder().withoutPadding().encodeToString(hash);

        CertificateRetriever retriever = req -> realCert;
        CertificateBindingValidator customValidator = new CertificateBindingValidator(request -> true, java.util.List.of(retriever));

        Map<String, Object> cnf = Map.of("x5t#S256", thumbprint);
        OAuth2TokenValidatorResult result = customValidator.validateCnfClaim(cnf, request);

        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    void testValidateCnfClaim_withMismatchCertificate_returnsError() throws Exception {
        X509Certificate realCert = getDummyCertificate();

        CertificateRetriever retriever = req -> realCert;
        CertificateBindingValidator customValidator = new CertificateBindingValidator(request -> false, java.util.List.of(retriever));

        Map<String, Object> cnf = Map.of("x5t#S256", "invalid-thumbprint-hash==================");
        OAuth2TokenValidatorResult result = customValidator.validateCnfClaim(cnf, request);

        assertThat(result.hasErrors()).isTrue();
    }
}
