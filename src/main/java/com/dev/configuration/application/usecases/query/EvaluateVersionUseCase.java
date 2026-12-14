package com.dev.configuration.application.usecases.query;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.application.usecases.query.dto.EvaluateVersionQuery;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.exception.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.exception.InvalidVersionException;
import com.dev.configuration.domain.RequestContext;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.Objects;

@Service
public class EvaluateVersionUseCase {

    private final ConfigurationReadRepository readRepository;

    public EvaluateVersionUseCase(ConfigurationReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    public JsonNode execute(EvaluateVersionQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        Configuration configuration = readRepository.findByName(query.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + query.name()));

        ConfigurationVersion version = readRepository.findVersionById(configuration.getId(), query.versionId())
                .orElseThrow(() -> new InvalidVersionException(
                        "Version not found for configuration " + query.name() + ": " + query.versionId().getValue()));

        RequestContext context = query.context() == null ? RequestContext.empty() : query.context();
        return version.evaluate(context);
    }
}
