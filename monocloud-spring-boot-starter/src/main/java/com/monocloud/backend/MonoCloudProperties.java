package com.monocloud.backend;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "monocloud.auth")
public class MonoCloudProperties {

    /**
     * MonoCloud tenant domain (e.g., https://tenant.monocloud.com)
     */
    private String tenantDomain;

    /**
     * Expected audience (API identifier)
     */
    private String audience;

    /**
     * Client ID for token introspection
     */
    private String clientID;

    /**
     * Client Secret for token introspection
     */
    private String clientSecret;

    /**
     * Client authentication method for introspection ("post" or "basic")
     */
    private String clientAuthenticationMethod = "post";

    /**
     * If true, JWTs will also be introspected rather than locally validated
     */
    private boolean introspectJwtTokens = false;

    /**
     * Allowed clock skew for timestamp validation (default 5 minutes)
     */
    private Duration clockSkew = Duration.ofMinutes(5);

    /**
     * Claim name to map to Principal name (default "sub")
     */
    private String nameClaimType = "sub";

    /**
     * Claim name for role/group authorities (default "groups")
     */
    private String roleClaimType = "groups";

    /**
     * Prefix for group authorities (default "GROUP_")
     */
    private String groupsAuthorityPrefix = "GROUP_";

    /**
     * If true, token introspection results will be cached
     */
    private boolean enableCaching = false;

    /**
     * Cache TTL duration for introspection results (default 5 minutes)
     */
    private Duration cacheDuration = Duration.ofMinutes(5);

    /**
     * Cache key prefix (default "")
     */
    private String cacheKeyPrefix = "";

    /**
     * Allowed JWS signature algorithms (default RS256)
     */
    private List<String> jwsAlgorithms = new ArrayList<>(List.of("RS256"));

    /**
     * If true, certificate-bound access tokens (RFC 8705 cnf) will be validated
     */
    private boolean validateCertificateBinding = false;

    // Getters and Setters

    public String getTenantDomain() {
        if (tenantDomain != null && !tenantDomain.startsWith("http://") && !tenantDomain.startsWith("https://")) {
            return "https://" + tenantDomain;
        }
        return tenantDomain;
    }

    public void setTenantDomain(String tenantDomain) {
        this.tenantDomain = tenantDomain;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public String getClientID() {
        return clientID;
    }

    public void setClientID(String clientID) {
        this.clientID = clientID;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public String getClientAuthenticationMethod() {
        return clientAuthenticationMethod;
    }

    public void setClientAuthenticationMethod(String clientAuthenticationMethod) {
        this.clientAuthenticationMethod = clientAuthenticationMethod;
    }

    public boolean getIntrospectJwtTokens() {
        return introspectJwtTokens;
    }

    public void setIntrospectJwtTokens(boolean introspectJwtTokens) {
        this.introspectJwtTokens = introspectJwtTokens;
    }

    public Duration getClockSkew() {
        return clockSkew;
    }

    public void setClockSkew(Duration clockSkew) {
        this.clockSkew = clockSkew;
    }

    public String getNameClaimType() {
        return nameClaimType;
    }

    public void setNameClaimType(String nameClaimType) {
        this.nameClaimType = nameClaimType;
    }

    public String getRoleClaimType() {
        return roleClaimType;
    }

    public void setRoleClaimType(String roleClaimType) {
        this.roleClaimType = roleClaimType;
    }

    public String getGroupsAuthorityPrefix() {
        return groupsAuthorityPrefix;
    }

    public void setGroupsAuthorityPrefix(String groupsAuthorityPrefix) {
        this.groupsAuthorityPrefix = groupsAuthorityPrefix;
    }

    public boolean getEnableCaching() {
        return enableCaching;
    }

    public void setEnableCaching(boolean enableCaching) {
        this.enableCaching = enableCaching;
    }

    public Duration getCacheDuration() {
        return cacheDuration;
    }

    public void setCacheDuration(Duration cacheDuration) {
        this.cacheDuration = cacheDuration;
    }

    public String getCacheKeyPrefix() {
        return cacheKeyPrefix;
    }

    public void setCacheKeyPrefix(String cacheKeyPrefix) {
        this.cacheKeyPrefix = cacheKeyPrefix;
    }

    public List<String> getJwsAlgorithms() {
        return jwsAlgorithms;
    }

    public void setJwsAlgorithms(List<String> jwsAlgorithms) {
        this.jwsAlgorithms = jwsAlgorithms;
    }

    public boolean getValidateCertificateBinding() {
        return validateCertificateBinding;
    }

    public void setValidateCertificateBinding(boolean validateCertificateBinding) {
        this.validateCertificateBinding = validateCertificateBinding;
    }
}

