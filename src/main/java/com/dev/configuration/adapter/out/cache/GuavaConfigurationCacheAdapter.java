package com.dev.configuration.adapter.out.cache;

import com.dev.configuration.application.port.ConfigurationCachePort;
import com.dev.configuration.application.port.ConfigurationReadRepository;
import com.dev.configuration.domain.ConfigurationVersion;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component
public class GuavaConfigurationCacheAdapter implements ConfigurationCachePort {

    private final LoadingCache<String, Optional<ConfigurationVersion>> cache;

    public GuavaConfigurationCacheAdapter(
            ConfigurationReadRepository readRepository,
            @Value("${app.cache.spec:maximumSize=5000,expireAfterWrite=2m}") String cacheSpec
    ) {
        Objects.requireNonNull(readRepository, "readRepository must not be null");
        this.cache = CacheBuilder.from(cacheSpec)
                .build(CacheLoader.from(readRepository::findCurrentVersionByName));
    }

    @Override
    public Optional<ConfigurationVersion> getCurrentVersion(String name) {
        Objects.requireNonNull(name, "name must not be null");
        return cache.getUnchecked(name);
    }

    @Override
    public void refresh(String name) {
        Objects.requireNonNull(name, "name must not be null");
        cache.refresh(name);
    }

    @Override
    public void evict(String name) {
        Objects.requireNonNull(name, "name must not be null");
        cache.invalidate(name);
    }

    @Override
    public void evictAll() {
        cache.invalidateAll();
    }
}
