package com.dev.configuration.domain;

import lombok.Data;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Data
public class FieldPathSegment {

    private static final Pattern ARRAY_KEY_PATTERN = Pattern.compile("^(.+)\\[(\\d+)\\]$");

    private final int order;
    private final String value;

    public FieldPathSegment(int order, String value) {
        if (order < 0) {
            throw new IllegalArgumentException("Segment order must be non-negative");
        }
        Objects.requireNonNull(value, "Segment value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Segment value must not be blank");
        }
        this.order = order;
        this.value = value;
    }

    public boolean isArrayExpression() {
        return ARRAY_KEY_PATTERN.matcher(value).matches();
    }

    public String arrayKey() {
        Matcher matcher = matchArrayExpression();
        return matcher.group(1);
    }

    public int arrayIndex() {
        Matcher matcher = matchArrayExpression();
        return Integer.parseInt(matcher.group(2));
    }

    private Matcher matchArrayExpression() {
        Matcher matcher = ARRAY_KEY_PATTERN.matcher(value);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Segment is not an array expression: " + value);
        }
        return matcher;
    }
}
