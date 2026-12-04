package com.omnivent.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.omnivent.service.UserService;

/**
 * Creates the default organizer account on first startup, so its password is hashed with BCrypt.
 * Credentials come from application.properties. Change the password after your first login.
 */
@Component
@Order(1)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserService userService;
    private final String name;
    private final String email;
    private final String password;

    public DataInitializer(UserService userService,
                           @Value("${omnivent.default-organizer.name}") String name,
                           @Value("${omnivent.default-organizer.email}") String email,
                           @Value("${omnivent.default-organizer.password}") String password) {
        this.userService = userService;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        try {
            if (userService.createOrganizerIfMissing(name, email, password, "09000000000")) {
                log.info("Default organizer account created: {}", email);
            } else {
                log.info("Default organizer account already exists: {}", email);
            }
        } catch (Exception ex) {
            log.error("Could not create the default organizer (is omnivent_db imported?): {}", ex.getMessage());
        }
    }
}
