package com.dev.configuration.domain;

import lombok.Data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Data
public class FieldPath {

    private final List<FieldPathSegment> segments;

    public FieldPath(List<FieldPathSegment> segments) {
        Objects.requireNonNull(segments, "FieldPath segments must not be null");
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("FieldPath must contain at least one segment");
        }
        this.segments = segments.stream()
                .map(segment -> Objects.requireNonNull(segment, "FieldPath segment must not be null"))
                .sorted(Comparator.comparingInt(FieldPathSegment::getOrder))
                .toList();
    }

    public static FieldPath of(List<String> rawSegments) {
        Objects.requireNonNull(rawSegments, "rawSegments must not be null");
        List<FieldPathSegment> list = new ArrayList<>(rawSegments.size());
        for (int i = 0; i < rawSegments.size(); i++) {
            list.add(new FieldPathSegment(i, rawSegments.get(i)));
        }
        return new FieldPath(list);
    }

    public List<String> rawValues() {
        return segments.stream().map(FieldPathSegment::getValue).toList();
    }

    public String dottedKey() {
        return String.join(".", rawValues());
    }
}
