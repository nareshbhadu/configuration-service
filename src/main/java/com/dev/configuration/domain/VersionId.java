package com.dev.configuration.domain;

import lombok.Data;

import java.util.Objects;

@Data
public class VersionId {

    public static final VersionId TOMBSTONE = new VersionId("NULL");

    private final String value;

    public VersionId(String value) {
        Objects.requireNonNull(value, "versionId value must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("versionId value must not be blank");
        }
        this.value = value;
    }

    public static VersionId of(String value) {
        return new VersionId(value);
    }

    public boolean isTombstone() {
        return TOMBSTONE.value.equalsIgnoreCase(value);
    }
}
