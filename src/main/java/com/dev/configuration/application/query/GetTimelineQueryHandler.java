package com.dev.configuration.application.query;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationNotFoundException;
import com.dev.configuration.domain.TimelineEntry;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class GetTimelineQueryHandler {

    private final ConfigurationReadRepository readRepository;

    public GetTimelineQueryHandler(ConfigurationReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    public PagedResult<TimelineEntry> handle(GetTimelineQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        Configuration configuration = readRepository.findByName(query.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + query.name()));

        return readRepository.findTimeline(configuration.getId(), query.page(), query.size(), query.sortBy());
    }
}
