package com.dev.configuration.domain.comparison;

import com.dev.configuration.domain.RequestContext;
import lombok.Data;

import java.util.Objects;

@Data
public final class ContextValueComparison implements Comparison {

    public static final String TYPE = "context_value";

    private final String key;
    private final String expected;

    public ContextValueComparison(String key, String expected) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(expected, "expected must not be null");
        this.key = key;
        this.expected = expected;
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
