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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TombstoneConfigurationCommandHandlerTest {

    @Mock
    private ConfigurationWriteRepository writeRepository;
    @Mock
    private ConfigurationCachePort cachePort;
    @Mock
    private ClockPort clock;
    @Mock
    private AuditPort auditPort;

    private TombstoneConfigurationCommandHandler handler;

    @BeforeEach
    void setUp() {
        handler = new TombstoneConfigurationCommandHandler(writeRepository, cachePort, clock, auditPort);
    }

    @Test
    void handle_writesTombstoneEvictsCacheAndAuditsDeletion() {
        Instant now = Instant.parse("2026-12-12T18:00:00Z");
        Configuration config = Configuration.reconstitute(9L, "old-spec", List.of(), List.of());

        when(writeRepository.findByName("old-spec")).thenReturn(Optional.of(config));
        when(writeRepository.findLatestTimelineEntry(9L))
                .thenReturn(Optional.of(TimelineEntry.create(9L, Instant.EPOCH, "alice", VersionId.of("v1"))));
        when(clock.now()).thenReturn(now);

        handler.handle(new TombstoneConfigurationCommand("old-spec", "dave"));

        ArgumentCaptor<TimelineEntry> captor = ArgumentCaptor.forClass(TimelineEntry.class);
        verify(writeRepository).saveTimelineEntry(captor.capture());
        assertThat(captor.getValue().versionId()).isEqualTo(VersionId.TOMBSTONE);
        assertThat(captor.getValue().promoter()).isEqualTo("dave");
        assertThat(captor.getValue().appliedAt()).isEqualTo(now);

        verify(cachePort).evict("old-spec");
        verify(auditPort).recordDeletion(9L, "dave", now);
    }

    @Test
    void handle_throwsAlreadyDeletedWhenLatestIsTombstone() {
        Configuration config = Configuration.reconstitute(9L, "old-spec", List.of(), List.of());

        when(writeRepository.findByName("old-spec")).thenReturn(Optional.of(config));
        when(writeRepository.findLatestTimelineEntry(9L))
                .thenReturn(Optional.of(TimelineEntry.create(9L, Instant.EPOCH, "dave", VersionId.TOMBSTONE)));

        assertThatThrownBy(() -> handler.handle(new TombstoneConfigurationCommand("old-spec", "dave")))
                .isInstanceOf(ConfigurationAlreadyDeletedException.class);
        verify(writeRepository, never()).saveTimelineEntry(any());
    }

    @Test
    void handle_throwsNotFoundWhenConfigMissing() {
        when(writeRepository.findByName("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> handler.handle(new TombstoneConfigurationCommand("missing", "dave")))
                .isInstanceOf(ConfigurationNotFoundException.class);
    }
}
