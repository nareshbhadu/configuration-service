package com.dev.configuration.application.command;

import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.application.port.ClockPort;
import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationAlreadyDeletedException;
import com.dev.configuration.domain.ConfigurationNotFoundException;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;

@Service
public class TombstoneConfigurationCommandHandler {

    private final ConfigurationWriteRepository writeRepository;
    private final ConfigurationCachePort cachePort;
    private final ClockPort clock;
    private final AuditPort auditPort;

    public TombstoneConfigurationCommandHandler(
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

    public void handle(TombstoneConfigurationCommand command) {
        Objects.requireNonNull(command, "command must not be null");

        Configuration configuration = writeRepository.findByName(command.name())
                .orElseThrow(() -> new ConfigurationNotFoundException("Configuration not found: " + command.name()));

        writeRepository.findLatestTimelineEntry(configuration.getId())
                .filter(entry -> entry.versionId().isTombstone())
                .ifPresent(entry -> {
                    throw new ConfigurationAlreadyDeletedException(
                            "Configuration is already deleted: " + command.name());
                });

        Instant now = clock.now();
        TimelineEntry tombstone = TimelineEntry.create(
                configuration.getId(), now, command.actor(), VersionId.TOMBSTONE);

        writeRepository.saveTimelineEntry(tombstone);
        cachePort.evict(configuration.getName());
        auditPort.recordDeletion(configuration.getId(), command.actor(), now);
    }
}
