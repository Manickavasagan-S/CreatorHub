package com.creatorhub.service;

import com.creatorhub.model.AuthToken;
import com.creatorhub.model.User;
import com.creatorhub.repository.AuthTokenRepository;
import com.creatorhub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {
    private static final Duration SESSION_LENGTH = Duration.ofHours(12);

    private final UserRepository users;
    private final AuthTokenRepository tokens;
    private final PasswordEncoder passwords;

    public record Session(String token, User user) {
    }

    /** The login can be a username or an email address. */
    public Session signIn(String login, String password) {
        String name = Checks.clean(login).toLowerCase(Locale.ROOT);
        User user = users.findByUsername(name).or(() -> users.findByEmail(name)).orElse(null);
        if (user == null || user.isDisabled() || user.getPasswordHash() == null || password == null
                || !passwords.matches(password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED,
                    "Check your username and password.");
        }
        tokens.deleteByExpiresAtBefore(Instant.now());
        String token = Tokens.create();
        AuthToken row = new AuthToken();
        row.setTokenHash(Tokens.hash(token));
        row.setUserId(user.getId());
        row.setExpiresAt(Instant.now().plus(SESSION_LENGTH));
        tokens.save(row);
        return new Session(token, user);
    }

    public void signOut(String token) {
        tokens.deleteById(Tokens.hash(token));
    }

    @Transactional(readOnly = true)
    public Optional<User> userFor(String token) {
        return tokens.findById(Tokens.hash(token))
                .filter(row -> row.getExpiresAt().isAfter(Instant.now()))
                .flatMap(row -> users.findById(row.getUserId()))
                .filter(user -> !user.isDisabled());
    }
}
