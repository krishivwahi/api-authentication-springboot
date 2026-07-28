# Quickstart Guide: MonoCloud Spring Boot Starter

This single-page guide will walk you through securing your Spring Boot Web API with MonoCloud in under 5 minutes.

---

## 1. Add the Dependency

Add `monocloud-spring-boot-starter` to your project:

### Maven (`pom.xml`)

```xml
<dependency>
    <groupId>com.monocloud</groupId>
    <artifactId>monocloud-spring-boot-starter</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### Gradle (`build.gradle.kts`)

```kotlin
implementation("com.monocloud:monocloud-spring-boot-starter:1.0.0-SNAPSHOT")
```

---

## 2. Configure `application.yml`

Specify your MonoCloud tenant domain and API audience in `src/main/resources/application.yml`:

```yaml
monocloud:
  auth:
    tenant-domain: https://your-tenant.monocloud.com
    audience: https://api.example.com
    role-claim-type: groups
    groups-authority-prefix: "GROUP_"
```

---

## 3. Configure Spring Security

Register the auto-configured `AuthenticationManagerResolver<HttpServletRequest>` in your `SecurityFilterChain`:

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

---

## 4. Protect API Endpoints

Use Spring Security's `@PreAuthorize` to enforce scope and group-based authorization:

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

    // Public Endpoint (No Authentication)
    @GetMapping("/public")
    public Map<String, String> publicEndpoint() {
        return Map.of("status", "Public endpoint");
    }

    // Protected by Scope: Requires 'read' scope in token
    @GetMapping("/data")
    @PreAuthorize("hasAuthority('SCOPE_read')")
    public Map<String, String> readData(Authentication auth) {
        return Map.of("data", "Protected data for " + auth.getName());
    }

    // Protected by Group: Requires 'admin' group in token
    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('GROUP_admin')")
    public Map<String, String> adminOnly(Authentication auth) {
        return Map.of("status", "Admin access granted for " + auth.getName());
    }
}
```

---

## 5. Test Your API

Send a request with a valid MonoCloud Bearer token:

```bash
curl -i -H "Authorization: Bearer <your-access-token>" http://localhost:8080/api/data
```

Response:
```http
HTTP/1.1 200 OK
Content-Type: application/json

{"data":"Protected data for user_123"}
```
