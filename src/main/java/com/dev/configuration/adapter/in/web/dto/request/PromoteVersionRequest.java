package com.dev.configuration.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;

public record PromoteVersionRequest(
        @NotBlank String versionId
) {
}
