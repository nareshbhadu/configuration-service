package com.dev.configuration.adapter.out.audit;

import com.dev.configuration.application.port.AuditPort;
import com.dev.configuration.domain.VersionId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class Slf4jAuditAdapter implements AuditPort {

    private static final Logger log = LoggerFactory.getLogger(Slf4jAuditAdapter.class);

    @Override
    public void recordPromotion(Long configurationId, VersionId versionId, String promoter, Instant when) {
        log.info(
                "audit.event=PROMOTE configurationId={} versionId={} promoter={} timestamp={}",
                configurationId,
                versionId.value(),
                promoter,
                when
        );
    }

    @Override
    public void recordCreation(Long configurationId, VersionId versionId, String creator, Instant when) {
        log.info(
                "audit.event=CREATE configurationId={} versionId={} creator={} timestamp={}",
                configurationId,
                versionId.value(),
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
