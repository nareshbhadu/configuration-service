package com.dev.configuration.application.usecases;

import com.dev.configuration.application.usecases.command.dto.CreateConfigurationVersionCommand;
import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.application.port.ClockPort;
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.application.port.IdGenerator;
import com.dev.configuration.application.usecases.command.CreateConfigurationVersionUseCase;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.comparison.ContextValueComparison;
import com.dev.configuration.domain.comparison.DummyComparison;
import com.dev.configuration.domain.exception.DuplicateFieldPathException;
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
class CreateConfigurationVersionUseCaseTest {

    @Mock
    private ConfigurationWriteRepository writeRepository;
    @Mock
    private IdGenerator idGenerator;
    @Mock
    private ClockPort clock;
    @Mock
    private AuditPort auditPort;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private CreateConfigurationVersionUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new CreateConfigurationVersionUseCase(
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

        VersionId result = useCase.execute(command);

        assertThat(result).isEqualTo(generatedId);

        ArgumentCaptor<ConfigurationVersion> versionCaptor = ArgumentCaptor.forClass(ConfigurationVersion.class);
        verify(writeRepository).saveVersion(versionCaptor.capture());

        ConfigurationVersion savedVersion = versionCaptor.getValue();
        assertThat(savedVersion.getVersionId()).isEqualTo(generatedId);
        assertThat(savedVersion.getConfigurationId()).isEqualTo(42L);
        assertThat(savedVersion.getCreator()).isEqualTo("alice");
        assertThat(savedVersion.getDescription()).isEqualTo("Initial version");
        assertThat(savedVersion.getCreatedAt()).isEqualTo(now);
        assertThat(savedVersion.getFields()).hasSize(1);
        assertThat(savedVersion.getFields().getFirst().getPath().rawValues()).containsExactly("feature", "enabled");
        assertThat(savedVersion.getFields().getFirst().getRules()).hasSize(2);
        assertThat(savedVersion.getFields().getFirst().getRules().get(0).getRuleOrder()).isEqualTo(0);
        assertThat(savedVersion.getFields().getFirst().getRules().get(0).getRawJsonValue()).isEqualTo("true");
        assertThat(savedVersion.getFields().getFirst().getRules().get(1).getRuleOrder()).isEqualTo(1);
        assertThat(savedVersion.getFields().getFirst().getRules().get(1).getRawJsonValue()).isEqualTo("false");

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

        VersionId result = useCase.execute(command);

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

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(DuplicateFieldPathException.class);
        verify(writeRepository, never()).saveVersion(any());
    }
}
