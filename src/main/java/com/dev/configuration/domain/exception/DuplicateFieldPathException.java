package com.dev.configuration.domain.exception;

public class DuplicateFieldPathException extends RuntimeException {

    public DuplicateFieldPathException(String message) {
        super(message);
    }
}
