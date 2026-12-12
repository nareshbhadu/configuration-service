package com.dev.configuration.adapter.in.web.dto;

import com.dev.configuration.domain.VersionId;

public record VersionIdResponse(String versionId) {

    public static VersionIdResponse from(VersionId versionId) {
        return new VersionIdResponse(versionId.value());
    }
}
