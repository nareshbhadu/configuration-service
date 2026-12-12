package com.dev.configuration.application.command;

import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.application.port.ClockPort;
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.application.port.IdGenerator;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.ContextValueComparison;
import com.dev.configuration.domain.DummyComparison;
import com.dev.configuration.domain.DuplicateFieldPathException;
import com.dev.configuration.domain.VersionId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.BooleanNode;
import tools.jackson.databind.node.IntNode;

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
class CreateConfigurationVersionCommandHandlerTest {

    @Mock
    private ConfigurationWriteRepository writeRepository;
    @Mock
    private IdGenerator idGenerator;
    @Mock
    private ClockPort clock;
    @Mock
    private AuditPort auditPort;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private CreateConfigurationVersionCommandHandler handler;

    @BeforeEach
    void setUp() {
        handler = new CreateConfigurationVersionCommandHandler(
                writeRepository, idGenerator, clock, auditPort, jsonMapper);
    }

    @Test
    void handle_createsNewConfigurationAndSavesVersionWithOrderedRules() {
        Instant now = Instant.parse("2026-12-12T10:00:00Z");
        VersionId generatedId = VersionId.of("abc123");
        Configuration savedConfig = Configuration.reconstitute(42L, "checkout-flags", List.of(), List.of());

        when(writeRepository.findByName("checkout-flags")).thenReturn(Optional.empty());
        when(writeRepository.save(any(Configuration.class))).thenReturn(savedConfig);
        when(idGenerator.generateVersionId()).thenReturn(generatedId);
        when(clock.now()).thenReturn(now);

        var command = new CreateConfigurationVersionCommand(
                "checkout-flags",
                "Initial version",
                "alice",
                List.of(new CreateConfigurationVersionCommand.FieldDefinition(
                        List.of("feature", "enabled"),
                        List.of(
                                new CreateConfigurationVersionCommand.RuleDefinition(
                                        ContextValueComparison.equalsTo("country", "pl"), BooleanNode.TRUE),
                                new CreateConfigurationVersionCommand.RuleDefinition(
                                        DummyComparison.alwaysTrue(), BooleanNode.FALSE)
                        )
                ))
        );

        VersionId result = handler.handle(command);

        assertThat(result).isEqualTo(generatedId);

        ArgumentCaptor<ConfigurationVersion> versionCaptor = ArgumentCaptor.forClass(ConfigurationVersion.class);
        verify(writeRepository).saveVersion(versionCaptor.capture());

        ConfigurationVersion savedVersion = versionCaptor.getValue();
        assertThat(savedVersion.versionId()).isEqualTo(generatedId);
        assertThat(savedVersion.configurationId()).isEqualTo(42L);
        assertThat(savedVersion.creator()).isEqualTo("alice");
        assertThat(savedVersion.description()).isEqualTo("Initial version");
        assertThat(savedVersion.createdAt()).isEqualTo(now);
        assertThat(savedVersion.fields()).hasSize(1);
        assertThat(savedVersion.fields().getFirst().path().rawValues()).containsExactly("feature", "enabled");
        assertThat(savedVersion.fields().getFirst().rules()).hasSize(2);
        assertThat(savedVersion.fields().getFirst().rules().get(0).ruleOrder()).isEqualTo(0);
        assertThat(savedVersion.fields().getFirst().rules().get(0).rawJsonValue()).isEqualTo("true");
        assertThat(savedVersion.fields().getFirst().rules().get(1).ruleOrder()).isEqualTo(1);
        assertThat(savedVersion.fields().getFirst().rules().get(1).rawJsonValue()).isEqualTo("false");

        verify(auditPort).recordCreation(42L, generatedId, "alice", now);
    }

    @Test
    void handle_reusesExistingConfigurationWithoutSavingNewOne() {
        Instant now = Instant.parse("2026-12-12T10:05:00Z");
        VersionId generatedId = VersionId.of("ver-2");
        Configuration existing = Configuration.reconstitute(7L, "existing-spec", List.of(), List.of());

        when(writeRepository.findByName("existing-spec")).thenReturn(Optional.of(existing));
        when(idGenerator.generateVersionId()).thenReturn(generatedId);
        when(clock.now()).thenReturn(now);

        var command = new CreateConfigurationVersionCommand(
                "existing-spec", "v2", "bob",
                List.of(new CreateConfigurationVersionCommand.FieldDefinition(
                        List.of("timeout"),
                        List.of(new CreateConfigurationVersionCommand.RuleDefinition(
                                DummyComparison.alwaysTrue(), IntNode.valueOf(500)))
                ))
        );

        VersionId result = handler.handle(command);

        assertThat(result).isEqualTo(generatedId);
        verify(writeRepository, never()).save(any());
        verify(writeRepository).saveVersion(any(ConfigurationVersion.class));
        verify(auditPort).recordCreation(7L, generatedId, "bob", now);
    }

    @Test
    void handle_throwsDuplicateFieldPathExceptionOnDuplicatePaths() {
        var field = new CreateConfigurationVersionCommand.FieldDefinition(
                List.of("a", "b"),
                List.of(new CreateConfigurationVersionCommand.RuleDefinition(
                        DummyComparison.alwaysTrue(), BooleanNode.TRUE))
        );
        var command = new CreateConfigurationVersionCommand(
                "dup-spec", "desc", "alice", List.of(field, field));

        assertThatThrownBy(() -> handler.handle(command))
                .isInstanceOf(DuplicateFieldPathException.class);
        verify(writeRepository, never()).saveVersion(any());
    }
}
