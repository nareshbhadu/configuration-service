package com.dev.configuration.domain;

import com.dev.configuration.domain.comparison.DummyComparison;
import lombok.Data;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.NullNode;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Data
public class ConfigurationVersionField {

    private final Long id;
    private final FieldPath path;
    private final List<ConfigurationVersionRule> rules;

    public ConfigurationVersionField(
            Long id,
            FieldPath path,
            List<ConfigurationVersionRule> rules
    ) {
        Objects.requireNonNull(path, "path must not be null");
        Objects.requireNonNull(rules, "rules must not be null");
        Set<Integer> seenOrders = new HashSet<>();
        for (ConfigurationVersionRule rule : rules) {
            Objects.requireNonNull(rule, "rule must not be null");
            if (!seenOrders.add(rule.getRuleOrder())) {
                throw new IllegalArgumentException(
                        "Duplicate ruleOrder %d for field path: %s".formatted(rule.getRuleOrder(), path.dottedKey())
                );
            }
        }
        this.id = id;
        this.path = path;
        this.rules = rules.stream()
                .sorted(Comparator.comparingInt(ConfigurationVersionRule::getRuleOrder))
                .toList();
    }

    public static ConfigurationVersionField create(FieldPath path, List<ConfigurationVersionRule> rules) {
        return new ConfigurationVersionField(null, path, rules);
    }

    public static ConfigurationVersionField createWithDummyValue(FieldPath path, String rawJsonValue) {
        return create(path, List.of(ConfigurationVersionRule.create(0, DummyComparison.alwaysTrue(), rawJsonValue)));
    }

    public JsonNode evaluate(RequestContext context) {
        for (ConfigurationVersionRule rule : rules) {
            Optional<JsonNode> evaluated = rule.evaluate(context);
            if (evaluated.isPresent()) {
                return evaluated.get();
            }
        }
        return NullNode.getInstance();
    }
}
