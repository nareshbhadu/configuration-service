package com.dev.configuration.application.usecases;

import com.dev.configuration.application.usecases.query.GetPublicConfigUseCase;
import com.dev.configuration.application.usecases.query.dto.GetPublicConfigQuery;
import com.dev.configuration.application.model.PublicConfigResult;

import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.service.EtagCalculator;
import com.dev.configuration.domain.exception.ConfigurationNotFoundException;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.RequestContext;
import com.dev.configuration.domain.VersionId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetPublicConfigUseCaseTest {

    @Mock
    private ConfigurationCachePort cachePort;

    private final EtagCalculator etagCalculator = new EtagCalculator();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private GetPublicConfigUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new GetPublicConfigUseCase(cachePort, etagCalculator);
    }

    @Test
    void handle_returnsEvaluatedBodyWhenIfNoneMatchDoesNotMatch() {
        VersionId versionId = VersionId.of("ver-42");
        RequestContext context = RequestContext.of(Map.of("country", "pl"));
        JsonNode expectedBody = jsonMapper.createObjectNode().put("enabled", true);

        ConfigurationVersion version = mock(ConfigurationVersion.class);
        when(version.getVersionId()).thenReturn(versionId);
        when(version.evaluate(context)).thenReturn(expectedBody);
        when(cachePort.getCurrentVersion("flags")).thenReturn(Optional.of(version));

        PublicConfigResult result = useCase.execute(new GetPublicConfigQuery("flags", context, null));

        String expectedEtag = etagCalculator.calculate(versionId, context);
        assertThat(result.modified()).isTrue();
        assertThat(result.etag()).isEqualTo(expectedEtag);
        assertThat(result.versionId()).isEqualTo(versionId);
        assertThat(result.body()).isEqualTo(expectedBody);
    }

    @Test
    void handle_returnsNotModifiedWithoutEvaluatingWhenQuotedEtagMatches() {
        VersionId versionId = VersionId.of("ver-42");
        RequestContext context = RequestContext.of(Map.of("country", "pl"));
        String expectedEtag = etagCalculator.calculate(versionId, context);

        ConfigurationVersion version = mock(ConfigurationVersion.class);
        when(version.getVersionId()).thenReturn(versionId);
        when(cachePort.getCurrentVersion("flags")).thenReturn(Optional.of(version));

        PublicConfigResult result = useCase.execute(
                new GetPublicConfigQuery("flags", context, "\"" + expectedEtag + "\""));

        assertThat(result.modified()).isFalse();
        assertThat(result.etag()).isEqualTo(expectedEtag);
        assertThat(result.versionId()).isEqualTo(versionId);
        assertThat(result.body()).isNull();
        verify(version, never()).evaluate(context);
    }

    @Test
    void handle_throwsNotFoundWhenAbsentOrTombstone() {
        when(cachePort.getCurrentVersion("missing")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> useCase.execute(new GetPublicConfigQuery("missing", RequestContext.empty(), null)))
                .isInstanceOf(ConfigurationNotFoundException.class);

        ConfigurationVersion tombstoned = mock(ConfigurationVersion.class);
        when(tombstoned.getVersionId()).thenReturn(VersionId.TOMBSTONE);
        when(cachePort.getCurrentVersion("deleted")).thenReturn(Optional.of(tombstoned));
        assertThatThrownBy(() -> useCase.execute(new GetPublicConfigQuery("deleted", RequestContext.empty(), null)))
                .isInstanceOf(ConfigurationNotFoundException.class);
    }
}
