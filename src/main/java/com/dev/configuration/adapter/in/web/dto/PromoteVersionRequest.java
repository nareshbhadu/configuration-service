package com.dev.configuration.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

public record PromoteVersionRequest(
        @NotBlank String versionId,
        @NotBlank String promoter
) {
}
