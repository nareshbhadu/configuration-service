package com.dev.configuration.application.query;

import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.service.EtagCalculator;
import com.dev.configuration.domain.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.RequestContext;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.Objects;

@Service
public class GetPublicConfigQueryHandler {

    private final ConfigurationCachePort cachePort;
    private final EtagCalculator etagCalculator;

    public GetPublicConfigQueryHandler(
            ConfigurationCachePort cachePort,
            EtagCalculator etagCalculator
    ) {
        this.cachePort = cachePort;
        this.etagCalculator = etagCalculator;
    }

    public PublicConfigResult handle(GetPublicConfigQuery query) {
        Objects.requireNonNull(query, "query must not be null");

        ConfigurationVersion version = cachePort.getCurrentVersion(query.name())
                .filter(v -> !v.versionId().isTombstone())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + query.name()));

        RequestContext context = query.context() == null ? RequestContext.empty() : query.context();
        String etag = etagCalculator.calculate(version.versionId(), context);

        if (etagCalculator.matches(etag, query.ifNoneMatch())) {
            return new PublicConfigResult(false, etag, version.versionId(), null);
        }

        JsonNode body = version.evaluate(context);
        return new PublicConfigResult(true, etag, version.versionId(), body);
    }
}
