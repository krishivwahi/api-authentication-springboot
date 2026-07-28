package com.example.sample;

import java.util.HashMap;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ApiController {

    @GetMapping("/public")
    public Map<String, String> publicEndpoint() {
        return Map.of("message", "This is a public endpoint accessible without authentication");
    }

    @GetMapping("/user")
    @PreAuthorize("hasAuthority('SCOPE_read')")
    public Map<String, String> userEndpoint(Authentication authentication) {
        return Map.of(
            "message", "Hello " + authentication.getName() + "! You have the required SCOPE_read authority.",
            "user", authentication.getName()
        );
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('GROUP_admin')")
    public Map<String, String> adminEndpoint(Authentication authentication) {
        return Map.of(
            "message", "Welcome Admin " + authentication.getName() + "! You belong to GROUP_admin.",
            "user", authentication.getName()
        );
    }

    @GetMapping("/profile")
    public Map<String, Object> profileEndpoint(Authentication authentication) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("principal", authentication.getName());
        profile.put("authorities", authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
        profile.put("details", authentication.getPrincipal().toString());
        return profile;
    }
}
