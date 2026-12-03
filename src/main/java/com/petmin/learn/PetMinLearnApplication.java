package com.petmin.learn;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PetMinLearnApplication {

    public static void main(String[] args) {
        var context = SpringApplication.run(PetMinLearnApplication.class, args);
        if (context.getEnvironment().matchesProfiles("migrate-h2")) {
            context.close();
        }
    }
}
