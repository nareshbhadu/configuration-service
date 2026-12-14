package com.dev.configuration.domain.comparison;

import com.dev.configuration.domain.RequestContext;
import lombok.Data;

import java.util.Objects;

@Data
public final class NotComparison implements Comparison {

    public static final String TYPE = "not";

    private final Comparison not;

    public NotComparison(Comparison not) {
        Objects.requireNonNull(not, "not comparison must not be null");
        this.not = not;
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
