package com.ocworkdone.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.ocworkdone")
public class OcWorkDoneApplication {

    public static void main(String[] args) {
        SpringApplication.run(OcWorkDoneApplication.class, args);
    }
}
