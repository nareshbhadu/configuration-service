package com.dev.configuration.application.port;

import com.dev.configuration.application.query.PagedResult;
import com.dev.configuration.application.query.SpecSummary;
import com.dev.configuration.application.query.VersionOverview;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;

import java.util.Optional;

public interface ConfigurationReadRepository {

    Optional<ConfigurationVersion> findCurrentVersionByName(String name);

    Optional<Configuration> findByName(String name);

    PagedResult<SpecSummary> listSpecs(int page, int size, String sortBy);

    PagedResult<TimelineEntry> findTimeline(Long configurationId, int page, int size, String sortBy);

    PagedResult<VersionOverview> findVersions(Long configurationId, int page, int size, String sortBy);

    Optional<ConfigurationVersion> findVersionById(Long configurationId, VersionId versionId);
}
