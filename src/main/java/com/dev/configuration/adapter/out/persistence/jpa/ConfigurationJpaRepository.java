package com.dev.configuration.adapter.out.persistence.jpa;

import com.dev.configuration.adapter.out.persistence.entity.ConfigurationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConfigurationJpaRepository extends JpaRepository<ConfigurationEntity, Long> {

    Optional<ConfigurationEntity> findByName(String name);
}
