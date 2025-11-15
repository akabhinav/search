package com.quantumsearch.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * Main web application
 */
@SpringBootApplication
@ComponentScan(basePackages = "com.quantumsearch")
public class QuantumSearchWebApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuantumSearchWebApplication.class, args);
    }
}
