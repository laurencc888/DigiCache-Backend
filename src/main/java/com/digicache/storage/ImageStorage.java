package com.digicache.storage;

import java.io.IOException;

/**
 * Where image bytes live. The database only stores each image's key;
 * the bytes themselves go to local disk or to Amazon S3, depending on
 * which implementation is configured (see ImageStorageFactory).
 */
public interface ImageStorage {

    /** Save the bytes under the given key, replacing anything already there. */
    void put(String key, byte[] data, String contentType) throws IOException;

    /** Return the bytes stored under the key, or null if nothing is there. */
    byte[] get(String key) throws IOException;

    /** Remove the object stored under the key. Does nothing if it is missing. */
    void delete(String key) throws IOException;
}
