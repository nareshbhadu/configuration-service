package com.dev.configuration.application.usecases;

import com.dev.configuration.application.usecases.command.dto.PromoteVersionCommand;
import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.application.port.ClockPort;
import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.application.usecases.command.PromoteVersionUseCase;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.exception.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.exception.InvalidVersionException;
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
class PromoteVersionUseCaseTest {

    @Mock
    private ConfigurationWriteRepository writeRepository;
    @Mock
    private ConfigurationCachePort cachePort;
    @Mock
    private ClockPort clock;
    @Mock
    private AuditPort auditPort;

    private PromoteVersionUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new PromoteVersionUseCase(writeRepository, cachePort, clock, auditPort);
    }

    @Test
    void handle_promotesExistingVersionRefreshesCacheAndAudits() {
        Instant now = Instant.parse("2026-12-12T15:00:00Z");
        Configuration config = Configuration.reconstitute(5L, "my-spec", List.of(), List.of());
        VersionId versionId = VersionId.of("v2");
        ConfigurationVersion version = ConfigurationVersion.create(versionId, 5L, "alice", "d", Instant.EPOCH, List.of());

        when(writeRepository.findByName("my-spec")).thenReturn(Optional.of(config));
        when(writeRepository.findLatestTimelineEntry(5L))
                .thenReturn(Optional.of(TimelineEntry.create(5L, Instant.EPOCH, "alice", VersionId.of("v1"))));
        when(writeRepository.findVersionByConfigurationIdAndVersionId(5L, versionId))
                .thenReturn(Optional.of(version));
        when(clock.now()).thenReturn(now);

        useCase.execute(new PromoteVersionCommand("my-spec", versionId, "carol"));

        ArgumentCaptor<TimelineEntry> captor = ArgumentCaptor.forClass(TimelineEntry.class);
        verify(writeRepository).saveTimelineEntry(captor.capture());
        assertThat(captor.getValue().getConfigurationId()).isEqualTo(5L);
        assertThat(captor.getValue().getVersionId()).isEqualTo(versionId);
        assertThat(captor.getValue().getPromoter()).isEqualTo("carol");
        assertThat(captor.getValue().getAppliedAt()).isEqualTo(now);

        verify(cachePort).refresh("my-spec");
        verify(auditPort).recordPromotion(5L, versionId, "carol", now);
    }

    @Test
    void handle_throwsInvalidVersionWhenVersionNotFound() {
        Configuration config = Configuration.reconstitute(5L, "my-spec", List.of(), List.of());
        VersionId versionId = VersionId.of("nonexistent");

        when(writeRepository.findByName("my-spec")).thenReturn(Optional.of(config));
        when(writeRepository.findLatestTimelineEntry(5L)).thenReturn(Optional.empty());
        when(writeRepository.findVersionByConfigurationIdAndVersionId(5L, versionId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(new PromoteVersionCommand("my-spec", versionId, "carol")))
                .isInstanceOf(InvalidVersionException.class);
        verify(writeRepository, never()).saveTimelineEntry(any());
    }

    @Test
    void handle_throwsInvalidVersionWhenAlreadyCurrent() {
        Configuration config = Configuration.reconstitute(5L, "my-spec", List.of(), List.of());
        VersionId v1 = VersionId.of("v1");

        when(writeRepository.findByName("my-spec")).thenReturn(Optional.of(config));
        when(writeRepository.findLatestTimelineEntry(5L))
                .thenReturn(Optional.of(TimelineEntry.create(5L, Instant.EPOCH, "alice", v1)));

        assertThatThrownBy(() -> useCase.execute(new PromoteVersionCommand("my-spec", v1, "carol")))
                .isInstanceOf(InvalidVersionException.class);
    }

    @Test
    void handle_throwsNotFoundWhenConfigMissing() {
        when(writeRepository.findByName("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> useCase.execute(new PromoteVersionCommand("missing", VersionId.of("v1"), "carol")))
                .isInstanceOf(ConfigurationNotFoundException.class);
    }
}
