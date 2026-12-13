package com.digicache.storage;

import java.io.IOException;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/**
 * Stores images as objects in an Amazon S3 bucket.
 * Each image's database key becomes its S3 object key (optionally under a prefix).
 */
public class S3ImageStorage implements ImageStorage {

    private final S3Client s3;
    private final String bucket;
    private final String prefix;

    public S3ImageStorage(S3Client s3, String bucket, String prefix) {
        this.s3 = s3;
        this.bucket = bucket;
        this.prefix = (prefix == null || prefix.isBlank()) ? "" : prefix.replaceAll("/+$", "") + "/";
    }

    @Override
    public void put(String key, byte[] data, String contentType) throws IOException {
        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey(key))
                    .contentType(contentType)
                    .build();
            s3.putObject(request, RequestBody.fromBytes(data));
        } catch (SdkException e) {
            throw new IOException("Failed to upload to S3: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] get(String key) throws IOException {
        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey(key))
                    .build();
            ResponseBytes<GetObjectResponse> bytes = s3.getObjectAsBytes(request);
            return bytes.asByteArray();
        } catch (NoSuchKeyException e) {
            return null;
        } catch (SdkException e) {
            throw new IOException("Failed to read from S3: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String key) throws IOException {
        try {
            s3.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey(key))
                    .build());
        } catch (SdkException e) {
            throw new IOException("Failed to delete from S3: " + e.getMessage(), e);
        }
    }

    String objectKey(String key) {
        return prefix + key;
    }
}
