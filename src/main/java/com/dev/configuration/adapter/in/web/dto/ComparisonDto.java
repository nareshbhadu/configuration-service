package com.dev.configuration.adapter.in.web.dto;

import com.dev.configuration.domain.Comparison;
import com.dev.configuration.domain.ComparisonType;
import com.dev.configuration.domain.CompositeComparison;
import com.dev.configuration.domain.ContextValueComparison;
import com.dev.configuration.domain.DummyComparison;
import com.dev.configuration.domain.NotComparison;
import com.dev.configuration.domain.SemVerComparison;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.JsonTypeName;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "type"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = ComparisonDto.SemVerComparisonDto.class, name = SemVerComparison.TYPE),
        @JsonSubTypes.Type(value = ComparisonDto.ContextValueComparisonDto.class, name = ContextValueComparison.TYPE),
        @JsonSubTypes.Type(value = ComparisonDto.CompositeComparisonDto.class, name = CompositeComparison.TYPE),
        @JsonSubTypes.Type(value = ComparisonDto.NotComparisonDto.class, name = NotComparison.TYPE),
        @JsonSubTypes.Type(value = ComparisonDto.DummyComparisonDto.class, name = DummyComparison.TYPE)
})
public sealed interface ComparisonDto
        permits ComparisonDto.SemVerComparisonDto,
                ComparisonDto.ContextValueComparisonDto,
                ComparisonDto.CompositeComparisonDto,
                ComparisonDto.NotComparisonDto,
                ComparisonDto.DummyComparisonDto {

    Comparison toDomain();

    static ComparisonDto fromDomain(Comparison comparison) {
        return switch (comparison) {
            case SemVerComparison c -> new SemVerComparisonDto(c.field(), c.expected(), c.comparator());
            case ContextValueComparison c -> new ContextValueComparisonDto(c.key(), c.expected());
            case CompositeComparison c -> new CompositeComparisonDto(
                    c.comparisons().stream().map(ComparisonDto::fromDomain).toList(),
                    c.and()
            );
            case NotComparison c -> new NotComparisonDto(ComparisonDto.fromDomain(c.not()));
            case DummyComparison c -> new DummyComparisonDto(c.result());
        };
    }

    @JsonTypeName(SemVerComparison.TYPE)
    record SemVerComparisonDto(
            @NotBlank String field,
            @NotBlank String expected,
            @NotNull ComparisonType comparator
    ) implements ComparisonDto {
        @Override
        public Comparison toDomain() {
            return new SemVerComparison(field, expected, comparator);
        }
    }

    @JsonTypeName(ContextValueComparison.TYPE)
    record ContextValueComparisonDto(
            @NotBlank String key,
            @NotNull String expected
    ) implements ComparisonDto {
        @Override
        public Comparison toDomain() {
            return new ContextValueComparison(key, expected);
        }
    }

    @JsonTypeName(CompositeComparison.TYPE)
    record CompositeComparisonDto(
            @NotEmpty List<@NotNull @Valid ComparisonDto> comparisons,
            boolean and
    ) implements ComparisonDto {
        @Override
        public Comparison toDomain() {
            return new CompositeComparison(
                    comparisons.stream().map(ComparisonDto::toDomain).toList(),
                    and
            );
        }
    }

    @JsonTypeName(NotComparison.TYPE)
    record NotComparisonDto(
            @NotNull @Valid ComparisonDto not
    ) implements ComparisonDto {
        @Override
        public Comparison toDomain() {
            return new NotComparison(not.toDomain());
        }
    }

    @JsonTypeName(DummyComparison.TYPE)
    record DummyComparisonDto(
            boolean result
    ) implements ComparisonDto {
        @Override
        public Comparison toDomain() {
            return new DummyComparison(result);
        }
    }
}
