package com.monocloud.backend.shared.clientauth;

@FunctionalInterface
public interface MonoCloudClientAuthentication {
    void apply(ClientAuthenticationContext context);
}
