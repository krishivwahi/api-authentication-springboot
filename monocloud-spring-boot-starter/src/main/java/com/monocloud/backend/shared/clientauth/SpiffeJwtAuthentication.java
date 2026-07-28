package com.monocloud.backend.shared.clientauth;

import java.util.function.Function;
import java.util.function.Supplier;

public class SpiffeJwtAuthentication implements MonoCloudClientAuthentication {

    public static final String DEFAULT_SPIFFE_JWT_URN = "urn:ietf:params:oauth:client-assertion-type:jwt-spiffe";

    private final Function<ClientAuthenticationContext, String> svidFunction;
    private final String assertionTypeUrn;
    private final String clientId;

    public SpiffeJwtAuthentication(String svid) {
        this(svid, null, DEFAULT_SPIFFE_JWT_URN);
    }

    public SpiffeJwtAuthentication(String svid, String clientId, String assertionTypeUrn) {
        this.svidFunction = ctx -> svid;
        this.clientId = clientId;
        this.assertionTypeUrn = assertionTypeUrn != null ? assertionTypeUrn : DEFAULT_SPIFFE_JWT_URN;
    }

    public SpiffeJwtAuthentication(Supplier<String> svidSupplier) {
        this(svidSupplier, null, DEFAULT_SPIFFE_JWT_URN);
    }

    public SpiffeJwtAuthentication(Supplier<String> svidSupplier, String clientId, String assertionTypeUrn) {
        this.svidFunction = ctx -> svidSupplier != null ? svidSupplier.get() : null;
        this.clientId = clientId;
        this.assertionTypeUrn = assertionTypeUrn != null ? assertionTypeUrn : DEFAULT_SPIFFE_JWT_URN;
    }

    public SpiffeJwtAuthentication(Function<ClientAuthenticationContext, String> svidFunction, String clientId, String assertionTypeUrn) {
        this.svidFunction = svidFunction;
        this.clientId = clientId;
        this.assertionTypeUrn = assertionTypeUrn != null ? assertionTypeUrn : DEFAULT_SPIFFE_JWT_URN;
    }

    public static SpiffeJwtAuthentication of(String svid) {
        return new SpiffeJwtAuthentication(svid);
    }

    public static SpiffeJwtAuthentication of(Supplier<String> svidSupplier) {
        return new SpiffeJwtAuthentication(svidSupplier);
    }

    public static SpiffeJwtAuthentication ofRequest(Function<ClientAuthenticationContext, String> provider) {
        return new SpiffeJwtAuthentication(provider, null, DEFAULT_SPIFFE_JWT_URN);
    }

    @Override
    public void apply(ClientAuthenticationContext context) {
        String svid = svidFunction != null ? svidFunction.apply(context) : null;
        if (svid == null) {
            return;
        }
        String id = clientId != null ? clientId : context.getProperties().getClientID();
        if (id != null) {
            context.getFormData().set("client_id", id);
        }
        context.getFormData().set("client_assertion_type", assertionTypeUrn);
        context.getFormData().set("client_assertion", svid);
    }
}
