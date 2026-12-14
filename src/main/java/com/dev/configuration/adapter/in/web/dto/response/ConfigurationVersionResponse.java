package com.dev.configuration.adapter.in.web.dto.response;

import com.dev.configuration.adapter.in.web.dto.request.ComparisonDto;

import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.ConfigurationVersionField;
import com.dev.configuration.domain.ConfigurationVersionRule;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;

public record ConfigurationVersionResponse(
        String versionId,
        String creator,
        String description,
        Instant createdAt,
        List<FieldResponse> fields
) {

    public static ConfigurationVersionResponse from(ConfigurationVersion version, ObjectMapper objectMapper) {
        if (version == null) {
            return null;
        }
        List<FieldResponse> fieldResponses = version.getFields().stream()
                .map(field -> FieldResponse.from(field, objectMapper))
                .toList();
        return new ConfigurationVersionResponse(
                version.getVersionId().getValue(),
                version.getCreator(),
                version.getDescription(),
                version.getCreatedAt(),
                fieldResponses
        );
    }

    public record FieldResponse(
            List<String> path,
            List<RuleResponse> rules
    ) {
        public static FieldResponse from(ConfigurationVersionField field, ObjectMapper objectMapper) {
            List<RuleResponse> ruleResponses = field.getRules().stream()
                    .map(rule -> RuleResponse.from(rule, objectMapper))
                    .toList();
            return new FieldResponse(field.getPath().rawValues(), ruleResponses);
        }
    }

    public record RuleResponse(
            int ruleOrder,
            ComparisonDto comparison,
            JsonNode value
    ) {
        public static RuleResponse from(ConfigurationVersionRule rule, ObjectMapper objectMapper) {
            JsonNode parsedValue = objectMapper.readTree(rule.getRawJsonValue());
            return new RuleResponse(
                    rule.getRuleOrder(),
                    ComparisonDto.fromDomain(rule.getComparison()),
                    parsedValue
            );
        }
    }
}
