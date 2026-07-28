package com.monocloud.backend;

import java.util.Map;

public class MonoCloudProviderMetadata {

    private String issuer;
    private String jwksUri;
    private String introspectionEndpoint;
    private String tokenEndpoint;
    private Map<String, String> mtlsEndpointAliases;

    public MonoCloudProviderMetadata() {}

    public MonoCloudProviderMetadata(
        String issuer,
        String jwksUri,
        String introspectionEndpoint,
        String tokenEndpoint,
        Map<String, String> mtlsEndpointAliases
    ) {
        this.issuer = issuer;
        this.jwksUri = jwksUri;
        this.introspectionEndpoint = introspectionEndpoint;
        this.tokenEndpoint = tokenEndpoint;
        this.mtlsEndpointAliases = mtlsEndpointAliases;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getJwksUri() {
        return jwksUri;
    }

    public void setJwksUri(String jwksUri) {
        this.jwksUri = jwksUri;
    }

    public String getIntrospectionEndpoint() {
        return introspectionEndpoint;
    }

    public void setIntrospectionEndpoint(String introspectionEndpoint) {
        this.introspectionEndpoint = introspectionEndpoint;
    }

    public String getTokenEndpoint() {
        return tokenEndpoint;
    }

    public void setTokenEndpoint(String tokenEndpoint) {
        this.tokenEndpoint = tokenEndpoint;
    }

    public Map<String, String> getMtlsEndpointAliases() {
        return mtlsEndpointAliases;
    }

    public void setMtlsEndpointAliases(Map<String, String> mtlsEndpointAliases) {
        this.mtlsEndpointAliases = mtlsEndpointAliases;
    }
}
