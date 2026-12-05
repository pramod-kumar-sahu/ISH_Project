package com.ish.intake;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * Main bootstrap class for the ISH Application Intake & Citizen Portal Service.
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.ish.intake", "com.ish.common"})
public class ApplicationIntakeApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApplicationIntakeApplication.class, args);
    }
}
