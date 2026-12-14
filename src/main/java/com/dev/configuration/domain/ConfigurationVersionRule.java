package com.dev.configuration.domain;

import com.dev.configuration.domain.comparison.Comparison;
import lombok.Data;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Objects;
import java.util.Optional;

@Data
public class ConfigurationVersionRule {

    private static final JsonMapper JSON_MAPPER = JsonMapper.shared();

    private final Long id;
    private final int ruleOrder;
    private final Comparison comparison;
    private final String rawJsonValue;

    public ConfigurationVersionRule(
            Long id,
            int ruleOrder,
            Comparison comparison,
            String rawJsonValue
    ) {
        if (ruleOrder < 0) {
            throw new IllegalArgumentException("ruleOrder must be non-negative");
        }
        Objects.requireNonNull(comparison, "comparison must not be null");
        Objects.requireNonNull(rawJsonValue, "rawJsonValue must not be null");
        this.id = id;
        this.ruleOrder = ruleOrder;
        this.comparison = comparison;
        this.rawJsonValue = rawJsonValue;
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
