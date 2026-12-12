package com.dev.configuration.domain;

import java.time.Instant;
import java.util.Objects;

public record TimelineEntry(
        Long id,
        Long configurationId,
        Instant appliedAt,
        String promoter,
        VersionId versionId
) {

    public TimelineEntry {
        Objects.requireNonNull(appliedAt, "appliedAt must not be null");
        Objects.requireNonNull(promoter, "promoter must not be null");
        Objects.requireNonNull(versionId, "versionId must not be null");
    }

    public static TimelineEntry create(
            Long configurationId,
            Instant appliedAt,
            String promoter,
            VersionId versionId
    ) {
        return new TimelineEntry(null, configurationId, appliedAt, promoter, versionId);
    }
}
