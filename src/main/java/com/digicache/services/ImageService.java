package com.digicache.services;

import com.digicache.models.Image;
import com.digicache.storage.ImageStorage;
import com.digicache.storage.ImageStorageFactory;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Saves and loads box images. The database keeps each image's metadata and
 * a storage key (in the image_path column); the bytes live in ImageStorage,
 * which is local disk or Amazon S3 depending on configuration.
 */
public class ImageService {

    private final Connection connection;
    private final ImageStorage storage;

    public ImageService(Connection connection) {
        this(connection, ImageStorageFactory.get());
    }

    public ImageService(Connection connection, ImageStorage storage) {
        this.connection = connection;
        this.storage = storage;
    }

    /** Stores an image for a box and returns its new id. */
    public String storeImage(byte[] data, String contentType, String boxId) throws SQLException, IOException {
        String imageId = UUID.randomUUID().toString();
        String key = "images/" + imageId + extensionFor(contentType);

        // Upload the bytes first, so a database row never points at a missing file.
        storage.put(key, data, contentType);

        try {
            String insertContent = "INSERT INTO box_contents (box_id, item_id) VALUES (?, ?)";
            try (PreparedStatement stmt = connection.prepareStatement(insertContent)) {
                stmt.setString(1, boxId);
                stmt.setString(2, imageId);
                stmt.executeUpdate();
            }

            String insertImage = "INSERT INTO images (id, box_id, image_path, content_type, created_at) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement stmt = connection.prepareStatement(insertImage)) {
                stmt.setString(1, imageId);
                stmt.setString(2, boxId);
                stmt.setString(3, key);
                stmt.setString(4, contentType);
                stmt.setTimestamp(5, Timestamp.valueOf(LocalDateTime.now()));
                stmt.executeUpdate();
            }
        } catch (SQLException e) {
            // Don't leave an orphaned object in storage if the database write failed.
            storage.delete(key);
            throw e;
        }
        return imageId;
    }

    public void createBox(String boxId) throws SQLException {
        String insert = "INSERT INTO box_ids (id) VALUES (?)";
        try (PreparedStatement stmt = connection.prepareStatement(insert)) {
            stmt.setString(1, boxId);
            stmt.executeUpdate();
            System.out.println("Box created: " + boxId);
        }
    }

    /** Stores (or replaces) the background image for a box. */
    public void storeBackgroundImage(byte[] data, String contentType, String boxId) throws SQLException, IOException {
        String key = "backgrounds/" + boxId + extensionFor(contentType);
        storage.put(key, data, contentType);

        String sql = "INSERT OR REPLACE INTO background_images (box_id, image_path) VALUES (?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, boxId);
            stmt.setString(2, key);
            stmt.executeUpdate();
        }
        System.out.println("Background image stored for box: " + boxId);
    }

    /** Returns the background image bytes for a box, or null if it has none. */
    public byte[] getBackgroundImage(String boxId) throws SQLException, IOException {
        String query = "SELECT image_path FROM background_images WHERE box_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(query)) {
            stmt.setString(1, boxId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String key = rs.getString("image_path");
                    if (key != null && !key.isEmpty()) {
                        return storage.get(key);
                    }
                }
            }
        }
        return null;
    }

    /** Returns an image with its bytes and metadata, or null if the id is unknown. */
    public Image getImageById(String id) throws SQLException, IOException {
        String sql = "SELECT id, box_id, image_path, content_type, created_at FROM images WHERE id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Image image = new Image();
                image.setId(rs.getString("id"));
                image.setBoxId(rs.getString("box_id"));

                String key = rs.getString("image_path");
                if (key != null && !key.isEmpty()) {
                    image.setData(storage.get(key));
                }

                String contentType = rs.getString("content_type");
                image.setContentType(contentType != null ? contentType : "image/jpeg");

                Timestamp timestamp = rs.getTimestamp("created_at");
                image.setCreatedAt(timestamp != null ? timestamp.toLocalDateTime() : LocalDateTime.now());
                return image;
            }
        }
    }

    static String extensionFor(String contentType) {
        if (contentType != null) {
            switch (contentType.toLowerCase()) {
                case "image/png":
                    return ".png";
                case "image/gif":
                    return ".gif";
                case "image/webp":
                    return ".webp";
                default:
                    break;
            }
        }
        return ".jpg";
    }
}
