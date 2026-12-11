package com.creatorhub.web;

import com.creatorhub.model.User;
import com.creatorhub.service.AuthService;
import com.creatorhub.service.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;
    private final CatalogService catalog;

    public record Credentials(String login, String password) {
    }

    public record Profile(String name, String bio) {
    }

    public record Registration(String name, String username, String email, String password, String role) {
    }

    @PostMapping("/auth/login")
    public AuthService.Session login(@RequestBody Credentials body) {
        return auth.signIn(body.login(), body.password());
    }

    @PostMapping("/auth/register")
    public AuthService.Session register(@RequestBody Registration body) {
        return auth.register(body.name(), body.username(), body.email(), body.password(), body.role());
    }

    @PostMapping("/auth/logout")
    public Map<String, Boolean> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String header) {
        auth.signOut(header.substring("Bearer ".length()));
        return Map.of("ok", true);
    }

    @GetMapping("/profile")
    public User profile(@AuthenticationPrincipal User user) {
        return user;
    }

    @PatchMapping("/profile")
    public User updateProfile(@AuthenticationPrincipal User user, @RequestBody Profile body) {
        return catalog.updateProfile(user, body.name(), body.bio());
    }
}
