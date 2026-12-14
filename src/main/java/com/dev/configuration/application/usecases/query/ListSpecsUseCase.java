package com.dev.configuration.application.usecases.query;

import com.dev.configuration.application.model.PagedResult;
import com.dev.configuration.application.model.SpecSummary;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.application.usecases.query.dto.ListSpecsQuery;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class ListSpecsUseCase {

    private final ConfigurationReadRepository readRepository;

    public ListSpecsUseCase(ConfigurationReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    public PagedResult<SpecSummary> execute(ListSpecsQuery query) {
        Objects.requireNonNull(query, "query must not be null");
        return readRepository.listSpecs(query.page(), query.size(), query.sortBy());
    }
}
