package com.samrisk.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.samrisk")
public class SamRiskApplication {

    public static void main(String[] args) {
        SpringApplication.run(SamRiskApplication.class, args);
    }
}
