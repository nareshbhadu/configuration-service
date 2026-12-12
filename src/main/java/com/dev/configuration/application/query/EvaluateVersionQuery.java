package com.dev.configuration.application.query;

import com.dev.configuration.domain.RequestContext;
import com.dev.configuration.domain.VersionId;

public record EvaluateVersionQuery(
        String name,
        VersionId versionId,
        RequestContext context
) {
}
