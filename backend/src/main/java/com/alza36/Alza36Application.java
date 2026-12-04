package com.alza36;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * A single Spring Boot application. Code is laid out by layer first, then by feature:
 * {@code api/<feature>} (controllers), {@code model/<feature>} (records, events, messages) and
 * {@code service/<feature>} (business logic, with repositories under {@code internal}). {@code shared} holds the
 * technical infrastructure every layer uses. {@code ArchitectureTests} keeps this layout intact.
 */
@SpringBootApplication
@EnableScheduling
public class Alza36Application {

    public static void main(String[] args) {
        SpringApplication.run(Alza36Application.class, args);
    }
}
