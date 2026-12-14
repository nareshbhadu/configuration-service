package com.dev.configuration.application.usecases.query;

import com.dev.configuration.application.model.PagedResult;
import com.dev.configuration.application.model.VersionOverview;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.application.usecases.query.dto.ListVersionsQuery;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.exception.ConfigurationNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class ListVersionsUseCase {

    private final ConfigurationReadRepository readRepository;

    public ListVersionsUseCase(ConfigurationReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    public PagedResult<VersionOverview> execute(ListVersionsQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        Configuration configuration = readRepository.findByName(query.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + query.name()));

        return readRepository.findVersions(configuration.getId(), query.page(), query.size(), query.sortBy());
    }
}
