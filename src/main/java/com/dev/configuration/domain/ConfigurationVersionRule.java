package com.dev.configuration.domain;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Objects;
import java.util.Optional;

public record ConfigurationVersionRule(
        Long id,
        int ruleOrder,
        Comparison comparison,
        String rawJsonValue
) {

    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();

    public ConfigurationVersionRule {
        if (ruleOrder < 0) {
            throw new IllegalArgumentException("ruleOrder must be non-negative");
        }
        Objects.requireNonNull(comparison, "comparison must not be null");
        Objects.requireNonNull(rawJsonValue, "rawJsonValue must not be null");
    }

    public static ConfigurationVersionRule create(int ruleOrder, Comparison comparison, String rawJsonValue) {
        return new ConfigurationVersionRule(null, ruleOrder, comparison, rawJsonValue);
    }

    public Optional<JsonNode> evaluate(RequestContext context) {
        if (!comparison.test(context)) {
            return Optional.empty();
        }
        return Optional.ofNullable(JSON_MAPPER.readTree(rawJsonValue));
    }
}
