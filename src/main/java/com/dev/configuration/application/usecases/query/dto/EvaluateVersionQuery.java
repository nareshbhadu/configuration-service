package com.dev.configuration.application.usecases.query.dto;

import com.dev.configuration.domain.RequestContext;
import com.dev.configuration.domain.VersionId;

public record EvaluateVersionQuery(
        String name,
        VersionId versionId,
        RequestContext context
) {
}
