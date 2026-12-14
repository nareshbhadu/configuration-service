package com.dev.configuration.application.model;

import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.TimelineEntry;

import java.util.List;

public record SpecOverviewResult(
        String name,
        List<TimelineEntry> recentTimeline,
        ConfigurationVersion currentVersion
) {

    public SpecOverviewResult {
        recentTimeline = recentTimeline == null ? List.of() : List.copyOf(recentTimeline);
    }
}
