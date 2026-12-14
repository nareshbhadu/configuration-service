package com.dev.configuration.domain.exception;

public class InvalidVersionException extends RuntimeException {

    public InvalidVersionException(String message) {
        super(message);
    }
}
