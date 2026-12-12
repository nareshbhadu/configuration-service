package com.dev.configuration.application.command;

public record TombstoneConfigurationCommand(
        String name,
        String actor
) {
}
