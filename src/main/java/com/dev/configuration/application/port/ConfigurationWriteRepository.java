package com.dev.configuration.application.port;

import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;

import java.util.Optional;

public interface ConfigurationWriteRepository {

    Optional<Configuration> findByName(String name);

    Configuration save(Configuration configuration);

    ConfigurationVersion saveVersion(ConfigurationVersion version);

    TimelineEntry saveTimelineEntry(TimelineEntry entry);

    Optional<TimelineEntry> findLatestTimelineEntry(Long configurationId);

    Optional<ConfigurationVersion> findVersionByConfigurationIdAndVersionId(Long configurationId, VersionId versionId);
}
