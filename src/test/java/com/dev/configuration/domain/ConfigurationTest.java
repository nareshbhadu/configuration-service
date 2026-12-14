package com.dev.configuration.domain;

import com.dev.configuration.domain.exception.ConfigurationAlreadyDeletedException;
import com.dev.configuration.domain.exception.InvalidVersionException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigurationTest {

    private static final Instant T1 = Instant.parse("2026-12-12T10:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-12T11:00:00Z");
    private static final Instant T3 = Instant.parse("2026-12-12T12:00:00Z");

    @Test
    void newConfigurationHasEmptyCurrentVersion() {
        Configuration config = Configuration.create("payments");

        assertEquals("payments", config.getName());
        assertTrue(config.currentVersionId().isEmpty());
        assertFalse(config.isTombstoned());
    }

    @Test
    void addVersionAndPromoteUpdatesCurrentVersion() {
        Configuration config = Configuration.reconstitute(10L, "payments", List.of(), List.of());
        ConfigurationVersion v1 = ConfigurationVersion.create(VersionId.of("v1"), 10L, "alice", "init", T1, List.of());
        ConfigurationVersion v2 = ConfigurationVersion.create(VersionId.of("v2"), 10L, "bob", "next", T2, List.of());

        config.addVersion(v1);
        config.addVersion(v2);

        TimelineEntry entry1 = config.promote(VersionId.of("v1"), "alice", T1);
        assertEquals(10L, entry1.getConfigurationId());
        assertEquals(VersionId.of("v1"), entry1.getVersionId());
        assertEquals(Optional.of(VersionId.of("v1")), config.currentVersionId());

        TimelineEntry entry2 = config.promote(VersionId.of("v2"), "bob", T2);
        assertEquals(VersionId.of("v2"), entry2.getVersionId());
        assertEquals(Optional.of(VersionId.of("v2")), config.currentVersionId());
    }

    @Test
    void promoteRejectsNonExistentOrTombstoneVersion() {
        Configuration config = Configuration.create("payments");

        assertThrows(InvalidVersionException.class, () -> config.promote(VersionId.of("missing"), "alice", T1));
        assertThrows(InvalidVersionException.class, () -> config.promote(VersionId.TOMBSTONE, "alice", T1));
    }

    @Test
    void addVersionRejectsDuplicateOrTombstoneVersion() {
        Configuration config = Configuration.create("payments");
        ConfigurationVersion v1 = ConfigurationVersion.create(VersionId.of("v1"), null, "alice", "init", T1, List.of());
        config.addVersion(v1);

        assertThrows(InvalidVersionException.class, () -> config.addVersion(v1));

        ConfigurationVersion tombstoneVersion = ConfigurationVersion.create(
                VersionId.TOMBSTONE, null, "alice", "bad", T1, List.of()
        );
        assertThrows(InvalidVersionException.class, () -> config.addVersion(tombstoneVersion));
    }

    @Test
    void tombstoneClearsCurrentVersionAndRejectsDoubleTombstoneUntilRepromoted() {
        Configuration config = Configuration.reconstitute(42L, "checkout", List.of(), List.of());
        ConfigurationVersion v1 = ConfigurationVersion.create(VersionId.of("v1"), 42L, "alice", "init", T1, List.of());
        config.addVersion(v1);
        config.promote(VersionId.of("v1"), "alice", T1);

        TimelineEntry tombstone = config.tombstone("ops", T2);
        assertEquals(VersionId.TOMBSTONE, tombstone.getVersionId());
        assertEquals("ops", tombstone.getPromoter());
        assertTrue(config.isTombstoned());
        assertTrue(config.currentVersionId().isEmpty());

        assertThrows(ConfigurationAlreadyDeletedException.class, () -> config.tombstone("ops", T3));

        // Re-promoting a valid version after tombstone reactivates the configuration
        config.promote(VersionId.of("v1"), "alice", T3);
        assertFalse(config.isTombstoned());
        assertEquals(Optional.of(VersionId.of("v1")), config.currentVersionId());
    }
}
