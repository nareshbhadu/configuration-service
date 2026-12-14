package com.dev.configuration.adapter.out.persistence.mapper;

import com.dev.configuration.domain.comparison.Comparison;
import com.dev.configuration.domain.ComparisonType;
import com.dev.configuration.domain.comparison.CompositeComparison;
import com.dev.configuration.domain.comparison.ContextValueComparison;
import com.dev.configuration.domain.comparison.DummyComparison;
import com.dev.configuration.domain.comparison.NotComparison;
import com.dev.configuration.domain.comparison.SemVerComparison;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public class ComparisonJsonMapper {

    private final JsonMapper jsonMapper;

    public ComparisonJsonMapper(JsonMapper jsonMapper) {
        this.jsonMapper = Objects.requireNonNull(jsonMapper, "jsonMapper must not be null");
    }

    public String toJson(Comparison comparison) {
        Objects.requireNonNull(comparison, "comparison must not be null");
        return jsonMapper.writeValueAsString(toJsonNode(comparison));
    }

    public Comparison fromJson(String json) {
        Objects.requireNonNull(json, "comparison json must not be null");
        JsonNode root = jsonMapper.readTree(json);
        return fromJsonNode(root);
    }

    private ObjectNode toJsonNode(Comparison comparison) {
        ObjectNode node = jsonMapper.createObjectNode();
        switch (comparison) {
            case DummyComparison dummy -> {
                node.put("type", DummyComparison.TYPE);
                node.put("result", dummy.isResult());
            }
            case ContextValueComparison ctx -> {
                node.put("type", ContextValueComparison.TYPE);
                node.put("key", ctx.getKey());
                node.put("expected", ctx.getExpected());
            }
            case SemVerComparison semVer -> {
                node.put("type", SemVerComparison.TYPE);
                node.put("field", semVer.getField());
                node.put("expected", semVer.getExpected());
                node.put("comparator", semVer.getComparator().name());
            }
            case NotComparison not -> {
                node.put("type", NotComparison.TYPE);
                node.set("not", toJsonNode(not.getNot()));
            }
            case CompositeComparison composite -> {
                node.put("type", CompositeComparison.TYPE);
                node.put("and", composite.isAnd());
                ArrayNode children = jsonMapper.createArrayNode();
                for (Comparison child : composite.getComparisons()) {
                    children.add(toJsonNode(child));
                }
                node.set("comparisons", children);
            }
        }
        return node;
    }

    private Comparison fromJsonNode(JsonNode node) {
        if (node == null || !node.isObject()) {
            throw new IllegalArgumentException("Comparison JSON must be an object");
        }
        String type = requireString(node, "type");
        return switch (type) {
            case DummyComparison.TYPE -> new DummyComparison(requireField(node, "result").asBoolean());
            case ContextValueComparison.TYPE -> new ContextValueComparison(
                    requireString(node, "key"),
                    requireString(node, "expected")
            );
            case SemVerComparison.TYPE -> new SemVerComparison(
                    requireString(node, "field"),
                    requireString(node, "expected"),
                    ComparisonType.valueOf(requireString(node, "comparator"))
            );
            case NotComparison.TYPE -> new NotComparison(fromJsonNode(requireField(node, "not")));
            case CompositeComparison.TYPE -> {
                boolean and = requireField(node, "and").asBoolean();
                JsonNode childrenNode = requireField(node, "comparisons");
                if (!childrenNode.isArray()) {
                    throw new IllegalArgumentException("CompositeComparison 'comparisons' must be an array");
                }
                List<Comparison> children = new ArrayList<>(childrenNode.size());
                for (JsonNode child : childrenNode) {
                    children.add(fromJsonNode(child));
                }
                yield new CompositeComparison(children, and);
            }
            default -> throw new IllegalArgumentException("Unsupported comparison type: " + type);
        };
    }

    private static JsonNode requireField(JsonNode node, String fieldName) {
        JsonNode field = node.get(fieldName);
        if (field == null || field.isNull()) {
            throw new IllegalArgumentException("Missing required field '" + fieldName + "' in comparison JSON");
        }
        return field;
    }

    private static String requireString(JsonNode node, String fieldName) {
        return requireField(node, fieldName).asString();
    }
}
