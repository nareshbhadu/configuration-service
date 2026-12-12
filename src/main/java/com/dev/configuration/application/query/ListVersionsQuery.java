package com.dev.configuration.application.query;

public record ListVersionsQuery(
        String name,
        int page,
        int size,
        String sortBy
) {
}
