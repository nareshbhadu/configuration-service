package com.dev.configuration.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public record RequestContext(Map<String, String> values) {

    public RequestContext {
        values = values == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public static RequestContext empty() {
        return new RequestContext(Map.of());
    }

    public static RequestContext of(Map<String, String> values) {
        return new RequestContext(values);
    }

    public Optional<String> get(String key) {
        return Optional.ofNullable(values.get(key));
    }

    public boolean containsKey(String key) {
        return values.containsKey(key);
    }
}
