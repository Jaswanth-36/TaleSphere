package com.talesphere;
    
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TalesphereApplication {
    public static void main(String[] args) { SpringApplication.run(TalesphereApplication.class, args); }
}
