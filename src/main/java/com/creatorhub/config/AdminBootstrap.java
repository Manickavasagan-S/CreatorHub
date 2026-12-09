package com.creatorhub.config;

import com.creatorhub.model.Category;
import com.creatorhub.model.User;
import com.creatorhub.repository.CategoryRepository;
import com.creatorhub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * Creates the root admin and the starting categories on an empty database.
 * Does nothing once the admin username exists, so a changed password is never overwritten.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final UserRepository users;
    private final CategoryRepository categories;
    private final PasswordEncoder passwords;

    @Value("${app.admin.username}")
    private String username;
    @Value("${app.admin.password}")
    private String password;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String login = username.toLowerCase();
        if (users.findByUsername(login).isEmpty()) {
            User admin = new User();
            admin.setId("root-admin");
            admin.setName("Administrator");
            admin.setUsername(login);
            admin.setPasswordHash(passwords.encode(password));
            admin.setRole("admin");
            users.save(admin);
            log.info("Created root admin '{}'", admin.getUsername());
        }
        if (categories.count() == 0) {
            for (String name : List.of("UI Kits", "Templates", "Graphics", "Fonts", "E-books", "Code")) {
                Category category = new Category();
                category.setName(name);
                categories.save(category);
            }
        }
    }
}
