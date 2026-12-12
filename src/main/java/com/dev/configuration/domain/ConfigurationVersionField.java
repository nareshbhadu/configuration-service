package com.dev.configuration.domain;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.NullNode;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record ConfigurationVersionField(
        Long id,
        FieldPath path,
        List<ConfigurationVersionRule> rules
) {

    public ConfigurationVersionField {
        Objects.requireNonNull(path, "path must not be null");
        Objects.requireNonNull(rules, "rules must not be null");
        Set<Integer> seenOrders = new HashSet<>();
        for (ConfigurationVersionRule rule : rules) {
            Objects.requireNonNull(rule, "rule must not be null");
            if (!seenOrders.add(rule.ruleOrder())) {
                throw new IllegalArgumentException(
                        "Duplicate ruleOrder " + rule.ruleOrder() + " for field path: " + path.dottedKey()
                );
            }
        }
        rules = rules.stream()
                .sorted(Comparator.comparingInt(ConfigurationVersionRule::ruleOrder))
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
