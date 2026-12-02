package com.projectgreen;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class ProjectGreenApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProjectGreenApplication.class, args);
    }
}
