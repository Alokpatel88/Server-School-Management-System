package com.sms.shared.storage;

import org.springframework.core.io.Resource;

import java.io.InputStream;

public interface StorageService {
    String store(String schoolCode, String folder, String originalFilename, InputStream content);
    Resource loadAsResource(String storageKey);
    void delete(String storageKey);
}
