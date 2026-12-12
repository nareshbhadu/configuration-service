package com.dev.configuration.adapter.in.web.dto;

import com.dev.configuration.domain.TimelineEntry;

import java.time.Instant;

public record TimelineEntryResponse(
        String versionId,
        String promoter,
        Instant appliedAt
) {

    public static TimelineEntryResponse from(TimelineEntry entry) {
        return new TimelineEntryResponse(
                entry.versionId().value(),
                entry.promoter(),
                entry.appliedAt()
        );
    }
}
