package com.dev.configuration.domain;

import lombok.Data;

import java.time.Instant;
import java.util.Objects;

@Data
public class TimelineEntry {

    private final Long id;
    private final Long configurationId;
    private final Instant appliedAt;
    private final String promoter;
    private final VersionId versionId;

    public TimelineEntry(
            Long id,
            Long configurationId,
            Instant appliedAt,
            String promoter,
            VersionId versionId
    ) {
        Objects.requireNonNull(appliedAt, "appliedAt must not be null");
        Objects.requireNonNull(promoter, "promoter must not be null");
        Objects.requireNonNull(versionId, "versionId must not be null");
        this.id = id;
        this.configurationId = configurationId;
        this.appliedAt = appliedAt;
        this.promoter = promoter;
        this.versionId = versionId;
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
