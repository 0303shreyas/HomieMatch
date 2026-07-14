package com.homiematch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * HomieMatch AI - Rent & Flatmate Finder
 * Entry point for the Spring Boot backend.
 */
@SpringBootApplication
@EnableAsync
public class HomieMatchApplication {
    public static void main(String[] args) {
        SpringApplication.run(HomieMatchApplication.class, args);
    }
}
