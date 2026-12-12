package com.dev.configuration.domain;

public class InvalidVersionException extends RuntimeException {

    public InvalidVersionException(String message) {
        super(message);
    }
}
