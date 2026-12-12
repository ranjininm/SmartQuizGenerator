package com.quizgenerator.smartquiz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point. Spring Boot scans this package and its sub-packages for controllers/services. */
@SpringBootApplication
public class SmartquizApplication {
    public static void main(String[] args) {
        SpringApplication.run(SmartquizApplication.class, args);
    }
}
