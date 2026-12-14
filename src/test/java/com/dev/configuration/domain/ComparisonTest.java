package com.dev.configuration.domain;

import com.dev.configuration.domain.comparison.Comparison;
import com.dev.configuration.domain.comparison.CompositeComparison;
import com.dev.configuration.domain.comparison.ContextValueComparison;
import com.dev.configuration.domain.comparison.DummyComparison;
import com.dev.configuration.domain.comparison.NotComparison;
import com.dev.configuration.domain.comparison.SemVerComparison;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComparisonTest {

    @Test
    void dummyComparisonReturnsConstantResult() {
        RequestContext ctx = RequestContext.of(Map.of("env", "prod"));
        assertTrue(DummyComparison.alwaysTrue().test(ctx));
        assertFalse(DummyComparison.alwaysFalse().test(ctx));
        assertTrue(DummyComparison.alwaysTrue().test(RequestContext.empty()));
    }

    @Test
    void contextValueComparisonMatchesExactKeyAndValue() {
        Comparison cmp = ContextValueComparison.equalsTo("country", "US");

        assertTrue(cmp.test(RequestContext.of(Map.of("country", "US"))));
        assertFalse(cmp.test(RequestContext.of(Map.of("country", "us"))));
        assertFalse(cmp.test(RequestContext.of(Map.of("country", "CA"))));
        assertFalse(cmp.test(RequestContext.empty()));
        assertFalse(cmp.test(null));
    }

    @Test
    void semVerComparisonSupportsEqGtLtAndZeroPadding() {
        RequestContext ctx123 = RequestContext.of(Map.of("appVersion", "1.2.3"));
        RequestContext ctx12 = RequestContext.of(Map.of("appVersion", "1.2"));
        RequestContext ctx120 = RequestContext.of(Map.of("appVersion", "1.2.0"));

        assertTrue(SemVerComparison.equalTo("appVersion", "1.2.3").test(ctx123));
        assertTrue(SemVerComparison.equalTo("appVersion", "1.2").test(ctx120));
        assertTrue(SemVerComparison.equalTo("appVersion", "1.2.0").test(ctx12));
        assertFalse(SemVerComparison.equalTo("appVersion", "1.2").test(ctx123));

        assertTrue(SemVerComparison.greaterThan("appVersion", "1.2").test(ctx123));
        assertTrue(SemVerComparison.greaterThan("appVersion", "1.2.2").test(ctx123));
        assertFalse(SemVerComparison.greaterThan("appVersion", "1.2.3").test(ctx123));
        assertFalse(SemVerComparison.greaterThan("appVersion", "1.2.0").test(ctx12));

        assertTrue(SemVerComparison.lowerThan("appVersion", "1.2.3").test(ctx12));
        assertTrue(SemVerComparison.lowerThan("appVersion", "2.0").test(ctx123));
        assertFalse(SemVerComparison.lowerThan("appVersion", "1.2.3").test(ctx123));
        assertFalse(SemVerComparison.lowerThan("appVersion", "1.2").test(ctx120));
    }

    @Test
    void semVerComparisonHandlesMissingKeyAndInvalidVersionsSafely() {
        Comparison cmp = SemVerComparison.greaterThan("appVersion", "1.0.0");

        assertFalse(cmp.test(RequestContext.empty()));
        assertFalse(cmp.test(null));
        assertFalse(cmp.test(RequestContext.of(Map.of("appVersion", ""))));
        assertFalse(cmp.test(RequestContext.of(Map.of("appVersion", "   "))));
        assertFalse(cmp.test(RequestContext.of(Map.of("appVersion", "1.2.x"))));
        assertFalse(cmp.test(RequestContext.of(Map.of("appVersion", "1.2."))));
        assertFalse(cmp.test(RequestContext.of(Map.of("appVersion", "-1.2.0"))));

        Comparison invalidExpected = SemVerComparison.equalTo("appVersion", "not-a-version");
        assertFalse(invalidExpected.test(RequestContext.of(Map.of("appVersion", "1.0.0"))));
    }

    @Test
    void compositeComparisonSupportsAndOrAndRejectsEmpty() {
        RequestContext ctx = RequestContext.of(Map.of("country", "US", "appVersion", "2.1.0"));

        Comparison andMatch = CompositeComparison.and(List.of(
                ContextValueComparison.equalsTo("country", "US"),
                SemVerComparison.greaterThan("appVersion", "2.0")
        ));
        Comparison andFail = CompositeComparison.and(List.of(
                ContextValueComparison.equalsTo("country", "US"),
                SemVerComparison.lowerThan("appVersion", "2.0")
        ));
        Comparison orMatch = CompositeComparison.or(List.of(
                ContextValueComparison.equalsTo("country", "CA"),
                SemVerComparison.greaterThan("appVersion", "2.0")
        ));
        Comparison orFail = CompositeComparison.or(List.of(
                ContextValueComparison.equalsTo("country", "CA"),
                SemVerComparison.lowerThan("appVersion", "2.0")
        ));

        assertTrue(andMatch.test(ctx));
        assertFalse(andFail.test(ctx));
        assertTrue(orMatch.test(ctx));
        assertFalse(orFail.test(ctx));
        assertThrows(IllegalArgumentException.class, () -> CompositeComparison.and(List.of()));
    }

    @Test
    void notComparisonNegatesChildAndWorksNested() {
        RequestContext usBeta = RequestContext.of(Map.of("country", "US", "tier", "beta", "appVersion", "3.0.1"));
        RequestContext usStable = RequestContext.of(Map.of("country", "US", "tier", "stable", "appVersion", "3.0.1"));

        Comparison nonBetaUsV3 = CompositeComparison.and(List.of(
                ContextValueComparison.equalsTo("country", "US"),
                NotComparison.of(ContextValueComparison.equalsTo("tier", "beta")),
                NotComparison.of(SemVerComparison.lowerThan("appVersion", "3.0"))
        ));

        assertFalse(nonBetaUsV3.test(usBeta));
        assertTrue(nonBetaUsV3.test(usStable));
    }
}
