<div align="center">
  <a href="https://www.monocloud.com?utm_source=github&utm_medium=backend_java" target="_blank" rel="noopener noreferrer">
    <picture>
      <img src="MonoCloud.png" alt="MonoCloud Banner" width="400">
    </picture>
  </a>
  <div align="right">
    <a href="https://github.com/krishivwahi/api-authentication-springboot" target="_blank">
      <img src="https://img.shields.io/badge/version-1.0.0--SNAPSHOT-blue.svg" alt="Version" />
    </a>
    <a href="https://opensource.org/licenses/MIT">
      <img src="https://img.shields.io/:license-MIT-blue.svg?style=flat" alt="License: MIT" />
    </a>
    <a href="https://github.com/krishivwahi/api-authentication-springboot/actions/workflows/build.yaml">
      <img src="https://github.com/krishivwahi/api-authentication-springboot/actions/workflows/build.yaml/badge.svg" alt="Build Status" />
    </a>
  </div>
</div>

## Introduction

**MonoCloud Backend SDK for Spring Boot – secure access token validation for Spring Boot Web APIs and resource servers.**

[MonoCloud](https://www.monocloud.com?utm_source=github&utm_medium=backend_java) is a modern, developer-friendly Identity & Access Management platform.

This SDK enables **Spring Boot Web APIs** to validate incoming access tokens issued by MonoCloud. It is implemented as a standard Spring Boot auto-configuration starter (`monocloud-spring-boot-starter`), plugging directly into `SecurityFilterChain`, `@PreAuthorize`, and Spring Security's authorization system.

The SDK handles:

- **JWT access token validation** with signature and claims verification against tenant JWKS endpoints
- **Opaque token introspection** via the OpenID Connect RFC 7662 introspection endpoint
- **Automatic token format detection** (JWT vs. opaque) on the hot path
- **RFC 9068 (`at+jwt`) header support** for standard OAuth 2.0 access token profile compliance
- **Scope and group-based authorization** mapped directly to Spring Security `GrantedAuthority` collections (`SCOPE_`, `GROUP_`)
- **In-flight deduplication & caching** of introspection responses
- **mTLS certificate-bound token validation** (RFC 8705 `cnf` / `x5t#S256`) with support for Envoy XFCC and RFC 9440 headers
- **Multiple client authentication methods** for introspection: `client_secret_basic`, `client_secret_post`, `private_key_jwt`, SPIFFE SVIDs, and `tls_client_auth`

## 📘 Documentation

- **Quickstart Guide:** [`QUICKSTART.md`](QUICKSTART.md)
- **SDK Technical Reference:** [`docs/reference.md`](docs/reference.md)
- **Official Documentation:** [https://www.monocloud.com/docs](https://www.monocloud.com/docs?utm_source=github&utm_medium=backend_java)

## Supported Platforms

This SDK supports applications targeting **Java >= 17** and **Spring Boot >= 3.0**

## 🚀 Getting Started

### Requirements

- A **MonoCloud tenant**
- An **API identifier** (the audience for your API)
- For **opaque token introspection**: a **Client ID** and a client authentication method (e.g. a client secret)

### Installation

#### Maven

```xml
<dependency>
    <groupId>com.monocloud</groupId>
    <artifactId>monocloud-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

#### Gradle (Kotlin DSL)

```kotlin
implementation("com.monocloud:monocloud-spring-boot-starter:1.0.0")
```

### Configuration (`application.yml`)

Configure your MonoCloud tenant domain and API audience in `src/main/resources/application.yml`:

```yaml
monocloud:
  auth:
    tenant-domain: https://<your-tenant-domain>.monocloud.com
    audience: https://<your-api-identifier>
    role-claim-type: groups
    groups-authority-prefix: "GROUP_"
```

> [!CAUTION]
> Do not hardcode client secrets in source files. Load sensitive values from environment variables or secure secret stores (e.g. `${MONOCLOUD_CLIENT_SECRET}`).

---

### Usage

#### 1. Configure Spring Security

Register the auto-configured `AuthenticationManagerResolver<HttpServletRequest>` bean in your `SecurityFilterChain`:

```java
package com.example.api;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManagerResolver;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        AuthenticationManagerResolver<HttpServletRequest> monoCloudResolver
    ) throws Exception {
        http
            .authorizeHttpRequests(authorize -> authorize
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

#### 2. Protect API Endpoints with `@PreAuthorize`

```java
package com.example.api;

import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApiController {

    // Public Endpoint
    @GetMapping("/public")
    public Map<String, String> publicEndpoint() {
        return Map.of("status", "Public endpoint accessible without authentication");
    }

    // Protected by Scope
    @GetMapping("/read-data")
    @PreAuthorize("hasAuthority('SCOPE_read')")
    public Map<String, String> readData(Authentication authentication) {
        return Map.of("data", "Protected data for " + authentication.getName());
    }

    // Protected by Group / Role
    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('GROUP_admin')")
    public Map<String, String> adminOnly(Authentication authentication) {
        return Map.of("status", "Welcome Admin " + authentication.getName());
    }
}
```

---

#### Validate Opaque Tokens (Introspection)

Opaque (reference) tokens are validated by calling your tenant's RFC 7662 introspection endpoint. Configure your client credentials in `application.yml`:

```yaml
monocloud:
  auth:
    tenant-domain: https://<your-tenant-domain>.monocloud.com
    audience: https://<your-api-identifier>
    client-id: <your-client-id>
    client-secret: ${MONOCLOUD_CLIENT_SECRET}
    client-authentication-method: post
    enable-caching: true
    cache-duration: 5m
```

The SDK **detects the token format automatically** — JWTs are validated locally against tenant public keys (JWKS), and opaque tokens are introspected. To force introspection even for JWTs, set `monocloud.auth.introspect-jwt-tokens: true`.

#### Target Custom Trust Stores

If your tenant uses custom mTLS Trust Stores, append the trust store path to your `tenant-domain`:

```yaml
monocloud:
  auth:
    tenant-domain: https://<your-tenant-domain>.monocloud.com/truststores/<trust-store-id>
    validate-certificate-binding: true
```

The SDK automatically resolves discovery metadata, `mtls_endpoint_aliases`, and signing keys for the targeted trust store.

---

## Configuration Properties Reference

| Property | Default | Description |
| :--- | :--- | :--- |
| `monocloud.auth.tenant-domain` | *Required* | MonoCloud tenant domain (e.g. `https://tenant.monocloud.com`) |
| `monocloud.auth.audience` | *Required* | Expected audience / API identifier |
| `monocloud.auth.client-id` | `null` | Client ID for token introspection |
| `monocloud.auth.client-secret` | `null` | Client Secret for token introspection |
| `monocloud.auth.client-authentication-method` | `post` | Client authentication method for introspection (`post` or `basic`) |
| `monocloud.auth.introspect-jwt-tokens` | `false` | Force introspection for JWT access tokens |
| `monocloud.auth.clock-skew` | `5m` | Allowed clock skew for expiration checks |
| `monocloud.auth.name-claim-type` | `sub` | Token claim mapped to Principal name |
| `monocloud.auth.role-claim-type` | `groups` | Token claim mapped to group/role authorities |
| `monocloud.auth.groups-authority-prefix` | `GROUP_` | Prefix for group authorities |
| `monocloud.auth.enable-caching` | `false` | Enable caching of opaque token introspection results |
| `monocloud.auth.cache-duration` | `5m` | Cache TTL duration for introspection results |
| `monocloud.auth.validate-certificate-binding` | `false` | Validate mTLS certificate-bound tokens (`cnf.x5t#S256`) |

---

## When should I use `monocloud-spring-boot-starter`?

Use **`monocloud-spring-boot-starter`** if you are building a **Spring Boot API** that needs to validate MonoCloud access tokens from incoming requests.

This starter is a great fit if you:

- Are building a **Spring Boot REST API** or **Resource Server**
- Need to validate **JWT** or **opaque** access tokens seamlessly
- Want **scope and group-based authorization** through `@PreAuthorize`
- Need to **validate certificate binding** for mTLS-protected access tokens

> This SDK is for **API protection** (validating access tokens). To manage users, clients, and groups programmatically, use the MonoCloud Management SDKs instead.

---

## 🤝 Contributing & Support

### Issues & Feedback

- Use **GitHub Issues** for bug reports and feature requests.
- For tenant or account-specific help, contact MonoCloud Support through your dashboard.

### Security

Do **not** report security issues publicly. Please follow the contact instructions at: [https://www.monocloud.com/contact](https://www.monocloud.com/contact?utm_source=github&utm_medium=backend_java)

---

## 📄 License

Licensed under the **MIT License**. See the included [`LICENSE`](LICENSE) file.
