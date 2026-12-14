package com.dev.configuration.domain.comparison;

import com.dev.configuration.domain.RequestContext;
import lombok.Data;

import java.util.List;
import java.util.Objects;

@Data
public final class CompositeComparison implements Comparison {

    public static final String TYPE = "composite";

    private final List<Comparison> comparisons;
    private final boolean and;

    public CompositeComparison(List<Comparison> comparisons, boolean and) {
        Objects.requireNonNull(comparisons, "comparisons must not be null");
        if (comparisons.isEmpty()) {
            throw new IllegalArgumentException("CompositeComparison must have at least one comparison");
        }
        this.comparisons = List.copyOf(comparisons);
        this.and = and;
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
