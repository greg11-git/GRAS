package com.gras.grasbackend;

import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableScheduling
public class GrasBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(GrasBackendApplication.class, args);
    }

}
