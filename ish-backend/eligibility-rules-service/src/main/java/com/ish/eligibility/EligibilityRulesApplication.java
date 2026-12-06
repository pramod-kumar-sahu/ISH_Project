package com.ish.eligibility;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.ish.eligibility", "com.ish.common"})
public class EligibilityRulesApplication {

    public static void main(String[] args) {
        SpringApplication.run(EligibilityRulesApplication.class, args);
    }
}
