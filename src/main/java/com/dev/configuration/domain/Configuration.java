package com.dev.configuration.domain;

import com.dev.configuration.domain.exception.ConfigurationAlreadyDeletedException;
import com.dev.configuration.domain.exception.InvalidVersionException;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Data
public class Configuration {

    private final Long id;
    private final String name;
    @Getter(AccessLevel.NONE)
    private final List<ConfigurationVersion> versions;
    @Getter(AccessLevel.NONE)
    private final List<TimelineEntry> timeline;

    private Configuration(
            Long id,
            String name,
            List<ConfigurationVersion> versions,
            List<TimelineEntry> timeline
    ) {
        Objects.requireNonNull(name, "name must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.id = id;
        this.name = name;
        this.versions = versions == null ? new ArrayList<>() : new ArrayList<>(versions);
        this.timeline = timeline == null ? new ArrayList<>() : new ArrayList<>(timeline);
    }

    public static Configuration create(String name) {
        return new Configuration(null, name, List.of(), List.of());
    }

    public static Configuration reconstitute(
            Long id,
            String name,
            List<ConfigurationVersion> versions,
            List<TimelineEntry> timeline
    ) {
        return new Configuration(id, name, versions, timeline);
    }

    public List<ConfigurationVersion> getVersions() {
        return Collections.unmodifiableList(versions);
    }

    public List<TimelineEntry> getTimeline() {
        return Collections.unmodifiableList(timeline);
    }

    public void addVersion(ConfigurationVersion version) {
        Objects.requireNonNull(version, "version must not be null");
        if (version.getVersionId().isTombstone()) {
            throw new InvalidVersionException("Cannot add tombstone as a configuration version");
        }
        boolean exists = versions.stream()
                .anyMatch(existing -> existing.getVersionId().equals(version.getVersionId()));
        if (exists) {
            throw new InvalidVersionException("Version already exists: " + version.getVersionId().getValue());
        }
        versions.add(version);
    }

    public TimelineEntry promote(VersionId versionId, String promoter, Instant appliedAt) {
        Objects.requireNonNull(versionId, "versionId must not be null");
        Objects.requireNonNull(promoter, "promoter must not be null");
        Objects.requireNonNull(appliedAt, "appliedAt must not be null");
        if (promoter.isBlank()) {
            throw new IllegalArgumentException("promoter must not be blank");
        }
        if (versionId.isTombstone()) {
            throw new InvalidVersionException("Cannot promote tombstone version; use tombstone() instead");
        }
        boolean exists = versions.stream()
                .anyMatch(version -> version.getVersionId().equals(versionId));
        if (!exists) {
            throw new InvalidVersionException("Version does not exist: " + versionId.getValue());
        }
        TimelineEntry entry = TimelineEntry.create(this.id, appliedAt, promoter, versionId);
        timeline.add(entry);
        return entry;
    }

    public TimelineEntry tombstone(String actor, Instant appliedAt) {
        Objects.requireNonNull(actor, "actor must not be null");
        Objects.requireNonNull(appliedAt, "appliedAt must not be null");
        if (actor.isBlank()) {
            throw new IllegalArgumentException("actor must not be blank");
        }
        if (isTombstoned()) {
            throw new ConfigurationAlreadyDeletedException("Configuration is already tombstoned: " + name);
        }
        TimelineEntry entry = TimelineEntry.create(this.id, appliedAt, actor, VersionId.TOMBSTONE);
        timeline.add(entry);
        return entry;
    }

    public Optional<VersionId> currentVersionId() {
        return latestTimelineEntry()
                .map(TimelineEntry::getVersionId)
                .filter(versionId -> !versionId.isTombstone());
    }

    public boolean isTombstoned() {
        return latestTimelineEntry()
                .map(entry -> entry.getVersionId().isTombstone())
                .orElse(false);
    }

    private Optional<TimelineEntry> latestTimelineEntry() {
        if (timeline.isEmpty()) {
            return Optional.empty();
        }
        TimelineEntry latest = timeline.getFirst();
        for (int i = 1; i < timeline.size(); i++) {
            TimelineEntry candidate = timeline.get(i);
            if (!candidate.getAppliedAt().isBefore(latest.getAppliedAt())) {
                latest = candidate;
            }
        }
        return Optional.of(latest);
    }
}
