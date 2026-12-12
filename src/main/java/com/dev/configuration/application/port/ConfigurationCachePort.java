package com.dev.configuration.application.port;

import com.dev.configuration.domain.ConfigurationVersion;

import java.util.Optional;

public interface ConfigurationCachePort {

    Optional<ConfigurationVersion> getCurrentVersion(String name);

    void refresh(String name);

    void evict(String name);

    void evictAll();
}
