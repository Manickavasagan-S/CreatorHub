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
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {
    private static final Duration SESSION_LENGTH = Duration.ofHours(12);
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9_.-]{3,60}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    /** Roles a visitor may pick when signing up. Admins are only created from .env. */
    private static final Set<String> SIGNUP_ROLES = Set.of("customer", "creator");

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

    /** Creates a customer or creator account and signs it in. */
    public Session register(String name, String username, String email, String password, String role) {
        String displayName = Checks.clean(name);
        String login = Checks.clean(username).toLowerCase(Locale.ROOT);
        String mail = Checks.clean(email).toLowerCase(Locale.ROOT);
        String kind = Checks.clean(role).toLowerCase(Locale.ROOT);
        Checks.check(!displayName.isEmpty() && displayName.length() <= 80, "Enter a name of up to 80 characters.");
        Checks.check(USERNAME.matcher(login).matches(),
                "Username must be 3-60 characters: letters, numbers, dot, dash or underscore.");
        Checks.check(mail.length() <= 255 && EMAIL.matcher(mail).matches(), "Enter a valid email address.");
        Checks.check(password != null && password.length() >= 8 && password.length() <= 72,
                "Password must be 8-72 characters.");
        Checks.check(SIGNUP_ROLES.contains(kind), "Choose a customer or creator account.");
        if (users.findByUsername(login).isPresent() || users.findByEmail(login).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "That username is taken.");
        }
        if (users.findByEmail(mail).isPresent() || users.findByUsername(mail).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with that email already exists.");
        }
        User user = new User();
        user.setId(UUID.randomUUID().toString());
        user.setName(displayName);
        user.setUsername(login);
        user.setEmail(mail);
        user.setPasswordHash(passwords.encode(password));
        user.setRole(kind);
        users.save(user);
        return signIn(login, password);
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
