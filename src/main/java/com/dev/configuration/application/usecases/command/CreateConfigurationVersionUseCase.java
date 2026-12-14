package com.dev.configuration.application.usecases.command;

import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.application.port.ClockPort;
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.application.port.IdGenerator;
import com.dev.configuration.application.usecases.command.dto.CreateConfigurationVersionCommand;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.ConfigurationVersionField;
import com.dev.configuration.domain.ConfigurationVersionRule;
import com.dev.configuration.domain.exception.DuplicateFieldPathException;
import com.dev.configuration.domain.FieldPath;
import com.dev.configuration.domain.VersionId;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class CreateConfigurationVersionUseCase {

    private final ConfigurationWriteRepository writeRepository;
    private final IdGenerator idGenerator;
    private final ClockPort clock;
    private final AuditPort auditPort;
    private final JsonMapper jsonMapper;

    public CreateConfigurationVersionUseCase(
            ConfigurationWriteRepository writeRepository,
            IdGenerator idGenerator,
            ClockPort clock,
            AuditPort auditPort,
            JsonMapper jsonMapper
    ) {
        this.writeRepository = writeRepository;
        this.idGenerator = idGenerator;
        this.clock = clock;
        this.auditPort = auditPort;
        this.jsonMapper = jsonMapper;
    }

    public VersionId execute(CreateConfigurationVersionCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        if (command.name() == null || command.name().isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (command.creator() == null || command.creator().isBlank()) {
            throw new IllegalArgumentException("creator must not be blank");
        }

        List<ConfigurationVersionField> fields = buildFields(command.fields());

        Configuration configuration = writeRepository.findByName(command.name())
                .orElseGet(() -> writeRepository.save(Configuration.create(command.name())));

        VersionId versionId = idGenerator.generateVersionId();
        Instant now = clock.now();

        ConfigurationVersion version = ConfigurationVersion.create(
                versionId,
                configuration.getId(),
                command.creator(),
                command.description(),
                now,
                fields
        );

        writeRepository.saveVersion(version);
        auditPort.recordCreation(configuration.getId(), versionId, command.creator(), now);

        return versionId;
    }

    private List<ConfigurationVersionField> buildFields(List<CreateConfigurationVersionCommand.FieldDefinition> fieldDefs) {
        List<ConfigurationVersionField> fields = new ArrayList<>(fieldDefs.size());
        Set<FieldPath> seenPaths = new HashSet<>();

        for (CreateConfigurationVersionCommand.FieldDefinition fieldDef : fieldDefs) {
            FieldPath path = FieldPath.of(fieldDef.path());
            if (!seenPaths.add(path)) {
                throw new DuplicateFieldPathException("Duplicate field path: " + path.dottedKey());
            }

            List<CreateConfigurationVersionCommand.RuleDefinition> ruleDefs = fieldDef.rules();
            List<ConfigurationVersionRule> rules = new ArrayList<>(ruleDefs.size());
            for (int i = 0; i < ruleDefs.size(); i++) {
                CreateConfigurationVersionCommand.RuleDefinition ruleDef = ruleDefs.get(i);
                String rawJson = ruleDef.value() == null ? "null" : jsonMapper.writeValueAsString(ruleDef.value());
                rules.add(ConfigurationVersionRule.create(i, ruleDef.comparison(), rawJson));
            }
            fields.add(ConfigurationVersionField.create(path, rules));
        }
        return fields;
    }
}
