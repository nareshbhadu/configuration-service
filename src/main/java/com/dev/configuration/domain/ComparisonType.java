package com.dev.configuration.domain;

import java.util.List;
import java.util.Objects;

public enum ComparisonType {
    Equals,
    GreaterThan,
    LessThan;

    public boolean test(List<Integer> actual, List<Integer> expected) {
        int comparison = compare(actual, expected);
        return switch (this) {
            case Equals -> comparison == 0;
            case GreaterThan -> comparison > 0;
            case LessThan -> comparison < 0;
        };
    }

    private static int compare(List<Integer> actual, List<Integer> expected) {
        Objects.requireNonNull(actual, "actual must not be null");
        Objects.requireNonNull(expected, "expected must not be null");
        int size = Math.max(actual.size(), expected.size());
        for (int i = 0; i < size; i++) {
            int actualPart = i < actual.size() ? actual.get(i) : 0;
            int expectedPart = i < expected.size() ? expected.get(i) : 0;
            if (actualPart != expectedPart) {
                return Integer.compare(actualPart, expectedPart);
            }
        }
        return 0;
    }
}
