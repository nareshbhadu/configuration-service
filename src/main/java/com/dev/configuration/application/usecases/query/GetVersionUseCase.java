package com.dev.configuration.application.usecases.query;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.application.usecases.query.dto.GetVersionQuery;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.exception.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.exception.InvalidVersionException;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class GetVersionUseCase {

    private final ConfigurationReadRepository readRepository;

    public GetVersionUseCase(ConfigurationReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    public ConfigurationVersion execute(GetVersionQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        Configuration configuration = readRepository.findByName(query.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + query.name()));

        return readRepository.findVersionById(configuration.getId(), query.versionId())
                .orElseThrow(() -> new InvalidVersionException(
                        "Version not found for configuration " + query.name() + ": " + query.versionId().getValue()));
    }
}
