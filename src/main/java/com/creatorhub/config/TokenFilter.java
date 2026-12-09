package com.creatorhub.config;

import com.creatorhub.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/** Reads "Authorization: Bearer <token>" and signs the request in. */
class TokenFilter extends OncePerRequestFilter {
    private final AuthService auth;

    TokenFilter(AuthService auth) {
        this.auth = auth;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            auth.userFor(header.substring("Bearer ".length())).ifPresent(user -> {
                var role = new SimpleGrantedAuthority("ROLE_" + user.getRole().toUpperCase(Locale.ROOT));
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(user, null, List.of(role)));
            });
        }
        chain.doFilter(request, response);
    }
}
