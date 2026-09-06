package com.solarsaas;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@Slf4j
public class HelioraApplication {
    public static void main(String[] args) {
        SpringApplication.run(HelioraApplication.class, args);
    }

    @Bean
    public CommandLineRunner commandLineRunner() {
        return args -> {
            log.info("=== Heliora Core Database & Spatial Engine Booted Successfully ===");
        };
    }
}
