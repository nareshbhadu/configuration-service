package com.dev.configuration.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FieldPathTest {

    @Test
    void segmentParsesArrayExpressions() {
        FieldPathSegment arraySegment = new FieldPathSegment(0, "items[0]");
        assertTrue(arraySegment.isArrayExpression());
        assertEquals("items", arraySegment.arrayKey());
        assertEquals(0, arraySegment.arrayIndex());

        FieldPathSegment multiDigit = new FieldPathSegment(1, "banners[12]");
        assertTrue(multiDigit.isArrayExpression());
        assertEquals("banners", multiDigit.arrayKey());
        assertEquals(12, multiDigit.arrayIndex());
    }

    @Test
    void segmentRejectsNonArrayForArrayAccessors() {
        FieldPathSegment plain = new FieldPathSegment(0, "feature");
        assertFalse(plain.isArrayExpression());
        assertThrows(IllegalArgumentException.class, plain::arrayKey);
        assertThrows(IllegalArgumentException.class, plain::arrayIndex);

        FieldPathSegment negative = new FieldPathSegment(0, "items[-1]");
        assertFalse(negative.isArrayExpression());
    }

    @Test
    void segmentAndFieldPathValidateNonEmptyAndSortByOrder() {
        assertThrows(IllegalArgumentException.class, () -> new FieldPathSegment(-1, "a"));
        assertThrows(IllegalArgumentException.class, () -> new FieldPathSegment(0, "   "));
        assertThrows(IllegalArgumentException.class, () -> FieldPath.of(List.of()));

        FieldPath outOfOrder = new FieldPath(List.of(
                new FieldPathSegment(2, "enabled"),
                new FieldPathSegment(0, "features"),
                new FieldPathSegment(1, "items[0]")
        ));
        assertEquals(List.of("features", "items[0]", "enabled"), outOfOrder.rawValues());
        assertEquals("features.items[0].enabled", outOfOrder.dottedKey());
    }
}
