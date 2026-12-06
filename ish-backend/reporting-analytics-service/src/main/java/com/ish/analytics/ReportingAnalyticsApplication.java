package com.ish.analytics;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.ish.analytics", "com.ish.common"})
public class ReportingAnalyticsApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReportingAnalyticsApplication.class, args);
    }
}
