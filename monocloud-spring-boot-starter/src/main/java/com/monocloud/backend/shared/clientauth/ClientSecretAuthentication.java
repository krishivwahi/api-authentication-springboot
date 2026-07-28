package com.monocloud.backend.shared.clientauth;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class ClientSecretAuthentication implements MonoCloudClientAuthentication {

    private final String clientId;
    private final String clientSecret;
    private final String method;

    public ClientSecretAuthentication(String clientId, String clientSecret) {
        this(clientId, clientSecret, "post");
    }

    public ClientSecretAuthentication(String clientId, String clientSecret, String method) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.method = method != null ? method.toLowerCase() : "post";
    }

    public static ClientSecretAuthentication post(String clientId, String clientSecret) {
        return new ClientSecretAuthentication(clientId, clientSecret, "post");
    }

    public static ClientSecretAuthentication basic(String clientId, String clientSecret) {
        return new ClientSecretAuthentication(clientId, clientSecret, "basic");
    }

    @Override
    public void apply(ClientAuthenticationContext context) {
        String id = clientId != null ? clientId : context.getProperties().getClientID();
        String secret = clientSecret != null ? clientSecret : context.getProperties().getClientSecret();

        if (id == null) {
            return;
        }

        if ("basic".equalsIgnoreCase(method)) {
            String encodedId = URLEncoder.encode(id, StandardCharsets.UTF_8);
            String encodedSecret = secret != null ? URLEncoder.encode(secret, StandardCharsets.UTF_8) : "";
            String credentials = encodedId + ":" + encodedSecret;
            String basicHeader = "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
            context.getHeaders().set("Authorization", basicHeader);
        } else {
            // default is post
            context.getFormData().set("client_id", id);
            if (secret != null) {
                context.getFormData().set("client_secret", secret);
            }
        }
    }
}
