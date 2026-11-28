package com.bookit.backend;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class BackendApplication {


    @Value("${bookit.mail.from:${spring.mail.username}}")
    private String fromEmail; // Removed 'static'

    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }

}
