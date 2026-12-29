package com.library.LibraryManagement.exception;

/** The uploaded file is empty or its type is not allowed. */
public class InvalidFileException extends RuntimeException {
    public InvalidFileException(String message) {
        super(message);
    }
}
