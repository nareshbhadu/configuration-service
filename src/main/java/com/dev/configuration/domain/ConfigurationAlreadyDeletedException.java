package com.dev.configuration.domain;

public class ConfigurationAlreadyDeletedException extends RuntimeException {

    public ConfigurationAlreadyDeletedException(String message) {
        super(message);
    }
}
