package com.monocloud.backend.shared.clientauth;

public class TlsClientAuthentication implements MonoCloudClientAuthentication {

    private final String clientId;

    public TlsClientAuthentication() {
        this(null);
    }

    public TlsClientAuthentication(String clientId) {
        this.clientId = clientId;
    }

    @Override
    public void apply(ClientAuthenticationContext context) {
        String id = clientId != null ? clientId : context.getProperties().getClientID();
        if (id != null) {
            context.getFormData().set("client_id", id);
        }
    }
}
