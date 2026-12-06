package com.ish.verification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * Main bootstrap class for ISH Verification & External Integration Hub.
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.ish.verification", "com.ish.common"})
public class VerificationIntegrationApplication {

    public static void main(String[] args) {
        SpringApplication.run(VerificationIntegrationApplication.class, args);
    }
}
