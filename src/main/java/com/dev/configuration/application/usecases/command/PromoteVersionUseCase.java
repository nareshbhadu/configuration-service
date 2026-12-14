package com.dev.configuration.application.usecases.command;

import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.application.port.ClockPort;
import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.application.usecases.command.dto.PromoteVersionCommand;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.exception.ConfigurationNotFoundException;
import com.dev.configuration.domain.exception.InvalidVersionException;
import com.dev.configuration.domain.TimelineEntry;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@Service
public class PromoteVersionUseCase {

    private final ConfigurationWriteRepository writeRepository;
    private final ConfigurationCachePort cachePort;
    private final ClockPort clock;
    private final AuditPort auditPort;

    public PromoteVersionUseCase(
            ConfigurationWriteRepository writeRepository,
            ConfigurationCachePort cachePort,
            ClockPort clock,
            AuditPort auditPort
    ) {
        this.writeRepository = writeRepository;
        this.cachePort = cachePort;
        this.clock = clock;
        this.auditPort = auditPort;
    }

    public void execute(PromoteVersionCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        if (command.versionId() == null || command.versionId().isTombstone()) {
            throw new InvalidVersionException("Invalid versionId for promotion: " + command.versionId());
        }

        Configuration configuration = writeRepository.findByName(command.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + command.name()));

        Optional<TimelineEntry> latestEntry = writeRepository.findLatestTimelineEntry(configuration.getId());
        if (latestEntry.isPresent() && latestEntry.get().getVersionId().equals(command.versionId())) {
            throw new InvalidVersionException(command.versionId().getValue() + " is already the current version");
        }

        writeRepository.findVersionByConfigurationIdAndVersionId(configuration.getId(), command.versionId())
                .orElseThrow(() -> new InvalidVersionException(
                        "Version not found for configuration " + command.name() + ": " + command.versionId().getValue()));

        Instant now = clock.now();
        TimelineEntry entry = TimelineEntry.create(
                configuration.getId(), now, command.promoter(), command.versionId());

        writeRepository.saveTimelineEntry(entry);
        cachePort.refresh(configuration.getName());
        auditPort.recordPromotion(configuration.getId(), command.versionId(), command.promoter(), now);
    }
}
