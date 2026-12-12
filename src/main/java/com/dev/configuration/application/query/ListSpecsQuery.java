package com.dev.configuration.application.query;

public record ListSpecsQuery(
        int page,
        int size,
        String sortBy
) {
}
