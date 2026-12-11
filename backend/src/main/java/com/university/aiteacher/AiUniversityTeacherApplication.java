package com.university.aiteacher;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class AiUniversityTeacherApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiUniversityTeacherApplication.class, args);
    }
}
