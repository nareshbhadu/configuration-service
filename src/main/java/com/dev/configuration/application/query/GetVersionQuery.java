package com.dev.configuration.application.query;

import com.dev.configuration.domain.VersionId;

public record GetVersionQuery(
        String name,
        VersionId versionId
) {
}
