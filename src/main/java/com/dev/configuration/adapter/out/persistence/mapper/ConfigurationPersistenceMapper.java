package com.dev.configuration.adapter.out.persistence.mapper;

import com.dev.configuration.adapter.out.persistence.entity.ConfigurationEntity;
import com.dev.configuration.adapter.out.persistence.entity.ConfigurationVersionEntity;
import com.dev.configuration.adapter.out.persistence.entity.ConfigurationVersionFieldEntity;
import com.dev.configuration.adapter.out.persistence.entity.ConfigurationVersionRuleEntity;
import com.dev.configuration.adapter.out.persistence.entity.FieldPathSegmentEntity;
import com.dev.configuration.adapter.out.persistence.entity.TimelineEntryEntity;
import com.dev.configuration.application.model.VersionOverview;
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
        entity.setId(version.getId());
        entity.setVersion(version.getVersionId().getValue());
        entity.setConfiguration(configurationRef);
        entity.setCreator(version.getCreator());
        entity.setDescription(version.getDescription());
        entity.setCreatedAt(version.getCreatedAt());

        for (ConfigurationVersionField field : version.getFields()) {
            ConfigurationVersionFieldEntity fieldEntity = new ConfigurationVersionFieldEntity();
            fieldEntity.setId(field.getId());

            for (FieldPathSegment segment : field.getPath().getSegments()) {
                fieldEntity.addPathSegment(new FieldPathSegmentEntity(segment.getOrder(), segment.getValue()));
            }
            for (ConfigurationVersionRule rule : field.getRules()) {
                ConfigurationVersionRuleEntity ruleEntity = new ConfigurationVersionRuleEntity();
                ruleEntity.setId(rule.getId());
                ruleEntity.setRuleOrder(rule.getRuleOrder());
                ruleEntity.setValue(rule.getRawJsonValue());
                ruleEntity.setComparisonJson(comparisonJsonMapper.toJson(rule.getComparison()));
                fieldEntity.addRule(ruleEntity);
            }
            entity.addField(fieldEntity);
        }
        return entity;
    }

    public TimelineEntryEntity toEntity(TimelineEntry entry, ConfigurationEntity configurationRef) {
        TimelineEntryEntity entity = new TimelineEntryEntity();
        entity.setId(entry.getId());
        entity.setConfiguration(configurationRef);
        entity.setAppliedAt(entry.getAppliedAt());
        entity.setPromoter(entry.getPromoter());
        entity.setVersion(entry.getVersionId().getValue());
        return entity;
    }
}
