package com.dev.configuration.adapter.out.persistence.jpa;

import com.dev.configuration.adapter.out.persistence.entity.TimelineEntryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TimelineEntryJpaRepository extends JpaRepository<TimelineEntryEntity, Long> {

    Optional<TimelineEntryEntity> findTopByConfigurationIdOrderByAppliedAtDescIdDesc(Long configurationId);

    Page<TimelineEntryEntity> findByConfigurationId(Long configurationId, Pageable pageable);
}
