package com.dev.configuration.adapter.in.web.dto.response;

import com.dev.configuration.application.model.SpecOverviewResult;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

public record SpecOverviewResponse(
        String name,
        List<TimelineEntryResponse> recentTimeline,
        ConfigurationVersionResponse currentVersion
) {

    public static SpecOverviewResponse from(SpecOverviewResult result, ObjectMapper objectMapper) {
        List<TimelineEntryResponse> timeline = result.recentTimeline().stream()
                .map(TimelineEntryResponse::from)
                .toList();
        return new SpecOverviewResponse(
                result.name(),
                timeline,
                ConfigurationVersionResponse.from(result.currentVersion(), objectMapper)
        );
    }
}
