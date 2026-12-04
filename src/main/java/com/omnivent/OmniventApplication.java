package com.omnivent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the OmniVent application.
 * Spring Boot scans every sub-package of com.omnivent automatically.
 */
@SpringBootApplication
public class OmniventApplication {

    public static void main(String[] args) {
        SpringApplication.run(OmniventApplication.class, args);
    }
}
