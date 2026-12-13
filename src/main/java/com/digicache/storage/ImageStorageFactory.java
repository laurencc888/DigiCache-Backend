package com.digicache.storage;

import java.io.IOException;
import java.nio.file.Paths;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Picks the storage backend from environment variables.
 *
 *   STORAGE_BACKEND   "s3" to use Amazon S3; anything else (or unset) uses local disk
 *   S3_BUCKET         bucket name (required for s3)
 *   AWS_REGION        bucket region, e.g. us-east-2 (required for s3)
 *   S3_PREFIX         optional folder inside the bucket, e.g. "digicache"
 *   IMAGE_STORAGE_DIR local directory for the disk backend (default: data/images)
 *
 * AWS credentials are read by the SDK's default provider chain
 * (AWS_ACCESS_KEY_ID / AWS_SECRET_ACCESS_KEY, or an IAM role), never from code.
 */
public final class ImageStorageFactory {

    private static ImageStorage instance;

    private ImageStorageFactory() { }

    public static synchronized ImageStorage get() {
        if (instance == null) {
            try {
                instance = create();
            } catch (IOException e) {
                throw new IllegalStateException("Could not set up image storage: " + e.getMessage(), e);
            }
        }
        return instance;
    }

    private static ImageStorage create() throws IOException {
        String backend = env("STORAGE_BACKEND", "local");

        if ("s3".equalsIgnoreCase(backend)) {
            String bucket = require("S3_BUCKET");
            String region = require("AWS_REGION");
            S3Client client = S3Client.builder()
                    .region(Region.of(region))
                    .build();
            System.out.println("Image storage: Amazon S3 bucket " + bucket + " (" + region + ")");
            return new S3ImageStorage(client, bucket, env("S3_PREFIX", ""));
        }

        String dir = env("IMAGE_STORAGE_DIR", "data/images");
        System.out.println("Image storage: local directory " + dir);
        return new LocalImageStorage(Paths.get(dir));
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? fallback : value;
    }

    private static String require(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(name + " must be set when STORAGE_BACKEND=s3");
        }
        return value;
    }
}
