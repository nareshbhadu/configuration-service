package com.dev.configuration.application.command;

import com.dev.configuration.domain.Comparison;
import tools.jackson.databind.JsonNode;

import java.util.List;

public record CreateConfigurationVersionCommand(
        String name,
        String description,
        String creator,
        List<FieldDefinition> fields
) {

    public CreateConfigurationVersionCommand {
        fields = fields == null ? List.of() : List.copyOf(fields);
    }

    public record FieldDefinition(
            List<String> path,
            List<RuleDefinition> rules
    ) {
        public FieldDefinition {
            path = path == null ? List.of() : List.copyOf(path);
            rules = rules == null ? List.of() : List.copyOf(rules);
        }
    }

    public record RuleDefinition(
            Comparison comparison,
            JsonNode value
    ) {
    }
}
