package com.dev.configuration.application.query;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.InvalidVersionException;
import com.dev.configuration.domain.RequestContext;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.Objects;

@Service
public class EvaluateVersionQueryHandler {

    private final ConfigurationReadRepository readRepository;

    public EvaluateVersionQueryHandler(ConfigurationReadRepository readRepository) {
        this.readRepository = readRepository;
    }

    public JsonNode handle(EvaluateVersionQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        Configuration configuration = readRepository.findByName(query.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + query.name()));

        ConfigurationVersion version = readRepository.findVersionById(configuration.getId(), query.versionId())
                .orElseThrow(() -> new InvalidVersionException(
                        "Version not found for configuration " + query.name() + ": " + query.versionId().value()));

        RequestContext context = query.context() == null ? RequestContext.empty() : query.context();
        return version.evaluate(context);
    }
}
