package ru.mediaportal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@EnableCaching
@SpringBootApplication
public class MediaPortalApplication {
    public static void main(String[] args) {
        SpringApplication.run(MediaPortalApplication.class, args);
    }
}
