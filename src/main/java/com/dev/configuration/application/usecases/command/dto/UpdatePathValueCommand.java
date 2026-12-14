package com.dev.configuration.application.usecases.command.dto;

import tools.jackson.databind.JsonNode;

import java.util.List;

public record UpdatePathValueCommand(
        String name,
        List<String> path,
        JsonNode value,
        String siteCode,
        String actor,
        String description
) {

    public UpdatePathValueCommand {
        path = path == null ? List.of() : List.copyOf(path);
    }
}
