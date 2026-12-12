package com.dev.configuration.domain;

public sealed interface Comparison
        permits SemVerComparison, ContextValueComparison, CompositeComparison, NotComparison, DummyComparison {

    String type();

    boolean test(RequestContext context);
}
