package com.quantumsearch.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * Main API application
 */
@SpringBootApplication
@ComponentScan(basePackages = "com.quantumsearch")
public class QuantumSearchApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuantumSearchApiApplication.class, args);
    }
}
