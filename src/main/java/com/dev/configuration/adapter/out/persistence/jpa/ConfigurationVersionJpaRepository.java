package com.dev.configuration.adapter.out.persistence.jpa;

import com.dev.configuration.adapter.out.persistence.entity.ConfigurationVersionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConfigurationVersionJpaRepository extends JpaRepository<ConfigurationVersionEntity, Long> {

    Optional<ConfigurationVersionEntity> findByConfigurationIdAndVersion(Long configurationId, String version);

    Page<ConfigurationVersionEntity> findByConfigurationId(Long configurationId, Pageable pageable);
}
