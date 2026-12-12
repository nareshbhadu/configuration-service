package com.dev.configuration.application.service;

import com.dev.configuration.domain.RequestContext;
import com.dev.configuration.domain.VersionId;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EtagCalculatorTest {

    private final EtagCalculator calculator = new EtagCalculator();

    @Test
    void calculate_isDeterministicRegardlessOfContextKeyOrder() {
        Map<String, String> orderA = new LinkedHashMap<>();
        orderA.put("platform", "ios");
        orderA.put("country", "pl");
        orderA.put("appVersion", "2.1.0");

        Map<String, String> orderB = new LinkedHashMap<>();
        orderB.put("appVersion", "2.1.0");
        orderB.put("country", "pl");
        orderB.put("platform", "ios");

        String etagA = calculator.calculate(VersionId.of("ver-1"), RequestContext.of(orderA));
        String etagB = calculator.calculate(VersionId.of("ver-1"), RequestContext.of(orderB));

        assertThat(etagA).isEqualTo(etagB).hasSize(40);
    }

    @Test
    void calculate_changesWhenVersionOrContextDiffers() {
        RequestContext ctx = RequestContext.of(Map.of("country", "pl"));
        String etag1 = calculator.calculate(VersionId.of("ver-1"), ctx);
        String etag2 = calculator.calculate(VersionId.of("ver-2"), ctx);
        String etag3 = calculator.calculate(VersionId.of("ver-1"), RequestContext.of(Map.of("country", "ro")));

        assertThat(etag1).isNotEqualTo(etag2);
        assertThat(etag1).isNotEqualTo(etag3);
    }

    @Test
    void matches_handlesRawAndQuotedEtags() {
        String etag = calculator.calculate(VersionId.of("ver-1"), RequestContext.empty());

        assertThat(calculator.matches(etag, etag)).isTrue();
        assertThat(calculator.matches(etag, "\"" + etag + "\"")).isTrue();
        assertThat(calculator.matches(etag, "  \"" + etag + "\"  ")).isTrue();
        assertThat(calculator.matches(etag, "different")).isFalse();
        assertThat(calculator.matches(etag, null)).isFalse();
        assertThat(calculator.matches(etag, "   ")).isFalse();
    }
}
