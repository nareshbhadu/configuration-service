package com.dev.configuration.application.query;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class ListSpecsQueryHandler {

    private final ConfigurationReadRepository readRepository;

    public ListSpecsQueryHandler(ConfigurationReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    public PagedResult<SpecSummary> handle(ListSpecsQuery query) {
        Objects.requireNonNull(query, "query must not be null");
        return readRepository.listSpecs(query.page(), query.size(), query.sortBy());
    }
}
