package com.digicache.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/** Checks the S3 requests we send, using a mocked client (no AWS account needed). */
class S3ImageStorageTest {

    private final S3Client s3 = mock(S3Client.class);
    private final S3ImageStorage storage = new S3ImageStorage(s3, "digicache-images", "digicache/");

    @Test
    void putSendsBucketKeyAndContentType() throws Exception {
        storage.put("images/abc.png", new byte[] {1, 2, 3}, "image/png");

        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(captor.capture(), any(RequestBody.class));
        PutObjectRequest request = captor.getValue();
        assertEquals("digicache-images", request.bucket());
        assertEquals("digicache/images/abc.png", request.key());
        assertEquals("image/png", request.contentType());
    }

    @Test
    void getReturnsObjectBytes() throws Exception {
        byte[] data = {9, 8, 7};
        when(s3.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), data));

        assertArrayEquals(data, storage.get("images/abc.png"));
    }

    @Test
    void getReturnsNullWhenObjectIsMissing() throws Exception {
        when(s3.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("missing").build());

        assertNull(storage.get("images/nope.png"));
    }

    @Test
    void emptyPrefixUsesKeyAsIs() {
        S3ImageStorage noPrefix = new S3ImageStorage(s3, "b", "");
        assertEquals("images/x.jpg", noPrefix.objectKey("images/x.jpg"));
    }
}
