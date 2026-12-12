package com.dev.configuration.application.command;

import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.application.port.ClockPort;
import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.application.port.IdGenerator;
import com.dev.configuration.domain.Comparison;
import com.dev.configuration.domain.CompositeComparison;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.ConfigurationVersionField;
import com.dev.configuration.domain.ConfigurationVersionRule;
import com.dev.configuration.domain.ContextValueComparison;
import com.dev.configuration.domain.DummyComparison;
import com.dev.configuration.domain.FieldPath;
import com.dev.configuration.domain.NotComparison;
import com.dev.configuration.domain.SemVerComparison;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class UpdatePathValueCommandHandler {

    private static final String SITE_CODE_KEY = "sitecode";

    private final ConfigurationWriteRepository writeRepository;
    private final ConfigurationCachePort cachePort;
    private final IdGenerator idGenerator;
    private final ClockPort clock;
    private final AuditPort auditPort;
    private final JsonMapper jsonMapper;

    public UpdatePathValueCommandHandler(
            ConfigurationWriteRepository writeRepository,
            ConfigurationCachePort cachePort,
            IdGenerator idGenerator,
            ClockPort clock,
            AuditPort auditPort,
            JsonMapper jsonMapper
    ) {
        this.writeRepository = writeRepository;
        this.cachePort = cachePort;
        this.idGenerator = idGenerator;
        this.clock = clock;
        this.auditPort = auditPort;
        this.jsonMapper = jsonMapper;
    }

    public VersionId handle(UpdatePathValueCommand command) {
        Objects.requireNonNull(command, "command must not be null");

        Configuration configuration = writeRepository.findByName(command.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + command.name()));

        TimelineEntry latestEntry = writeRepository.findLatestTimelineEntry(configuration.getId())
                .orElseThrow(() -> new ConfigurationNotFoundException(
                        "No active version for configuration: " + command.name()));

        if (latestEntry.versionId().isTombstone()) {
            throw new ConfigurationNotFoundException("Configuration is deleted: " + command.name());
        }

        ConfigurationVersion currentVersion = writeRepository
                .findVersionByConfigurationIdAndVersionId(configuration.getId(), latestEntry.versionId())
                .orElseThrow(() -> new ConfigurationNotFoundException(
                        "Current version not found: " + latestEntry.versionId().value()));

        FieldPath targetPath = FieldPath.of(command.path());
        boolean pathExists = currentVersion.fields().stream()
                .anyMatch(field -> field.path().equals(targetPath));
        if (!pathExists) {
            throw new IllegalArgumentException(
                    "The given path does not exist in the current configuration: " + targetPath.dottedKey());
        }

        String serializedValue = command.value() == null ? "null" : jsonMapper.writeValueAsString(command.value());
        List<ConfigurationVersionField> updatedFields = cloneAndUpdateFields(
                currentVersion.fields(), targetPath, command.siteCode(), serializedValue);

        VersionId newVersionId = idGenerator.generateVersionId();
        Instant now = clock.now();

        ConfigurationVersion newVersion = ConfigurationVersion.create(
                newVersionId,
                configuration.getId(),
                command.actor(),
                command.description(),
                now,
                updatedFields
        );

        writeRepository.saveVersion(newVersion);
        auditPort.recordCreation(configuration.getId(), newVersionId, command.actor(), now);

        TimelineEntry promotedEntry = TimelineEntry.create(
                configuration.getId(), now, command.actor(), newVersionId);
        writeRepository.saveTimelineEntry(promotedEntry);

        cachePort.refresh(configuration.getName());
        auditPort.recordPromotion(configuration.getId(), newVersionId, command.actor(), now);

        return newVersionId;
    }

    private List<ConfigurationVersionField> cloneAndUpdateFields(
            List<ConfigurationVersionField> existingFields,
            FieldPath targetPath,
            String siteCode,
            String newSerializedValue
    ) {
        List<ConfigurationVersionField> updatedFields = new ArrayList<>(existingFields.size());
        for (ConfigurationVersionField field : existingFields) {
            boolean isTargetField = field.path().equals(targetPath);
            List<ConfigurationVersionRule> updatedRules = new ArrayList<>(field.rules().size());
            for (ConfigurationVersionRule rule : field.rules()) {
                String value = (isTargetField && matchesSiteCode(rule.comparison(), siteCode))
                        ? newSerializedValue
                        : rule.rawJsonValue();
                updatedRules.add(ConfigurationVersionRule.create(rule.ruleOrder(), rule.comparison(), value));
            }
            updatedFields.add(ConfigurationVersionField.create(field.path(), updatedRules));
        }
        return updatedFields;
    }

    private boolean matchesSiteCode(Comparison comparison, String siteCode) {
        if (siteCode == null) {
            return false;
        }
        return switch (comparison) {
            case ContextValueComparison cv ->
                    SITE_CODE_KEY.equals(cv.key()) && siteCode.equals(cv.expected());
            case CompositeComparison composite -> composite.and()
                    ? composite.comparisons().stream().allMatch(c -> matchesSiteCode(c, siteCode))
                    : composite.comparisons().stream().anyMatch(c -> matchesSiteCode(c, siteCode));
            case NotComparison not -> !matchesSiteCode(not.not(), siteCode);
            case DummyComparison dummy -> dummy.result();
            case SemVerComparison ignored -> false;
        };
    }
}
