package com.ish.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.ish.payment", "com.ish.common"})
public class BenefitPaymentApplication {

    public static void main(String[] args) {
        SpringApplication.run(BenefitPaymentApplication.class, args);
    }
}
