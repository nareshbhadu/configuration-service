package com.dev.configuration.application.query;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.TimelineEntry;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class GetSpecOverviewQueryHandler {

    private static final int RECENT_TIMELINE_PAGE = 0;
    private static final int RECENT_TIMELINE_SIZE = 10;
    private static final String RECENT_TIMELINE_SORT = "-appliedAt";

    private final ConfigurationReadRepository readRepository;

    public GetSpecOverviewQueryHandler(ConfigurationReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    public SpecOverviewResult handle(GetSpecOverviewQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        Configuration configuration = readRepository.findByName(query.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + query.name()));

        PagedResult<TimelineEntry> recentTimeline = readRepository.findTimeline(
                configuration.getId(), RECENT_TIMELINE_PAGE, RECENT_TIMELINE_SIZE, RECENT_TIMELINE_SORT);

        ConfigurationVersion currentVersion = readRepository.findCurrentVersionByName(configuration.getName())
                .filter(v -> !v.versionId().isTombstone())
                .orElse(null);

        return new SpecOverviewResult(configuration.getName(), recentTimeline.content(), currentVersion);
    }
}
