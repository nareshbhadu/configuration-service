package com.dev.configuration.adapter.out.persistence;

import com.dev.configuration.adapter.out.persistence.entity.ConfigurationEntity;
import com.dev.configuration.adapter.out.persistence.entity.ConfigurationVersionEntity;
import com.dev.configuration.adapter.out.persistence.entity.TimelineEntryEntity;
import com.dev.configuration.adapter.out.persistence.jpa.ConfigurationJpaRepository;
import com.dev.configuration.adapter.out.persistence.jpa.ConfigurationVersionJpaRepository;
import com.dev.configuration.adapter.out.persistence.jpa.TimelineEntryJpaRepository;
import com.dev.configuration.adapter.out.persistence.mapper.ConfigurationPersistenceMapper;
import com.dev.configuration.adapter.out.persistence.routing.ClientDatabaseContextHolder;
import com.dev.configuration.adapter.out.persistence.routing.DatabaseConnection;
import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.application.model.PagedResult;
import com.dev.configuration.application.model.SpecSummary;
import com.dev.configuration.application.model.VersionOverview;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@Repository
public class ConfigurationReadRepositoryAdapter implements ConfigurationReadRepository {

    private static final Map<String, String> SPEC_SORT_FIELDS = Map.of(
            "id", "id",
            "name", "name"
    );

    private static final Map<String, String> TIMELINE_SORT_FIELDS = Map.of(
            "id", "id",
            "appliedAt", "appliedAt",
            "promoter", "promoter",
            "version", "version",
            "versionId", "version"
    );

    private static final Map<String, String> VERSION_SORT_FIELDS = Map.of(
            "id", "id",
            "createdAt", "createdAt",
            "creator", "creator",
            "description", "description",
            "version", "version",
            "versionId", "version"
    );

    private static final Sort DEFAULT_SPEC_SORT = Sort.by(Sort.Direction.ASC, "name");
    private static final Sort DEFAULT_TIMELINE_SORT = Sort.by(Sort.Order.desc("appliedAt"), Sort.Order.desc("id"));
    private static final Sort DEFAULT_VERSION_SORT = Sort.by(Sort.Direction.DESC, "createdAt");

    private final ConfigurationJpaRepository configurationJpaRepository;
    private final ConfigurationVersionJpaRepository configurationVersionJpaRepository;
    private final TimelineEntryJpaRepository timelineEntryJpaRepository;
    private final ConfigurationPersistenceMapper mapper;
    private final TransactionTemplate readTransactionTemplate;

    public ConfigurationReadRepositoryAdapter(
            ConfigurationJpaRepository configurationJpaRepository,
            ConfigurationVersionJpaRepository configurationVersionJpaRepository,
            TimelineEntryJpaRepository timelineEntryJpaRepository,
            ConfigurationPersistenceMapper mapper,
            PlatformTransactionManager transactionManager
    ) {
        this.configurationJpaRepository = configurationJpaRepository;
        this.configurationVersionJpaRepository = configurationVersionJpaRepository;
        this.timelineEntryJpaRepository = timelineEntryJpaRepository;
        this.mapper = mapper;
        this.readTransactionTemplate = new TransactionTemplate(transactionManager);
        this.readTransactionTemplate.setReadOnly(true);
    }

    @Override
    public Optional<ConfigurationVersion> findCurrentVersionByName(String name) {
        return executeRead(() -> configurationJpaRepository.findByName(name)
                .flatMap(config -> timelineEntryJpaRepository
                        .findTopByConfigurationIdOrderByAppliedAtDescIdDesc(config.getId())
                        .flatMap(latestTimeline -> {
                            VersionId latestVersionId = VersionId.of(latestTimeline.getVersion());
                            if (latestVersionId.isTombstone()) {
                                return Optional.empty();
                            }
                            return configurationVersionJpaRepository
                                    .findByConfigurationIdAndVersion(config.getId(), latestVersionId.getValue())
                                    .map(mapper::toDomain);
                        })));
    }

    @Override
    public Optional<Configuration> findByName(String name) {
        return executeRead(() -> configurationJpaRepository.findByName(name).map(mapper::toDomain));
    }

