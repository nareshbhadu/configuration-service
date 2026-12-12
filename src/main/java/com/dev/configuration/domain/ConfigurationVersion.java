package com.dev.configuration.domain;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record ConfigurationVersion(
        Long id,
        VersionId versionId,
        Long configurationId,
        String creator,
        String description,
        Instant createdAt,
        List<ConfigurationVersionField> fields
) {

    public ConfigurationVersion {
        Objects.requireNonNull(versionId, "versionId must not be null");
        Objects.requireNonNull(creator, "creator must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");

        List<ConfigurationVersionField> sortedFields = fields == null
                ? List.of()
                : fields.stream()
                        .map(field -> Objects.requireNonNull(field, "field must not be null"))
                        .sorted(Comparator.comparing(field -> field.path().dottedKey()))
                        .toList();

        validateUniqueFieldPaths(sortedFields);
        validateContiguousArrayIndexes(sortedFields);

        fields = sortedFields;
    }

    public static ConfigurationVersion create(
            VersionId versionId,
            Long configurationId,
            String creator,
            String description,
            Instant createdAt,
            List<ConfigurationVersionField> fields
    ) {
        return new ConfigurationVersion(null, versionId, configurationId, creator, description, createdAt, fields);
    }

    public JsonNode evaluate(RequestContext context) {
        ObjectNode root = JsonNodeFactory.instance.objectNode();
        for (ConfigurationVersionField field : fields) {
            ObjectNode current = root;
            List<FieldPathSegment> segments = field.path().segments();
            for (int i = 0; i < segments.size() - 1; i++) {
                FieldPathSegment segment = segments.get(i);
                if (segment.isArrayExpression()) {
                    String key = segment.arrayKey();
                    int index = segment.arrayIndex();
                    ArrayNode array = getOrCreateArray(current, key);
                    fillArrayUntilPosition(index, array);
                    if (array.path(index).isNull() || !array.path(index).isObject()) {
                        array.set(index, JsonNodeFactory.instance.objectNode());
                    }
                    current = (ObjectNode) array.get(index);
                } else {
                    String key = segment.value();
                    JsonNode child = current.get(key);
                    if (child == null || !child.isObject()) {
                        child = current.putObject(key);
                    }
                    current = (ObjectNode) child;
                }
            }

            FieldPathSegment lastSegment = segments.get(segments.size() - 1);
            JsonNode evaluatedValue = field.evaluate(context);
            if (lastSegment.isArrayExpression()) {
                String key = lastSegment.arrayKey();
                int index = lastSegment.arrayIndex();
                ArrayNode array = getOrCreateArray(current, key);
                fillArrayUntilPosition(index, array);
                array.set(index, evaluatedValue);
            } else {
                current.set(lastSegment.value(), evaluatedValue);
            }
        }
        return root;
    }

    private static void validateUniqueFieldPaths(List<ConfigurationVersionField> fields) {
        Set<List<String>> seenPaths = new HashSet<>();
        for (ConfigurationVersionField field : fields) {
            if (!seenPaths.add(field.path().rawValues())) {
                throw new DuplicateFieldPathException("Duplicate field path: " + field.path().dottedKey());
            }
        }
    }

    private static void validateContiguousArrayIndexes(List<ConfigurationVersionField> fields) {
        Map<String, Set<Integer>> indexesByPrefix = new HashMap<>();
        for (ConfigurationVersionField field : fields) {
            List<FieldPathSegment> segments = field.path().segments();
            for (int i = 0; i < segments.size(); i++) {
                FieldPathSegment segment = segments.get(i);
                if (segment.isArrayExpression()) {
                    String prefix = extractPrefix(segments, i, segment.arrayKey());
                    indexesByPrefix
                            .computeIfAbsent(prefix, ignored -> new HashSet<>())
                            .add(segment.arrayIndex());
                }
            }
        }

        for (Map.Entry<String, Set<Integer>> entry : indexesByPrefix.entrySet()) {
            Set<Integer> indexes = entry.getValue();
            int maxIndex = indexes.stream().max(Integer::compareTo).orElse(0);
            if (indexes.size() <= maxIndex) {
                throw new IllegalArgumentException("Missing array indexes for path: " + entry.getKey());
            }
        }
    }

    private static String extractPrefix(List<FieldPathSegment> segments, int index, String arrayKey) {
        if (index == 0) {
            return arrayKey;
        }
        String parentPrefix = segments.subList(0, index).stream()
                .map(FieldPathSegment::value)
                .collect(Collectors.joining("."));
        return parentPrefix + "." + arrayKey;
    }

    private static ArrayNode getOrCreateArray(ObjectNode current, String key) {
        JsonNode existing = current.get(key);
        if (existing != null && existing.isArray()) {
            return (ArrayNode) existing;
        }
        return current.putArray(key);
    }

    private static void fillArrayUntilPosition(int index, ArrayNode array) {
        while (array.size() <= index) {
            array.addNull();
        }
    }
}
