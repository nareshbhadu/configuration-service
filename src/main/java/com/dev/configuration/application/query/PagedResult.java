package com.dev.configuration.application.query;

import java.util.List;

public record PagedResult<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public PagedResult {
        content = content == null ? List.of() : List.copyOf(content);
    }
}
