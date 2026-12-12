package com.dev.configuration.domain;

public class DuplicateFieldPathException extends RuntimeException {

    public DuplicateFieldPathException(String message) {
        super(message);
    }
}
