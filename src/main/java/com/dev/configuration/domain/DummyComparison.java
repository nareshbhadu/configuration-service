package com.dev.configuration.domain;

public record DummyComparison(boolean result) implements Comparison {

    public static final String TYPE = "dummy";

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public boolean test(RequestContext context) {
        return result;
    }

    public static DummyComparison alwaysTrue() {
        return new DummyComparison(true);
    }

    public static DummyComparison alwaysFalse() {
        return new DummyComparison(false);
    }
}
