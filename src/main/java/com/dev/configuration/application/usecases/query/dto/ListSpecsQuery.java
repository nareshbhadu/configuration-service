package com.dev.configuration.application.usecases.query.dto;

public record ListSpecsQuery(
        int page,
        int size,
        String sortBy
) {
}
