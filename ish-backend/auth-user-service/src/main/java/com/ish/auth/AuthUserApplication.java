package com.ish.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * Main application bootstrap for the ISH Authentication & User Management Service.
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.ish.auth", "com.ish.common"})
public class AuthUserApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthUserApplication.class, args);
    }
}
