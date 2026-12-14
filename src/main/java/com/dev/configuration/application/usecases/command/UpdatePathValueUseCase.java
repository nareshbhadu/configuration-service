package com.dev.configuration.application.usecases.command;

import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.application.port.ClockPort;
import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.application.port.IdGenerator;
import com.dev.configuration.application.usecases.command.dto.UpdatePathValueCommand;
import com.dev.configuration.domain.comparison.Comparison;
import com.dev.configuration.domain.comparison.CompositeComparison;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.exception.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.ConfigurationVersionField;
import com.dev.configuration.domain.ConfigurationVersionRule;
import com.dev.configuration.domain.comparison.ContextValueComparison;
import com.dev.configuration.domain.comparison.DummyComparison;
import com.dev.configuration.domain.FieldPath;
import com.dev.configuration.domain.comparison.NotComparison;
import com.dev.configuration.domain.comparison.SemVerComparison;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class UpdatePathValueUseCase {

    private static final String SITE_CODE_KEY = "sitecode";

    private final ConfigurationWriteRepository writeRepository;
    private final ConfigurationCachePort cachePort;
    private final IdGenerator idGenerator;
    private final ClockPort clock;
    private final AuditPort auditPort;
    private final JsonMapper jsonMapper;

    public UpdatePathValueUseCase(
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

    public VersionId execute(UpdatePathValueCommand command) {
        Objects.requireNonNull(command, "command must not be null");

        Configuration configuration = writeRepository.findByName(command.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + command.name()));

        TimelineEntry latestEntry = writeRepository.findLatestTimelineEntry(configuration.getId())
                .orElseThrow(() -> new ConfigurationNotFoundException(
                        "No active version for configuration: " + command.name()));

        if (latestEntry.getVersionId().isTombstone()) {
            throw new ConfigurationNotFoundException("Configuration is deleted: " + command.name());
        }

        ConfigurationVersion currentVersion = writeRepository
                .findVersionByConfigurationIdAndVersionId(configuration.getId(), latestEntry.getVersionId())
                .orElseThrow(() -> new ConfigurationNotFoundException(
                        "Current version not found: " + latestEntry.getVersionId().getValue()));

        FieldPath targetPath = FieldPath.of(command.path());
        boolean pathExists = currentVersion.getFields().stream()
                .anyMatch(field -> field.getPath().equals(targetPath));
        if (!pathExists) {
            throw new IllegalArgumentException(
                    "The given path does not exist in the current configuration: " + targetPath.dottedKey());
        }

        String serializedValue = command.value() == null ? "null" : jsonMapper.writeValueAsString(command.value());
        List<ConfigurationVersionField> updatedFields = cloneAndUpdateFields(
                currentVersion.getFields(), targetPath, command.siteCode(), serializedValue);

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
            boolean isTargetField = field.getPath().equals(targetPath);
            List<ConfigurationVersionRule> updatedRules = new ArrayList<>(field.getRules().size());
            for (ConfigurationVersionRule rule : field.getRules()) {
                String value = (isTargetField && matchesSiteCode(rule.getComparison(), siteCode))
                        ? newSerializedValue
                        : rule.getRawJsonValue();
                updatedRules.add(ConfigurationVersionRule.create(rule.getRuleOrder(), rule.getComparison(), value));
            }
            updatedFields.add(ConfigurationVersionField.create(field.getPath(), updatedRules));
        }
        return updatedFields;
    }

    private boolean matchesSiteCode(Comparison comparison, String siteCode) {
        if (siteCode == null) {
            return false;
        }
        return switch (comparison) {
            case ContextValueComparison cv ->
                    SITE_CODE_KEY.equals(cv.getKey()) && siteCode.equals(cv.getExpected());
            case CompositeComparison composite -> composite.isAnd()
                    ? composite.getComparisons().stream().allMatch(c -> matchesSiteCode(c, siteCode))
                    : composite.getComparisons().stream().anyMatch(c -> matchesSiteCode(c, siteCode));
            case NotComparison not -> !matchesSiteCode(not.getNot(), siteCode);
            case DummyComparison dummy -> dummy.isResult();
            case SemVerComparison ignored -> false;
        };
    }
}
