package com.dev.configuration.domain;

import java.util.Objects;

public record NotComparison(Comparison not) implements Comparison {

    public static final String TYPE = "not";

    public NotComparison {
        Objects.requireNonNull(not, "not comparison must not be null");
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public boolean test(RequestContext context) {
        return !not.test(context);
    }

    public static NotComparison of(Comparison not) {
        return new NotComparison(not);
    }
}
