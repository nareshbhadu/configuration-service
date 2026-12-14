package com.dev.configuration.application.usecases.query;

import com.dev.configuration.application.model.PublicConfigResult;
import com.dev.configuration.application.usecases.query.dto.GetPublicConfigQuery;

import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.service.EtagCalculator;
import com.dev.configuration.domain.exception.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.RequestContext;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.Objects;

@Service
public class GetPublicConfigUseCase {

    private final ConfigurationCachePort cachePort;
    private final EtagCalculator etagCalculator;

    public GetPublicConfigUseCase(
            ConfigurationCachePort cachePort,
            EtagCalculator etagCalculator
    ) {
        this.cachePort = cachePort;
        this.etagCalculator = etagCalculator;
    }

    public PublicConfigResult execute(GetPublicConfigQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        ConfigurationVersion version = cachePort.getCurrentVersion(query.name())
                .filter(v -> !v.getVersionId().isTombstone())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + query.name()));

        RequestContext context = query.context() == null ? RequestContext.empty() : query.context();
        String etag = etagCalculator.calculate(version.getVersionId(), context);

        if (etagCalculator.matches(etag, query.ifNoneMatch())) {
            return new PublicConfigResult(false, etag, version.getVersionId(), null);
        }

        JsonNode body = version.evaluate(context);
        return new PublicConfigResult(true, etag, version.getVersionId(), body);
    }
}
