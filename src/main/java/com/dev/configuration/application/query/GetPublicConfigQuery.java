package com.dev.configuration.application.query;

import com.dev.configuration.domain.RequestContext;

public record GetPublicConfigQuery(
        String name,
        RequestContext context,
        String ifNoneMatch
) {
}
