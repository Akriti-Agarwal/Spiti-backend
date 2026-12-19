package org.project.spiti_valley;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SpitiValleyApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpitiValleyApplication.class, args);
    }
}
