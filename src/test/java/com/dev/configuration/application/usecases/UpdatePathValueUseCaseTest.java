package com.dev.configuration.application.usecases;

import com.dev.configuration.application.usecases.command.dto.UpdatePathValueCommand;
import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.application.port.ClockPort;
import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.application.port.IdGenerator;
import com.dev.configuration.application.usecases.command.UpdatePathValueUseCase;
import com.dev.configuration.domain.comparison.CompositeComparison;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.exception.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.ConfigurationVersionField;
import com.dev.configuration.domain.ConfigurationVersionRule;
import com.dev.configuration.domain.comparison.ContextValueComparison;
import com.dev.configuration.domain.comparison.DummyComparison;
import com.dev.configuration.domain.FieldPath;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.StringNode;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdatePathValueUseCaseTest {

    @Mock
    private ConfigurationWriteRepository writeRepository;
    @Mock
    private ConfigurationCachePort cachePort;
    @Mock
    private IdGenerator idGenerator;
    @Mock
    private ClockPort clock;
    @Mock
    private AuditPort auditPort;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private UpdatePathValueUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new UpdatePathValueUseCase(
                writeRepository, cachePort, idGenerator, clock, auditPort, jsonMapper);
    }

    @Test
    void handle_clonesFieldsUpdatesMatchingSiteCodeRulesAndPromotesNewVersion() {
        Instant now = Instant.parse("2026-12-12T12:00:00Z");
        Configuration config = Configuration.reconstitute(10L, "app-config", List.of(), List.of());
        VersionId oldVersionId = VersionId.of("v1");
        VersionId newVersionId = VersionId.of("v2");

        ConfigurationVersionField targetField = ConfigurationVersionField.create(
                FieldPath.of(List.of("banner", "text")),
                List.of(
                        ConfigurationVersionRule.create(0, ContextValueComparison.equalsTo("sitecode", "pl"), "\"old-pl\""),
                        ConfigurationVersionRule.create(1, CompositeComparison.or(List.of(
                                ContextValueComparison.equalsTo("sitecode", "ro"),
                                ContextValueComparison.equalsTo("sitecode", "pl")
                        )), "\"old-or\""),
                        ConfigurationVersionRule.create(2, ContextValueComparison.equalsTo("sitecode", "de"), "\"keep-de\"")
                )
        );
        ConfigurationVersionField untouchedField = ConfigurationVersionField.create(
                FieldPath.of(List.of("other", "flag")),
                List.of(ConfigurationVersionRule.create(0, DummyComparison.alwaysTrue(), "true"))
        );

        ConfigurationVersion currentVersion = ConfigurationVersion.create(
                oldVersionId, 10L, "alice", "v1", Instant.parse("2026-12-11T00:00:00Z"),
                List.of(targetField, untouchedField)
        );

        when(writeRepository.findByName("app-config")).thenReturn(Optional.of(config));
        when(writeRepository.findLatestTimelineEntry(10L))
                .thenReturn(Optional.of(TimelineEntry.create(10L, Instant.EPOCH, "alice", oldVersionId)));
        when(writeRepository.findVersionByConfigurationIdAndVersionId(10L, oldVersionId))
                .thenReturn(Optional.of(currentVersion));
        when(idGenerator.generateVersionId()).thenReturn(newVersionId);
        when(clock.now()).thenReturn(now);

        var command = new UpdatePathValueCommand(
                "app-config",
                List.of("banner", "text"),
                StringNode.valueOf("new-pl"),
                "pl",
                "bob",
                "Update PL banner"
        );

        VersionId returned = useCase.execute(command);

        assertThat(returned).isEqualTo(newVersionId);

        ArgumentCaptor<ConfigurationVersion> versionCaptor = ArgumentCaptor.forClass(ConfigurationVersion.class);
        verify(writeRepository).saveVersion(versionCaptor.capture());

        ConfigurationVersion saved = versionCaptor.getValue();
        assertThat(saved.getVersionId()).isEqualTo(newVersionId);
        assertThat(saved.getCreator()).isEqualTo("bob");
        assertThat(saved.getDescription()).isEqualTo("Update PL banner");

        List<ConfigurationVersionRule> updatedRules = saved.getFields().get(0).getRules();
        assertThat(updatedRules.get(0).getRawJsonValue()).isEqualTo("\"new-pl\"");
        assertThat(updatedRules.get(1).getRawJsonValue()).isEqualTo("\"new-pl\"");
        assertThat(updatedRules.get(2).getRawJsonValue()).isEqualTo("\"keep-de\"");

        assertThat(saved.getFields().get(1).getRules().getFirst().getRawJsonValue()).isEqualTo("true");

        ArgumentCaptor<TimelineEntry> timelineCaptor = ArgumentCaptor.forClass(TimelineEntry.class);
        verify(writeRepository).saveTimelineEntry(timelineCaptor.capture());
        assertThat(timelineCaptor.getValue().getVersionId()).isEqualTo(newVersionId);
        assertThat(timelineCaptor.getValue().getPromoter()).isEqualTo("bob");

        verify(cachePort).refresh("app-config");
        verify(auditPort).recordCreation(10L, newVersionId, "bob", now);
        verify(auditPort).recordPromotion(10L, newVersionId, "bob", now);
    }

    @Test
    void handle_throwsNotFoundWhenConfigurationMissing() {
        when(writeRepository.findByName("missing")).thenReturn(Optional.empty());

        var command = new UpdatePathValueCommand(
                "missing", List.of("a"), StringNode.valueOf("x"), "pl", "bob", "desc");

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(ConfigurationNotFoundException.class);
    }

    @Test
    void handle_throwsIllegalArgumentWhenPathDoesNotExistInCurrentVersion() {
        Configuration config = Configuration.reconstitute(10L, "app-config", List.of(), List.of());
        VersionId v1 = VersionId.of("v1");
        ConfigurationVersion current = ConfigurationVersion.create(
                v1, 10L, "alice", "v1", Instant.EPOCH,
                List.of(ConfigurationVersionField.create(
                        FieldPath.of(List.of("existing")),
                        List.of(ConfigurationVersionRule.create(0, DummyComparison.alwaysTrue(), "1"))
                ))
        );

        when(writeRepository.findByName("app-config")).thenReturn(Optional.of(config));
        when(writeRepository.findLatestTimelineEntry(10L))
                .thenReturn(Optional.of(TimelineEntry.create(10L, Instant.EPOCH, "alice", v1)));
        when(writeRepository.findVersionByConfigurationIdAndVersionId(10L, v1))
                .thenReturn(Optional.of(current));

        var command = new UpdatePathValueCommand(
                "app-config", List.of("non", "existent"), StringNode.valueOf("x"), "pl", "bob", "desc");

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
