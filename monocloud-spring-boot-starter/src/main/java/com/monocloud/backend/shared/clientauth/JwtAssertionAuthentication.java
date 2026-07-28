package com.monocloud.backend.shared.clientauth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.PrivateKey;
import java.security.interfaces.RSAPrivateKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

public class JwtAssertionAuthentication implements MonoCloudClientAuthentication {

    public static final String CLIENT_ASSERTION_TYPE_JWT_BEARER =
        "urn:ietf:params:oauth:client-assertion-type:jwt-bearer";

    private final String clientId;
    private final JWSSigner signer;
    private final JWSAlgorithm algorithm;
    private final String keyId;
    private final String assertionTypeUrn;

    public JwtAssertionAuthentication(String clientId, String clientSecret) {
        this(clientId, clientSecret, JWSAlgorithm.HS256, null);
    }

    public JwtAssertionAuthentication(String clientId, String clientSecret, JWSAlgorithm algorithm, String keyId) {
        this.clientId = clientId;
        this.algorithm = algorithm != null ? algorithm : JWSAlgorithm.HS256;
        this.keyId = keyId;
        this.assertionTypeUrn = CLIENT_ASSERTION_TYPE_JWT_BEARER;

        try {
            this.signer = new MACSigner(clientSecret);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to create MACSigner for JWT client assertion", e);
        }
    }

    public JwtAssertionAuthentication(String clientId, PrivateKey privateKey, JWSAlgorithm algorithm, String keyId) {
        this.clientId = clientId;
        this.algorithm = algorithm != null ? algorithm : JWSAlgorithm.RS256;
        this.keyId = keyId;
        this.assertionTypeUrn = CLIENT_ASSERTION_TYPE_JWT_BEARER;

        try {
            if (privateKey instanceof RSAPrivateKey rsaKey) {
                this.signer = new RSASSASigner(rsaKey);
            } else {
                throw new IllegalArgumentException("Unsupported private key type: " + privateKey.getAlgorithm());
            }
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to create RSASSASigner for JWT client assertion", e);
        }
    }

    @Override
    public void apply(ClientAuthenticationContext context) {
        String id = clientId != null ? clientId : context.getProperties().getClientID();
        if (id == null) {
            return;
        }

        try {
            Instant now = Instant.now();
            Instant exp = now.plusSeconds(300);

            String audience = context.getProperties().getTenantDomain();

            JWTClaimsSet claimsSet = new JWTClaimsSet.Builder()
                .issuer(id)
                .subject(id)
                .audience(audience)
                .jwtID(UUID.randomUUID().toString())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(exp))
                .build();

            JWSHeader.Builder headerBuilder = new JWSHeader.Builder(algorithm);
            if (keyId != null && !keyId.isBlank()) {
                headerBuilder.keyID(keyId);
            }

            SignedJWT signedJWT = new SignedJWT(headerBuilder.build(), claimsSet);
            signedJWT.sign(signer);

            String assertion = signedJWT.serialize();

            context.getFormData().set("client_id", id);
            context.getFormData().set("client_assertion_type", assertionTypeUrn);
            context.getFormData().set("client_assertion", assertion);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate JWT client assertion", e);
        }
    }
}
