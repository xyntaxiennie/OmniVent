package com.omnivent.config;

import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Runs once at startup and reports in the console whether the application
 * is connected to omnivent_db and whether the four required tables exist.
 * It only reads; it never changes the database.
 */
@Component
public class DatabaseConnectionChecker implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnectionChecker.class);
    private static final List<String> REQUIRED_TABLES =
            List.of("users", "events", "event_schedules", "reservations");

    private final JdbcTemplate jdbc;

    public DatabaseConnectionChecker(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(String... args) {
        try {
            String db = jdbc.queryForObject("SELECT DATABASE()", String.class);
            List<String> existing = jdbc.queryForList(
                    "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE()",
                    String.class).stream().map(String::toLowerCase).collect(Collectors.toList());

            log.info("Connected to database '{}'.", db);

            List<String> missing = REQUIRED_TABLES.stream()
                    .filter(t -> !existing.contains(t)).collect(Collectors.toList());
            if (missing.isEmpty()) {
                log.info("All required tables found: {}", REQUIRED_TABLES);
            } else {
                log.warn("Missing tables: {}. Import database/omnivent_db.sql through phpMyAdmin.", missing);
            }
        } catch (Exception ex) {
            log.error("Database check failed: {}", ex.getMessage());
        }
    }
}
