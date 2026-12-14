package com.dev.configuration.domain.comparison;

import com.dev.configuration.domain.ComparisonType;
import com.dev.configuration.domain.RequestContext;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Data
public final class SemVerComparison implements Comparison {

    public static final String TYPE = "semver";

    private final String field;
    private final String expected;
    private final ComparisonType comparator;

    public SemVerComparison(String field, String expected, ComparisonType comparator) {
        Objects.requireNonNull(field, "field must not be null");
        Objects.requireNonNull(expected, "expected must not be null");
        Objects.requireNonNull(comparator, "comparator must not be null");
        this.field = field;
        this.expected = expected;
        this.comparator = comparator;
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
        Optional<String> rawActual = context.get(field);
        if (rawActual.isEmpty()) {
            return false;
        }
        Optional<List<Integer>> actualParts = parseVersion(rawActual.get());
        Optional<List<Integer>> expectedParts = parseVersion(expected);
        if (actualParts.isEmpty() || expectedParts.isEmpty()) {
            return false;
        }
        return comparator.test(actualParts.get(), expectedParts.get());
    }

    private static Optional<List<Integer>> parseVersion(String rawVersion) {
        if (rawVersion == null || rawVersion.isBlank()) {
            return Optional.empty();
        }
        String[] tokens = rawVersion.split("\\.", -1);
        List<Integer> parts = new ArrayList<>(tokens.length);
        for (String token : tokens) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                return Optional.empty();
            }
            try {
                int part = Integer.parseInt(trimmed);
                if (part < 0) {
                    return Optional.empty();
                }
                parts.add(part);
            } catch (NumberFormatException ex) {
                return Optional.empty();
            }
        }
        return Optional.of(parts);
    }

    public static SemVerComparison equalTo(String field, String expected) {
        return new SemVerComparison(field, expected, ComparisonType.Equals);
    }

    public static SemVerComparison greaterThan(String field, String expected) {
        return new SemVerComparison(field, expected, ComparisonType.GreaterThan);
    }

    public static SemVerComparison lowerThan(String field, String expected) {
        return new SemVerComparison(field, expected, ComparisonType.LessThan);
    }
}
