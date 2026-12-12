package com.dev.configuration.domain;

import java.util.List;
import java.util.Objects;

public record CompositeComparison(List<Comparison> comparisons, boolean and) implements Comparison {

    public static final String TYPE = "composite";

    public CompositeComparison {
        Objects.requireNonNull(comparisons, "comparisons must not be null");
        if (comparisons.isEmpty()) {
            throw new IllegalArgumentException("CompositeComparison must have at least one comparison");
        }
        comparisons = List.copyOf(comparisons);
    }

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public boolean test(RequestContext context) {
        if (and) {
            return comparisons.stream().allMatch(comparison -> comparison.test(context));
        }
        return comparisons.stream().anyMatch(comparison -> comparison.test(context));
    }

    public static CompositeComparison and(List<Comparison> comparisons) {
        return new CompositeComparison(comparisons, true);
    }

    public static CompositeComparison or(List<Comparison> comparisons) {
        return new CompositeComparison(comparisons, false);
    }
}
