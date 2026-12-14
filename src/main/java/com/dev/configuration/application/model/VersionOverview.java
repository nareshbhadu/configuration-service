package com.dev.configuration.application.model;

import com.dev.configuration.domain.VersionId;

import java.time.Instant;

public record VersionOverview(
        VersionId versionId,
        String description,
        String creator,
        Instant createdAt
) {
}
