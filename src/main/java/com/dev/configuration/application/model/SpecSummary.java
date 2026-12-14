package com.dev.configuration.application.model;

public record SpecSummary(
        String name,
        VersionOverview currentVersion
) {
}
