package com.dev.configuration.application.query;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class ListVersionsQueryHandler {

    private final ConfigurationReadRepository readRepository;

    public ListVersionsQueryHandler(ConfigurationReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    public PagedResult<VersionOverview> handle(ListVersionsQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        Configuration configuration = readRepository.findByName(query.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + query.name()));

        return readRepository.findVersions(configuration.getId(), query.page(), query.size(), query.sortBy());
    }
}
