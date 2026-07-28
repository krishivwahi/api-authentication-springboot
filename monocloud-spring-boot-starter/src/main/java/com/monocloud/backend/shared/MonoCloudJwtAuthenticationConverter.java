package com.monocloud.backend.shared;

import com.monocloud.backend.MonoCloudProperties;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public class MonoCloudJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final MonoCloudProperties properties;

    public MonoCloudJwtAuthenticationConverter() {
        this(new MonoCloudProperties());
    }

    public MonoCloudJwtAuthenticationConverter(MonoCloudProperties properties) {
        this.properties = properties != null ? properties : new MonoCloudProperties();
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        String nameClaimType = properties.getNameClaimType();
        String name = jwt.hasClaim(nameClaimType) ? jwt.getClaimAsString(nameClaimType) : jwt.getSubject();
        return new JwtAuthenticationToken(jwt, authorities, name);
    }

    public Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        return extractAuthoritiesFromMap(jwt.getClaims());
    }

    public Collection<GrantedAuthority> extractAuthoritiesFromMap(Map<String, Object> claims) {
        List<GrantedAuthority> authorities = new ArrayList<>();

        if (claims == null) {
            return authorities;
        }

        // 1. Extract scopes
        if (claims.containsKey("scope")) {
            Object scopeClaim = claims.get("scope");
            if (scopeClaim instanceof String scopeStr && !scopeStr.isBlank()) {
                String[] scopes = scopeStr.split(" ");
                for (String scope : scopes) {
                    if (!scope.isBlank()) {
                        authorities.add(new SimpleGrantedAuthority("SCOPE_" + scope));
                    }
                }
            } else if (scopeClaim instanceof Collection<?> scopeList) {
                for (Object s : scopeList) {
                    if (s instanceof String scope && !scope.isBlank()) {
                        authorities.add(new SimpleGrantedAuthority("SCOPE_" + scope));
                    }
                }
            }
        }

        // 2. Extract groups / roles
        String roleClaim = properties.getRoleClaimType();
        if (roleClaim != null && claims.containsKey(roleClaim)) {
            Object groupsObj = claims.get(roleClaim);
            String prefix = properties.getGroupsAuthorityPrefix() != null ? properties.getGroupsAuthorityPrefix() : "";
            processGroupsObject(groupsObj, prefix, authorities);
        }

        return authorities;
    }

    @SuppressWarnings("unchecked")
    public static void processGroupsObject(Object groupsObj, String prefix, List<GrantedAuthority> authorities) {
        if (groupsObj instanceof Collection<?> collection) {
            for (Object item : collection) {
                if (item instanceof String str && !str.isBlank()) {
                    authorities.add(new SimpleGrantedAuthority(prefix + str));
                } else if (item instanceof Map<?, ?> map) {
                    Object id = map.get("id");
                    Object name = map.get("name");
                    if (id != null && !id.toString().isBlank()) {
                        authorities.add(new SimpleGrantedAuthority(prefix + id));
                    }
                    if (name != null && !name.toString().isBlank() && !name.equals(id)) {
                        authorities.add(new SimpleGrantedAuthority(prefix + name));
                    }
                }
            }
        } else if (groupsObj instanceof String str && !str.isBlank()) {
            authorities.add(new SimpleGrantedAuthority(prefix + str));
        }
    }
}

