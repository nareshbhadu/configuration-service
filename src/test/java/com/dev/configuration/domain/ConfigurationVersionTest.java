package com.dev.configuration.domain;

import com.dev.configuration.domain.comparison.ContextValueComparison;
import com.dev.configuration.domain.comparison.DummyComparison;
import com.dev.configuration.domain.comparison.SemVerComparison;
import com.dev.configuration.domain.exception.DuplicateFieldPathException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.NullNode;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigurationVersionTest {

    private static final Instant NOW = Instant.parse("2026-12-12T10:00:00Z");

    @Test
    void fieldEvaluatesRulesInAscendingOrderAndFallsBackToNull() {
        ConfigurationVersionField field = ConfigurationVersionField.create(
                FieldPath.of(List.of("timeout")),
                List.of(
                        ConfigurationVersionRule.create(2, DummyComparison.alwaysTrue(), "5000"),
                        ConfigurationVersionRule.create(0, ContextValueComparison.equalsTo("env", "prod"), "1000"),
                        ConfigurationVersionRule.create(1, ContextValueComparison.equalsTo("env", "staging"), "2500")
                )
        );

        assertEquals(1000, field.evaluate(RequestContext.of(Map.of("env", "prod"))).asInt());
        assertEquals(2500, field.evaluate(RequestContext.of(Map.of("env", "staging"))).asInt());
        assertEquals(5000, field.evaluate(RequestContext.of(Map.of("env", "dev"))).asInt());

        ConfigurationVersionField noFallback = ConfigurationVersionField.create(
                FieldPath.of(List.of("opt")),
                List.of(ConfigurationVersionRule.create(0, ContextValueComparison.equalsTo("env", "prod"), "\"yes\""))
        );
        assertEquals(NullNode.getInstance(), noFallback.evaluate(RequestContext.empty()));
    }

    @Test
    void fieldRejectsDuplicateRuleOrders() {
        assertThrows(IllegalArgumentException.class, () -> ConfigurationVersionField.create(
                FieldPath.of(List.of("flag")),
                List.of(
                        ConfigurationVersionRule.create(1, DummyComparison.alwaysTrue(), "true"),
                        ConfigurationVersionRule.create(1, DummyComparison.alwaysFalse(), "false")
                )
        ));
    }

    @Test
    void versionSortsFieldsByDottedKey() {
        ConfigurationVersion version = ConfigurationVersion.create(
                VersionId.of("v1"),
                1L,
                "alice",
                "desc",
                NOW,
                List.of(
                        ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("z", "key")), "1"),
                        ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("a", "key")), "2")
                )
        );

        assertEquals("a.key", version.getFields().get(0).getPath().dottedKey());
        assertEquals("z.key", version.getFields().get(1).getPath().dottedKey());
    }

    @Test
    void versionRejectsDuplicateFieldPaths() {
        List<ConfigurationVersionField> duplicateFields = List.of(
                ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("a", "b")), "1"),
                ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("a", "b")), "2")
        );

        assertThrows(DuplicateFieldPathException.class, () -> ConfigurationVersion.create(
                VersionId.of("v1"), 1L, "alice", "desc", NOW, duplicateFields
        ));
    }

    @Test
    void versionRejectsNonContiguousArrayIndexes() {
        // Gap: 0 and 2 without 1
        List<ConfigurationVersionField> withGap = List.of(
                ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("items[0]")), "\"a\""),
                ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("items[2]")), "\"c\"")
        );
        assertThrows(IllegalArgumentException.class, () -> ConfigurationVersion.create(
                VersionId.of("v1"), 1L, "alice", "desc", NOW, withGap
        ));

        // Starts at 1 instead of 0
        List<ConfigurationVersionField> missingZero = List.of(
                ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("nested", "items[1]", "name")), "\"x\"")
        );
        assertThrows(IllegalArgumentException.class, () -> ConfigurationVersion.create(
                VersionId.of("v1"), 1L, "alice", "desc", NOW, missingZero
        ));
    }

    @Test
    void evaluateAssemblesNestedObjectsArraysAndNullFallbacks() {
        ConfigurationVersion version = ConfigurationVersion.create(
                VersionId.of("v1"),
                1L,
                "alice",
                "complex config",
                NOW,
                List.of(
                        ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("feature", "enabled")), "true"),
                        ConfigurationVersionField.create(
                                FieldPath.of(List.of("feature", "betaBanner")),
                                List.of(ConfigurationVersionRule.create(
                                        0,
                                        SemVerComparison.greaterThan("appVersion", "2.0"),
                                        "\"Welcome\""
                                ))
                        ),
                        ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("tags[0]")), "\"alpha\""),
                        ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("tags[1]")), "\"beta\""),
                        ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("items[0]", "name")), "\"first\""),
                        ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("items[0]", "nested[0]", "score")), "10"),
                        ConfigurationVersionField.createWithDummyValue(FieldPath.of(List.of("items[1]", "name")), "\"second\"")
                )
        );

        JsonNode result = version.evaluate(RequestContext.of(Map.of("appVersion", "1.5")));

        assertTrue(result.path("feature").path("enabled").asBoolean());
        assertTrue(result.path("feature").path("betaBanner").isNull());
        assertEquals("alpha", result.path("tags").get(0).asString());
        assertEquals("beta", result.path("tags").get(1).asString());
        assertEquals("first", result.path("items").get(0).path("name").asString());
        assertEquals(10, result.path("items").get(0).path("nested").get(0).path("score").asInt());
        assertEquals("second", result.path("items").get(1).path("name").asString());

        JsonNode resultV2 = version.evaluate(RequestContext.of(Map.of("appVersion", "2.1")));
        assertEquals("Welcome", resultV2.path("feature").path("betaBanner").asString());
    }
}
