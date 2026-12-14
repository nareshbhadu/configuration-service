package com.dev.configuration.application.usecases.command.dto;

public record TombstoneConfigurationCommand(
        String name,
        String actor
) {
}
