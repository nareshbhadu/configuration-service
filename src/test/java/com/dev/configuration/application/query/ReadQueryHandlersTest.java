package com.dev.configuration.application.query;

import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.InvalidVersionException;
import com.dev.configuration.domain.RequestContext;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadQueryHandlersTest {

    @Mock
    private ConfigurationReadRepository readRepository;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void listSpecs_delegatesToReadRepository() {
        var handler = new ListSpecsQueryHandler(readRepository);
        PagedResult<SpecSummary> expected = new PagedResult<>(
                List.of(new SpecSummary("spec-a", null)), 0, 20, 1, 1);
        when(readRepository.listSpecs(0, 20, "name")).thenReturn(expected);

        PagedResult<SpecSummary> result = handler.handle(new ListSpecsQuery(0, 20, "name"));

        assertThat(result).isEqualTo(expected);
        verify(readRepository).listSpecs(0, 20, "name");
    }

    @Test
    void getSpecOverview_loadsConfigRecentTimelineAndCurrentVersion() {
        var handler = new GetSpecOverviewQueryHandler(readRepository);
        Configuration config = Configuration.reconstitute(1L, "spec-a", List.of(), List.of());
        TimelineEntry entry = TimelineEntry.create(1L, Instant.EPOCH, "alice", VersionId.of("v1"));
        ConfigurationVersion current = ConfigurationVersion.create(
                VersionId.of("v1"), 1L, "alice", "desc", Instant.EPOCH, List.of());

        when(readRepository.findByName("spec-a")).thenReturn(Optional.of(config));
        when(readRepository.findTimeline(1L, 0, 10, "-appliedAt"))
                .thenReturn(new PagedResult<>(List.of(entry), 0, 10, 1, 1));
        when(readRepository.findCurrentVersionByName("spec-a")).thenReturn(Optional.of(current));

        SpecOverviewResult result = handler.handle(new GetSpecOverviewQuery("spec-a"));

        assertThat(result.name()).isEqualTo("spec-a");
        assertThat(result.recentTimeline()).containsExactly(entry);
        assertThat(result.currentVersion()).isEqualTo(current);
    }

    @Test
    void getTimeline_loadsConfigAndDelegates() {
        var handler = new GetTimelineQueryHandler(readRepository);
        Configuration config = Configuration.reconstitute(2L, "spec-b", List.of(), List.of());
        PagedResult<TimelineEntry> page = new PagedResult<>(List.of(), 1, 25, 0, 0);

        when(readRepository.findByName("spec-b")).thenReturn(Optional.of(config));
        when(readRepository.findTimeline(2L, 1, 25, "-appliedAt")).thenReturn(page);

        assertThat(handler.handle(new GetTimelineQuery("spec-b", 1, 25, "-appliedAt"))).isEqualTo(page);
    }

    @Test
    void listVersions_loadsConfigAndDelegates() {
        var handler = new ListVersionsQueryHandler(readRepository);
        Configuration config = Configuration.reconstitute(3L, "spec-c", List.of(), List.of());
        PagedResult<VersionOverview> page = new PagedResult<>(List.of(), 0, 15, 0, 0);

        when(readRepository.findByName("spec-c")).thenReturn(Optional.of(config));
        when(readRepository.findVersions(3L, 0, 15, "-createdAt")).thenReturn(page);

        assertThat(handler.handle(new ListVersionsQuery("spec-c", 0, 15, "-createdAt"))).isEqualTo(page);
    }

    @Test
    void getVersion_returnsVersionOrThrowsInvalidVersion() {
        var handler = new GetVersionQueryHandler(readRepository);
        Configuration config = Configuration.reconstitute(4L, "spec-d", List.of(), List.of());
        VersionId v1 = VersionId.of("v1");
        ConfigurationVersion version = ConfigurationVersion.create(v1, 4L, "alice", "d", Instant.EPOCH, List.of());

        when(readRepository.findByName("spec-d")).thenReturn(Optional.of(config));
        when(readRepository.findVersionById(4L, v1)).thenReturn(Optional.of(version));
        when(readRepository.findVersionById(4L, VersionId.of("missing"))).thenReturn(Optional.empty());

        assertThat(handler.handle(new GetVersionQuery("spec-d", v1))).isEqualTo(version);
        assertThatThrownBy(() -> handler.handle(new GetVersionQuery("spec-d", VersionId.of("missing"))))
                .isInstanceOf(InvalidVersionException.class);
    }

    @Test
    void evaluateVersion_loadsSpecificVersionAndEvaluatesContext() {
        var handler = new EvaluateVersionQueryHandler(readRepository);
        Configuration config = Configuration.reconstitute(5L, "spec-e", List.of(), List.of());
        VersionId v1 = VersionId.of("v1");
        RequestContext ctx = RequestContext.of(Map.of("sitecode", "pl"));
        JsonNode evaluated = jsonMapper.createObjectNode().put("k", "v");

        ConfigurationVersion version = mock(ConfigurationVersion.class);
        when(version.evaluate(ctx)).thenReturn(evaluated);
        when(readRepository.findByName("spec-e")).thenReturn(Optional.of(config));
        when(readRepository.findVersionById(5L, v1)).thenReturn(Optional.of(version));

        JsonNode result = handler.handle(new EvaluateVersionQuery("spec-e", v1, ctx));

        assertThat(result).isEqualTo(evaluated);
        verify(version).evaluate(ctx);
    }

    @Test
    void queryHandlers_throwConfigurationNotFoundWhenConfigMissing() {
        when(readRepository.findByName("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new GetSpecOverviewQueryHandler(readRepository)
                .handle(new GetSpecOverviewQuery("unknown")))
                .isInstanceOf(ConfigurationNotFoundException.class);
        assertThatThrownBy(() -> new GetTimelineQueryHandler(readRepository)
                .handle(new GetTimelineQuery("unknown", 0, 10, null)))
                .isInstanceOf(ConfigurationNotFoundException.class);
        assertThatThrownBy(() -> new ListVersionsQueryHandler(readRepository)
                .handle(new ListVersionsQuery("unknown", 0, 10, null)))
                .isInstanceOf(ConfigurationNotFoundException.class);
        assertThatThrownBy(() -> new GetVersionQueryHandler(readRepository)
                .handle(new GetVersionQuery("unknown", VersionId.of("v1"))))
                .isInstanceOf(ConfigurationNotFoundException.class);
        assertThatThrownBy(() -> new EvaluateVersionQueryHandler(readRepository)
                .handle(new EvaluateVersionQuery("unknown", VersionId.of("v1"), RequestContext.empty())))
                .isInstanceOf(ConfigurationNotFoundException.class);
    }
}
