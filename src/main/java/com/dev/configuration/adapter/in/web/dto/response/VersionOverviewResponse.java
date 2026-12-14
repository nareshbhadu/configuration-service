package com.dev.configuration.adapter.in.web.dto.response;

import com.dev.configuration.application.model.VersionOverview;

import java.time.Instant;

public record VersionOverviewResponse(
        String versionId,
        String description,
        String creator,
        Instant createdAt
) {

    public static VersionOverviewResponse from(VersionOverview overview) {
        if (overview == null) {
            return null;
        }
        return new VersionOverviewResponse(
                overview.versionId().getValue(),
                overview.description(),
                overview.creator(),
                overview.createdAt()
        );
    }
}
