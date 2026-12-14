package com.dev.configuration.adapter.in.web.dto.response;

import com.dev.configuration.domain.TimelineEntry;

import java.time.Instant;

public record TimelineEntryResponse(
        String versionId,
        String promoter,
        Instant appliedAt
) {

    public static TimelineEntryResponse from(TimelineEntry entry) {
        return new TimelineEntryResponse(
                entry.getVersionId().getValue(),
                entry.getPromoter(),
                entry.getAppliedAt()
        );
    }
}
