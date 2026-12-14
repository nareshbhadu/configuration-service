package com.dev.configuration.application.usecases.query.dto;

import com.dev.configuration.domain.VersionId;

public record GetVersionQuery(
        String name,
        VersionId versionId
) {
}
