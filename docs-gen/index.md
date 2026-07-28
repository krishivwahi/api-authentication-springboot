<div align="center">
  <a href="https://www.monocloud.com?utm_source=github&utm_medium=backend_java" target="_blank" rel="noopener noreferrer">
    <picture>
      <img src="MonoCloud.png" alt="MonoCloud Banner" width="400">
    </picture>
  </a>
</div>

# MonoCloud Backend SDK for Spring Boot

**MonoCloud Backend SDK for Spring Boot – secure access token validation for Spring Boot Web APIs and resource servers.**

[MonoCloud](https://www.monocloud.com?utm_source=github&utm_medium=backend_java) is a modern, developer-friendly Identity & Access Management platform.

This SDK enables **Spring Boot Web APIs** to validate incoming access tokens issued by MonoCloud. It is implemented as a standard Spring Boot auto-configuration starter (`monocloud-spring-boot-starter`), plugging directly into `SecurityFilterChain`, `@PreAuthorize`, and Spring Security's authorization system.

## Key Capabilities

- **JWT Access Token Validation**: Signature and claims verification against tenant JWKS endpoints
- **Opaque Token Introspection**: RFC 7662 token introspection for reference tokens
- **Automatic Token Routing**: Dynamic detection of JWT vs. opaque token formats on the hot path
- **OAuth 2.0 Access Token Profile (RFC 9068)**: Native support for `at+jwt` token header types
- **Scope & Group Mapping**: Automatic extraction of `SCOPE_` and `GROUP_` authorities
- **In-Flight Deduplication & Caching**: Collapses concurrent introspection calls and caches claims
- **mTLS Certificate Binding (RFC 8705)**: Validates `cnf.x5t#S256` thumbprints with Envoy XFCC and RFC 9440 header support
- **Multiple Client Auth Strategies**: Supports `client_secret_basic`, `client_secret_post`, `private_key_jwt`, SPIFFE SVIDs, and `tls_client_auth`

## Getting Started

### Maven

```xml
<dependency>
    <groupId>com.monocloud</groupId>
    <artifactId>monocloud-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Configuration (`application.yml`)

```yaml
monocloud:
  auth:
    tenant-domain: https://your-tenant.monocloud.com
    audience: https://api.example.com
```

### Spring Security Integration

```java
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        AuthenticationManagerResolver<HttpServletRequest> monoCloudResolver
    ) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/public").permitAll()
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .authenticationManagerResolver(monoCloudResolver)
            );
        return http.build();
    }
}
```
