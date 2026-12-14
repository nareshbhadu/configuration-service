package com.dev.configuration.adapter.in.web.dto.response;

import com.dev.configuration.domain.VersionId;

public record VersionIdResponse(String versionId) {

    public static VersionIdResponse from(VersionId versionId) {
        return new VersionIdResponse(versionId.getValue());
    }
}
