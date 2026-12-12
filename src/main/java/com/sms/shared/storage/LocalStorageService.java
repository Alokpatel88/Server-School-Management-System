package com.sms.shared.storage;

import com.sms.shared.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class LocalStorageService implements StorageService {

    private final Path rootDir;

    public LocalStorageService(@Value("${app.storage.local-dir:./uploads}") String localDir) {
        this.rootDir = Path.of(localDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(String schoolCode, String folder, String originalFilename, InputStream content) {
        String cleanFilename = (originalFilename == null || originalFilename.isBlank())
                ? "file.bin"
                : originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
        String safeName = UUID.randomUUID() + "_" + cleanFilename;
        Path target = rootDir.resolve(schoolCode).resolve(folder).resolve(safeName).normalize();
        if (!target.startsWith(rootDir)) {
            throw new IllegalArgumentException("Invalid storage path");
        }
        try {
            Files.createDirectories(target.getParent());
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
            return rootDir.relativize(target).toString().replace("\\", "/");
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store file", e);
        }
    }

    @Override
    public Resource loadAsResource(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new ResourceNotFoundException("File", "empty");
        }
        Path target = rootDir.resolve(storageKey).normalize();
        if (!target.startsWith(rootDir) || !Files.exists(target) || !Files.isReadable(target)) {
            throw new ResourceNotFoundException("File", storageKey);
        }
        try {
            return new UrlResource(target.toUri());
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Failed to load file resource", e);
        }
    }

    @Override
    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) return;
        try {
            Path target = rootDir.resolve(storageKey).normalize();
            if (target.startsWith(rootDir)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
        }
    }
}
