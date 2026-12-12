package com.dev.configuration.domain;

import java.util.Objects;

public record ContextValueComparison(String key, String expected) implements Comparison {

    public static final String TYPE = "context_value";

    public ContextValueComparison {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(expected, "expected must not be null");
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public boolean test(RequestContext context) {
        if (context == null) {
            return false;
        }
        return context.get(key).map(expected::equals).orElse(false);
    }

    public static ContextValueComparison equalsTo(String key, String expected) {
        return new ContextValueComparison(key, expected);
    }
}
