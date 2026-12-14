package com.dev.configuration.adapter.in.web.dto.request;

import com.dev.configuration.application.usecases.command.dto.CreateConfigurationVersionCommand;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

import java.util.List;

public record CreateConfigurationVersionRequest(
        @NotBlank String name,
        String description,
        @NotNull List<@NotNull @Valid FieldDefinitionDto> fields
) {

    public CreateConfigurationVersionCommand toCommand(String creator) {
        List<CreateConfigurationVersionCommand.FieldDefinition> commandFields = fields.stream()
                .map(FieldDefinitionDto::toCommandField)
                .toList();
        return new CreateConfigurationVersionCommand(name, description, creator, commandFields);
    }

    public record FieldDefinitionDto(
            @NotEmpty List<@NotBlank String> path,
            @NotNull List<@NotNull @Valid RuleDefinitionDto> rules
    ) {
        public CreateConfigurationVersionCommand.FieldDefinition toCommandField() {
            List<CreateConfigurationVersionCommand.RuleDefinition> commandRules = rules.stream()
                    .map(RuleDefinitionDto::toCommandRule)
                    .toList();
            return new CreateConfigurationVersionCommand.FieldDefinition(path, commandRules);
        }
    }

    public record RuleDefinitionDto(
            @NotNull @Valid ComparisonDto comparison,
            @NotNull JsonNode value
    ) {
        public CreateConfigurationVersionCommand.RuleDefinition toCommandRule() {
            return new CreateConfigurationVersionCommand.RuleDefinition(comparison.toDomain(), value);
        }
    }
}
