package com.digicache.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.digicache.models.Image;
import com.digicache.services.DBInitializer;
import com.digicache.services.ImageService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** End-to-end check of ImageService against a real SQLite database and local storage. */
class ImageServiceTest {

    @TempDir
    Path tempDir;

    private Connection connection;
    private ImageService service;
    private LocalImageStorage storage;

    @BeforeEach
    void setUp() throws Exception {
        connection = DriverManager.getConnection("jdbc:sqlite:" + tempDir.resolve("test.db"));
        new DBInitializer(connection).initializeDB();
        storage = new LocalImageStorage(tempDir.resolve("images"));
        service = new ImageService(connection, storage);
        service.createBox("box1");
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    @Test
    void storedImageCanBeReadBack() throws Exception {
        byte[] png = {(byte) 0x89, 'P', 'N', 'G'};
        String id = service.storeImage(png, "image/png", "box1");

        Image image = service.getImageById(id);
        assertArrayEquals(png, image.getData());
        assertEquals("image/png", image.getContentType());
        assertEquals("box1", image.getBoxId());
        assertEquals(true, Files.exists(tempDir.resolve("images/images/" + id + ".png")));
    }

    @Test
    void unknownImageReturnsNull() throws Exception {
        assertNull(service.getImageById("does-not-exist"));
    }

    @Test
    void backgroundImageIsReplaced() throws Exception {
        service.storeBackgroundImage(new byte[] {1}, "image/jpeg", "box1");
        service.storeBackgroundImage(new byte[] {2}, "image/jpeg", "box1");
        assertArrayEquals(new byte[] {2}, service.getBackgroundImage("box1"));
    }

    @Test
    void localStorageRejectsKeysOutsideItsFolder() {
        assertThrows(IOException.class, () -> storage.put("../escape.jpg", new byte[] {1}, "image/jpeg"));
    }
}
