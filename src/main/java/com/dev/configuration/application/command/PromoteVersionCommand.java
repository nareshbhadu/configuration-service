package com.dev.configuration.application.command;

import com.dev.configuration.domain.VersionId;

public record PromoteVersionCommand(
        String name,
        VersionId versionId,
        String promoter
) {
}
