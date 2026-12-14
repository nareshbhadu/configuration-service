package com.dev.configuration.adapter.in.web.dto.response;

import com.dev.configuration.application.model.PagedResult;

import java.util.List;
import java.util.function.Function;

public record PagedResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public static <S, T> PagedResponse<T> from(PagedResult<S> result, Function<S, T> mapper) {
        List<T> mapped = result.content().stream().map(mapper).toList();
        return new PagedResponse<>(
                mapped,
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages()
        );
    }
}
