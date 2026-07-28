# SDK Reference: MonoCloud Spring Boot Starter

This document provides complete technical reference for all public classes, abstractions, and configuration properties in `monocloud-spring-boot-starter`.

---

## Core Classes & Architecture

### 1. `MonoCloudAutoConfiguration`
- **Package**: `com.monocloud.backend`
- **Description**: Spring Boot `@AutoConfiguration` entry point. Registers `AuthenticationManagerResolver<HttpServletRequest>`, `MonoCloudProperties`, `MonoCloudMetadataManager`, and introspectors automatically when included on the classpath.

### 2. `MonoCloudAuthenticationManagerResolver`
- **Package**: `com.monocloud.backend`
- **Description**: Implements Spring Security's `AuthenticationManagerResolver<HttpServletRequest>`. Automatically routes incoming bearer tokens:
  - **JWT Tokens**: Validates locally using `JwtDecoder` against tenant public keys (JWKS). Supports standard RFC 9068 `at+jwt` JOSE headers.
  - **Opaque Tokens**: Delegates to RFC 7662 `OpaqueTokenIntrospector`.
  - **Certificate Binding**: Validates RFC 8705 `cnf.x5t#S256` SHA-256 certificate thumbprints when mTLS is enabled.

### 3. `MonoCloudProperties`
- **Package**: `com.monocloud.backend`
- **Description**: Configuration properties bound to the `monocloud.auth` prefix in `application.yml`.

| Property | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `tenant-domain` | `String` | *Required* | MonoCloud tenant domain URL (e.g., `https://tenant.monocloud.dev`) |
| `audience` | `String` | *Required* | Expected audience / API identifier |
| `client-id` | `String` | `null` | Client ID for token introspection |
| `client-secret` | `String` | `null` | Client Secret for token introspection |
| `client-authentication-method` | `String` | `"post"` | Client authentication method (`"post"` or `"basic"`) |
| `introspect-jwt-tokens` | `boolean` | `false` | Force RFC 7662 introspection for JWT tokens |
| `clock-skew` | `Duration` | `5m` | Allowed clock skew for timestamp validation |
| `name-claim-type` | `String` | `"sub"` | Claim name mapped to Principal name |
| `role-claim-type` | `String` | `"groups"` | Claim name mapped to group/role authorities |
| `groups-authority-prefix` | `String` | `"GROUP_"` | Prefix prepended to group authorities |
| `enable-caching` | `boolean` | `false` | Enables caching of opaque introspection results |
| `cache-duration` | `Duration` | `5m` | Introspection cache TTL duration |
| `validate-certificate-binding` | `boolean` | `false` | Enforces mTLS `cnf.x5t#S256` thumbprint validation |

---

## Shared Utilities & Introspectors

### 4. `MonoCloudJwtAuthenticationConverter`
- **Package**: `com.monocloud.backend.shared`
- **Description**: Extracts `GrantedAuthority` collections from JWT and Opaque token claims:
  - Scopes are converted to `SCOPE_<scope_name>`
  - Groups/Roles are converted to `<prefix><group_name>` (default `GROUP_<name>`)

### 5. `MonoCloudTokenIntrospector`
- **Package**: `com.monocloud.backend.shared`
- **Description**: Standard RFC 7662 token introspector using Spring `RestClient`.

### 6. `DedupingOpaqueTokenIntrospector`
- **Package**: `com.monocloud.backend.shared`
- **Description**: Prevents thundering herd problems by de-duplicating concurrent in-flight introspection HTTP requests for identical token strings.

### 7. `MonoCloudCachingOpaqueTokenIntrospector`
- **Package**: `com.monocloud.backend.shared`
- **Description**: Decorates an `OpaqueTokenIntrospector` with Spring `CacheManager` caching. Includes scheme discrimination in cache keys to prevent cross-tenant key collision.

### 8. `CertificateBindingValidator` & `CertificateRetriever`
- **Package**: `com.monocloud.backend.shared`
- **Description**: Handles mTLS RFC 8705 certificate thumbprint verification against `cnf.x5t#S256` claims:
  - `CertificateRetriever.ServletAttribute`: Extracts client cert from Servlet request attributes
  - `CertificateRetriever.EnvoyXfcc`: Extracts client cert from Envoy Proxy `X-Forwarded-Client-Cert` headers
  - `CertificateRetriever.Rfc9440`: Extracts client cert from RFC 9440 `Client-Cert` headers

---

## Client Authentication Strategies (`shared.clientauth`)

- **`MonoCloudClientAuthentication`**: Functional interface for client authentication strategies.
- **`ClientSecretAuthentication`**: `client_secret_post` and `client_secret_basic` strategies.
- **`JwtAssertionAuthentication`**: `private_key_jwt` client assertion strategy using Nimbus JOSE/JWT.
- **`TlsClientAuthentication`**: `tls_client_auth` mTLS client authentication strategy.
- **`SpiffeJwtAuthentication`**: SPIFFE SVID client assertion strategy.
