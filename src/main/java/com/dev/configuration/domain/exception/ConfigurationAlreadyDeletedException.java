package com.dev.configuration.domain.exception;

public class ConfigurationAlreadyDeletedException extends RuntimeException {

    public ConfigurationAlreadyDeletedException(String message) {
        super(message);
    }
}
