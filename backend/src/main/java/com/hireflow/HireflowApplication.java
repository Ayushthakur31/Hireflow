package com.hireflow;

import com.hireflow.config.StorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableJpaAuditing
@EnableAsync
@EnableConfigurationProperties(StorageProperties.class)
public class HireflowApplication {

    public static void main(String[] args) {
        SpringApplication.run(HireflowApplication.class, args);
    }
}
