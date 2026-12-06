package com.ish.document;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.ish.document", "com.ish.common"})
public class DocumentCorrespondenceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocumentCorrespondenceApplication.class, args);
    }
}
