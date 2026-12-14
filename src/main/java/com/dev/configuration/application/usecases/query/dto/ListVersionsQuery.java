package com.dev.configuration.application.usecases.query.dto;

public record ListVersionsQuery(
        String name,
        int page,
        int size,
        String sortBy
) {
}
