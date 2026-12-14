package com.dev.configuration.domain.comparison;

import com.dev.configuration.domain.RequestContext;
import lombok.Data;

@Data
public final class DummyComparison implements Comparison {

    public static final String TYPE = "dummy";

    private final boolean result;

    public DummyComparison(boolean result) {
        this.result = result;
    }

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
