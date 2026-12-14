package com.dev.configuration.application.usecases.command.dto;

import com.dev.configuration.domain.VersionId;

public record PromoteVersionCommand(
        String name,
        VersionId versionId,
        String promoter
) {
}
