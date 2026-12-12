package com.dev.configuration.application.query;

import com.dev.configuration.domain.VersionId;
import tools.jackson.databind.JsonNode;

public record PublicConfigResult(
        boolean modified,
        String etag,
        VersionId versionId,
        JsonNode body
) {
}
