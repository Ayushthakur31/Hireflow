package com.hireflow.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "hireflow.storage")
public class StorageProperties {
    private String type = "local";
    private String localDir = "./storage/resumes";
    private long maxFileSizeBytes = 5_242_880L;
}
