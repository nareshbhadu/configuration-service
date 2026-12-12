package com.dev.configuration.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

import java.util.List;

public record UpdatePathValueRequest(
        @NotEmpty List<@NotBlank String> path,
        @NotNull JsonNode value,
        String siteCode,
        @NotBlank String actor,
        String description
) {
}
