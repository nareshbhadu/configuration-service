package com.dev.configuration.adapter.out.persistence.mapper;

import com.dev.configuration.adapter.out.persistence.entity.ConfigurationEntity;
import com.dev.configuration.adapter.out.persistence.entity.ConfigurationVersionEntity;
import com.dev.configuration.adapter.out.persistence.entity.ConfigurationVersionFieldEntity;
import com.dev.configuration.adapter.out.persistence.entity.ConfigurationVersionRuleEntity;
import com.dev.configuration.adapter.out.persistence.entity.FieldPathSegmentEntity;
import com.dev.configuration.adapter.out.persistence.entity.TimelineEntryEntity;
import com.dev.configuration.application.query.VersionOverview;
import com.dev.configuration.domain.Configuration;
import com.dev.configuration.domain.ConfigurationVersion;
import com.dev.configuration.domain.ConfigurationVersionField;
import com.dev.configuration.domain.ConfigurationVersionRule;
import com.dev.configuration.domain.FieldPath;
import com.dev.configuration.domain.FieldPathSegment;
import com.dev.configuration.domain.TimelineEntry;
import com.dev.configuration.domain.VersionId;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Component
public class ConfigurationPersistenceMapper {

    private final ComparisonJsonMapper comparisonJsonMapper;

    public ConfigurationPersistenceMapper(ComparisonJsonMapper comparisonJsonMapper) {
        this.comparisonJsonMapper = Objects.requireNonNull(comparisonJsonMapper, "comparisonJsonMapper must not be null");
    }

    public Configuration toDomain(ConfigurationEntity entity) {
        return Configuration.reconstitute(entity.getId(), entity.getName(), List.of(), List.of());
    }

    public ConfigurationVersion toDomain(ConfigurationVersionEntity entity) {
        List<ConfigurationVersionField> fields = entity.getFields().stream()
                .map(this::toDomain)
                .toList();
        return new ConfigurationVersion(
                entity.getId(),
                VersionId.of(entity.getVersion()),
                entity.getConfiguration().getId(),
                entity.getCreator(),
                entity.getDescription(),
                entity.getCreatedAt(),
                fields
        );
    }

    public ConfigurationVersionField toDomain(ConfigurationVersionFieldEntity entity) {
        List<FieldPathSegment> segments = entity.getPathSegments().stream()
                .sorted(Comparator.comparingInt(FieldPathSegmentEntity::getPathOrder))
                .map(s -> new FieldPathSegment(s.getPathOrder(), s.getValue()))
                .toList();
        List<ConfigurationVersionRule> rules = entity.getRules().stream()
                .sorted(Comparator.comparingInt(ConfigurationVersionRuleEntity::getRuleOrder))
                .map(this::toDomain)
                .toList();
        return new ConfigurationVersionField(entity.getId(), new FieldPath(segments), rules);
    }

    public ConfigurationVersionRule toDomain(ConfigurationVersionRuleEntity entity) {
        return new ConfigurationVersionRule(
                entity.getId(),
                entity.getRuleOrder(),
                comparisonJsonMapper.fromJson(entity.getComparisonJson()),
                entity.getValue()
        );
    }

    public TimelineEntry toDomain(TimelineEntryEntity entity) {
        return new TimelineEntry(
                entity.getId(),
                entity.getConfiguration().getId(),
                entity.getAppliedAt(),
                entity.getPromoter(),
                VersionId.of(entity.getVersion())
        );
    }

    public VersionOverview toVersionOverview(ConfigurationVersionEntity entity) {
        return new VersionOverview(
                VersionId.of(entity.getVersion()),
                entity.getDescription(),
                entity.getCreator(),
                entity.getCreatedAt()
        );
    }

    public ConfigurationVersionEntity toEntity(ConfigurationVersion version, ConfigurationEntity configurationRef) {
        ConfigurationVersionEntity entity = new ConfigurationVersionEntity();
        entity.setId(version.id());
        entity.setVersion(version.versionId().value());
        entity.setConfiguration(configurationRef);
        entity.setCreator(version.creator());
        entity.setDescription(version.description());
        entity.setCreatedAt(version.createdAt());

        for (ConfigurationVersionField field : version.fields()) {
            ConfigurationVersionFieldEntity fieldEntity = new ConfigurationVersionFieldEntity();
            fieldEntity.setId(field.id());

            for (FieldPathSegment segment : field.path().segments()) {
                fieldEntity.addPathSegment(new FieldPathSegmentEntity(segment.order(), segment.value()));
            }
            for (ConfigurationVersionRule rule : field.rules()) {
                ConfigurationVersionRuleEntity ruleEntity = new ConfigurationVersionRuleEntity();
                ruleEntity.setId(rule.id());
                ruleEntity.setRuleOrder(rule.ruleOrder());
                ruleEntity.setValue(rule.rawJsonValue());
                ruleEntity.setComparisonJson(comparisonJsonMapper.toJson(rule.comparison()));
                fieldEntity.addRule(ruleEntity);
            }
            entity.addField(fieldEntity);
        }
        return entity;
    }

    public TimelineEntryEntity toEntity(TimelineEntry entry, ConfigurationEntity configurationRef) {
        TimelineEntryEntity entity = new TimelineEntryEntity();
        entity.setId(entry.id());
        entity.setConfiguration(configurationRef);
        entity.setAppliedAt(entry.appliedAt());
        entity.setPromoter(entry.promoter());
        entity.setVersion(entry.versionId().value());
        return entity;
    }
}
