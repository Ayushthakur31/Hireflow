package com.hireflow.resume.storage;

import com.hireflow.config.StorageProperties;
import com.hireflow.exception.FileStorageException;
import com.hireflow.exception.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "hireflow.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalStorageService implements StorageService {

    private final StorageProperties storageProperties;
    private Path rootLocation;

    @PostConstruct
    void init() {
        try {
            this.rootLocation = Paths.get(storageProperties.getLocalDir()).toAbsolutePath().normalize();
            Files.createDirectories(this.rootLocation);
        } catch (IOException ex) {
            throw new FileStorageException("Could not initialize local storage directory", ex);
        }
    }

    @Override
    public StoredFile store(MultipartFile file, String subFolder, String extension) {
        try {
            String safeSubFolder = subFolder.replaceAll("[^a-zA-Z0-9_-]", "");
            Path targetDir = rootLocation.resolve(safeSubFolder).normalize();
            if (!targetDir.startsWith(rootLocation)) {
                throw new FileStorageException("Invalid storage path");
            }
            Files.createDirectories(targetDir);

            String storedFilename = UUID.randomUUID() + extension;
            Path targetFile = targetDir.resolve(storedFilename).normalize();
            if (!targetFile.startsWith(rootLocation)) {
                throw new FileStorageException("Cannot store file outside configured storage root");
            }

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = file.getInputStream();
                 DigestInputStream dis = new DigestInputStream(in, digest)) {
                Files.copy(dis, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }

            String checksum = HexFormat.of().formatHex(digest.digest());
            String storageKey = safeSubFolder + "/" + storedFilename;
            return new StoredFile(storageKey, storedFilename, file.getSize(), checksum);
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new FileStorageException("Failed to store resume file securely", ex);
        }
    }

    @Override
    public Resource loadAsResource(String storageKey) {
        try {
            Path filePath = resolveSafePath(storageKey);
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Resume file not found on storage");
            }
            return resource;
        } catch (MalformedURLException ex) {
            throw new FileStorageException("Invalid file location", ex);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            Path filePath = resolveSafePath(storageKey);
            Files.deleteIfExists(filePath);
        } catch (IOException ex) {
            throw new FileStorageException("Failed to delete resume file", ex);
        }
    }

    private Path resolveSafePath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new FileStorageException("Storage key is missing");
        }
        Path resolved = rootLocation.resolve(storageKey).normalize();
        if (!resolved.startsWith(rootLocation)) {
            throw new FileStorageException("Access outside configured storage directory is prohibited");
        }
        return resolved;
    }
}
