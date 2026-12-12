package com.dev.configuration.adapter.in.web.dto;

import com.dev.configuration.application.query.SpecSummary;

public record SpecSummaryResponse(
        String name,
        VersionOverviewResponse currentVersion
) {

    public static SpecSummaryResponse from(SpecSummary summary) {
        return new SpecSummaryResponse(
                summary.name(),
                VersionOverviewResponse.from(summary.currentVersion())
        );
    }
}
