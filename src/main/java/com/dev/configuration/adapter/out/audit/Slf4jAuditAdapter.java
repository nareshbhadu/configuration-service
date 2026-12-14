package com.dev.configuration.adapter.out.audit;

import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.domain.VersionId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
public class Slf4jAuditAdapter implements AuditPort {

    @Override
    public void recordPromotion(Long configurationId, VersionId versionId, String promoter, Instant when) {
        log.info(
                "audit.event=PROMOTE configurationId={} versionId={} promoter={} timestamp={}",
                configurationId,
                versionId.getValue(),
                promoter,
                when
        );
    }

    @Override
    public void recordCreation(Long configurationId, VersionId versionId, String creator, Instant when) {
        log.info(
                "audit.event=CREATE configurationId={} versionId={} creator={} timestamp={}",
                configurationId,
                versionId.getValue(),
                creator,
                when
        );
    }

    @Override
    public void recordDeletion(Long configurationId, String actor, Instant when) {
        log.info(
                "audit.event=DELETE configurationId={} actor={} timestamp={}",
                configurationId,
                actor,
                when
        );
    }
}
