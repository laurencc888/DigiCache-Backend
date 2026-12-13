package com.digicache.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Stores images as files in a directory on local disk
 * (on Railway, a persistent volume). This is the default backend.
 */
public class LocalImageStorage implements ImageStorage {

    private final Path baseDir;

    public LocalImageStorage(Path baseDir) throws IOException {
        this.baseDir = baseDir;
        Files.createDirectories(baseDir);
    }

    @Override
    public void put(String key, byte[] data, String contentType) throws IOException {
        Path target = resolve(key);
        Files.createDirectories(target.getParent());
        Files.write(target, data);
    }

    @Override
    public byte[] get(String key) throws IOException {
        Path path = resolve(key);
        if (Files.exists(path)) {
            return Files.readAllBytes(path);
        }
        // Rows saved before storage keys existed hold a full file path instead of a key.
        Path legacy = Paths.get(key);
        if (Files.exists(legacy)) {
            return Files.readAllBytes(legacy);
        }
        return null;
    }

    @Override
    public void delete(String key) throws IOException {
        Files.deleteIfExists(resolve(key));
    }

    private Path resolve(String key) throws IOException {
        Path path = baseDir.resolve(key).normalize();
        // Reject keys like "../../etc/passwd" that would escape the storage directory.
        if (!path.startsWith(baseDir.normalize())) {
            throw new IOException("Invalid storage key: " + key);
        }
        return path;
    }
}
