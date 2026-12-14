package com.dev.configuration.domain.comparison;

import com.dev.configuration.domain.RequestContext;

public sealed interface Comparison
        permits SemVerComparison, ContextValueComparison, CompositeComparison, NotComparison, DummyComparison {

    String type();

    boolean test(RequestContext context);
}
