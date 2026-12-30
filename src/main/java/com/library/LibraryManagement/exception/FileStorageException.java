package com.library.LibraryManagement.exception;

/** The server could not store an otherwise valid file. */
public class FileStorageException extends RuntimeException {
    public FileStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
