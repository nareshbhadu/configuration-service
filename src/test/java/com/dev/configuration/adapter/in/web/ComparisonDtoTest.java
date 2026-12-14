package com.dev.configuration.adapter.in.web;

import com.dev.configuration.adapter.in.web.dto.request.ComparisonDto;
import com.dev.configuration.domain.comparison.Comparison;
import com.dev.configuration.domain.ComparisonType;
import com.dev.configuration.domain.comparison.CompositeComparison;
import com.dev.configuration.domain.comparison.ContextValueComparison;
import com.dev.configuration.domain.comparison.DummyComparison;
import com.dev.configuration.domain.comparison.NotComparison;
import com.dev.configuration.domain.comparison.SemVerComparison;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ComparisonDtoTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void roundTripsAllPolymorphicComparisonTypes() {
        Comparison domain = CompositeComparison.and(List.of(
                SemVerComparison.greaterThan("client-version", "2.0.0"),
                ContextValueComparison.equalsTo("sitecode", "in"),
                NotComparison.of(DummyComparison.alwaysFalse())
        ));

        ComparisonDto dto = ComparisonDto.fromDomain(domain);
        String json = jsonMapper.writeValueAsString(dto);
        ComparisonDto deserialized = jsonMapper.readValue(json, ComparisonDto.class);

        assertThat(deserialized.toDomain()).isEqualTo(domain);
        assertThat(json).contains("\"type\":\"composite\"");
        assertThat(json).contains("\"type\":\"semver\"");
        assertThat(json).contains("\"type\":\"context_value\"");
        assertThat(json).contains("\"type\":\"not\"");
        assertThat(json).contains("\"type\":\"dummy\"");
    }

    @Test
    void deserializesSemVerComparisonFromJson() {
        String json = """
                {
                  "type": "semver",
                  "field": "client-version",
                  "expected": "1.2.3",
                  "comparator": "Equals"
                }
                """;

        ComparisonDto dto = jsonMapper.readValue(json, ComparisonDto.class);

        assertThat(dto.toDomain()).isEqualTo(new SemVerComparison("client-version", "1.2.3", ComparisonType.Equals));
    }
}
