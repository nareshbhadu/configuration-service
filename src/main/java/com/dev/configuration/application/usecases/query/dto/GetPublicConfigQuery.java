package com.dev.configuration.application.usecases.query.dto;

import com.dev.configuration.domain.RequestContext;

public record GetPublicConfigQuery(
        String name,
        RequestContext context,
        String ifNoneMatch
) {
}
