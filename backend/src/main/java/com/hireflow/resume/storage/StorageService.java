package com.hireflow.resume.storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

/**
 * Storage abstraction decoupling resume persistence from local disk vs cloud object stores (e.g., AWS S3).
 */
public interface StorageService {

    StoredFile store(MultipartFile file, String subFolder, String extension);

    Resource loadAsResource(String storageKey);

    void delete(String storageKey);

    record StoredFile(String storageKey, String storedFilename, long sizeBytes, String checksumSha256) {
    }
}
