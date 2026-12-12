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
import com.dev.configuration.application.port.ConfigurationWriteRepository;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;
import java.util.function.Supplier;

@Repository
public class ConfigurationWriteRepositoryAdapter implements ConfigurationWriteRepository {

    private final ConfigurationJpaRepository configurationJpaRepository;
    private final ConfigurationVersionJpaRepository configurationVersionJpaRepository;
    private final TimelineEntryJpaRepository timelineEntryJpaRepository;
    private final ConfigurationPersistenceMapper mapper;
    private final TransactionTemplate writeTransactionTemplate;

    public ConfigurationWriteRepositoryAdapter(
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
        this.writeTransactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public Optional<Configuration> findByName(String name) {
        return executeWrite(() -> configurationJpaRepository.findByName(name).map(mapper::toDomain));
    }

    @Override
    public Configuration save(Configuration configuration) {
        return executeWrite(() -> {
            ConfigurationEntity entity;
            if (configuration.getId() != null) {
                entity = configurationJpaRepository.findById(configuration.getId())
                        .orElseGet(() -> new ConfigurationEntity(configuration.getName()));
                entity.setName(configuration.getName());
            } else {
                entity = new ConfigurationEntity(configuration.getName());
            }
            ConfigurationEntity saved = configurationJpaRepository.saveAndFlush(entity);
            return Configuration.reconstitute(
                    saved.getId(),
                    saved.getName(),
                    configuration.getVersions(),
                    configuration.getTimeline()
            );
        });
    }

    @Override
    public ConfigurationVersion saveVersion(ConfigurationVersion version) {
        return executeWrite(() -> {
            ConfigurationEntity configRef = configurationJpaRepository.getReferenceById(version.configurationId());
            ConfigurationVersionEntity entity = mapper.toEntity(version, configRef);
            ConfigurationVersionEntity saved = configurationVersionJpaRepository.saveAndFlush(entity);
            return mapper.toDomain(saved);
        });
    }

    @Override
    public TimelineEntry saveTimelineEntry(TimelineEntry entry) {
        return executeWrite(() -> {
            ConfigurationEntity configRef = configurationJpaRepository.getReferenceById(entry.configurationId());
            TimelineEntryEntity entity = mapper.toEntity(entry, configRef);
            TimelineEntryEntity saved = timelineEntryJpaRepository.saveAndFlush(entity);
            return mapper.toDomain(saved);
        });
    }

    @Override
    public Optional<TimelineEntry> findLatestTimelineEntry(Long configurationId) {
        return executeWrite(() -> timelineEntryJpaRepository
                .findTopByConfigurationIdOrderByAppliedAtDescIdDesc(configurationId)
                .map(mapper::toDomain));
    }

    @Override
    public Optional<ConfigurationVersion> findVersionByConfigurationIdAndVersionId(
            Long configurationId,
            VersionId versionId
    ) {
        return executeWrite(() -> configurationVersionJpaRepository
                .findByConfigurationIdAndVersion(configurationId, versionId.value())
                .map(mapper::toDomain));
    }

    private <T> T executeWrite(Supplier<T> action) {
        ClientDatabaseContextHolder.set(DatabaseConnection.WRITE);
        try {
            return writeTransactionTemplate.execute(status -> action.get());
        } finally {
            ClientDatabaseContextHolder.clear();
        }
    }
}
