package com.dev.configuration.domain;

import java.util.Objects;

public record VersionId(String value) {

    public static final VersionId TOMBSTONE = new VersionId("NULL");

    public VersionId {
        Objects.requireNonNull(value, "versionId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("versionId value must not be blank");
        }
    }

    public static VersionId of(String value) {
        return new VersionId(value);
    }

    public boolean isTombstone() {
        return TOMBSTONE.value.equalsIgnoreCase(value);
    }
}
