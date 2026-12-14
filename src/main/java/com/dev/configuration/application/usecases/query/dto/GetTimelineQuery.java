package com.dev.configuration.application.usecases.query.dto;

public record GetTimelineQuery(
        String name,
        int page,
        int size,
        String sortBy
) {
}
