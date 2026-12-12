package com.dev.configuration.application.port;

import com.dev.configuration.domain.VersionId;

import java.time.Instant;

public interface AuditPort {

    void recordPromotion(Long configurationId, VersionId versionId, String promoter, Instant when);

    void recordCreation(Long configurationId, VersionId versionId, String creator, Instant when);

    void recordDeletion(Long configurationId, String actor, Instant when);
}