    @Override
    public PagedResult<SpecSummary> listSpecs(int page, int size, String sortBy) {
        return executeRead(() -> {
            Pageable pageable = PageRequest.of(page, size, parseSort(sortBy, DEFAULT_SPEC_SORT, SPEC_SORT_FIELDS));
            Page<ConfigurationEntity> resultPage = configurationJpaRepository.findAll(pageable);
            List<SpecSummary> summaries = resultPage.getContent().stream()
                    .map(config -> new SpecSummary(config.getName(), findCurrentVersionOverview(config.getId())))
                    .toList();
            return toPagedResult(resultPage, summaries);
        });
    }

    @Override
    public PagedResult<TimelineEntry> findTimeline(Long configurationId, int page, int size, String sortBy) {
        return executeRead(() -> {
            Pageable pageable = PageRequest.of(page, size, parseSort(sortBy, DEFAULT_TIMELINE_SORT, TIMELINE_SORT_FIELDS));
            Page<TimelineEntryEntity> resultPage = timelineEntryJpaRepository.findByConfigurationId(configurationId, pageable);
            List<TimelineEntry> entries = resultPage.getContent().stream()
                    .map(mapper::toDomain)
                    .toList();
            return toPagedResult(resultPage, entries);
        });
    }

    @Override
    public PagedResult<VersionOverview> findVersions(Long configurationId, int page, int size, String sortBy) {
        return executeRead(() -> {
            Pageable pageable = PageRequest.of(page, size, parseSort(sortBy, DEFAULT_VERSION_SORT, VERSION_SORT_FIELDS));
            Page<ConfigurationVersionEntity> resultPage = configurationVersionJpaRepository.findByConfigurationId(configurationId, pageable);
            List<VersionOverview> versions = resultPage.getContent().stream()
                    .map(mapper::toVersionOverview)
                    .toList();
            return toPagedResult(resultPage, versions);
        });
    }

    @Override
    public Optional<ConfigurationVersion> findVersionById(Long configurationId, VersionId versionId) {
        return executeRead(() -> configurationVersionJpaRepository
                .findByConfigurationIdAndVersion(configurationId, versionId.getValue())
                .map(mapper::toDomain));
    }

    private VersionOverview findCurrentVersionOverview(Long configurationId) {
        return timelineEntryJpaRepository.findTopByConfigurationIdOrderByAppliedAtDescIdDesc(configurationId)
                .flatMap(latestTimeline -> {
                    VersionId latestVersionId = VersionId.of(latestTimeline.getVersion());
                    if (latestVersionId.isTombstone()) {
                        return Optional.empty();
                    }
                    return configurationVersionJpaRepository
                            .findByConfigurationIdAndVersion(configurationId, latestVersionId.getValue())
                            .map(mapper::toVersionOverview);
                })
                .orElse(null);
    }

    private <T> T executeRead(Supplier<T> action) {
        ClientDatabaseContextHolder.set(DatabaseConnection.READ);
        try {
            return readTransactionTemplate.execute(status -> action.get());
        } finally {
            ClientDatabaseContextHolder.clear();
        }
    }

    private static <T> PagedResult<T> toPagedResult(Page<?> page, List<T> content) {
        return new PagedResult<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }

    private static Sort parseSort(String sortBy, Sort defaultSort, Map<String, String> allowedFields) {
        if (sortBy == null || sortBy.isBlank()) {
            return defaultSort;
        }
        String trimmed = sortBy.trim();
        Sort.Direction direction = Sort.Direction.ASC;
        String fieldToken = trimmed;

        if (trimmed.contains(",")) {
            String[] parts = trimmed.split(",", 2);
            fieldToken = parts[0].trim();
            String dirToken = parts[1].trim();
            if ("desc".equalsIgnoreCase(dirToken)) {
                direction = Sort.Direction.DESC;
            }
        } else if (trimmed.startsWith("-")) {
            direction = Sort.Direction.DESC;
            fieldToken = trimmed.substring(1).trim();
        }

        String mappedField = allowedFields.get(fieldToken);
        if (mappedField == null) {
            return defaultSort;
        }
        return Sort.by(direction, mappedField);
    }
}
