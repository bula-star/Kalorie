package com.example.kalorie

import org.junit.Assert.*
import org.junit.Test

class MassUnitTest {
    private val oz = MassUnit.OUNCE

    @Test fun targetsAndProgressUseSameUnit() {
        assertEquals("2,47 / 4,94 oz", oz.progressText(70.0, 140.0))
        assertEquals("70,0 / 140 g", MassUnit.GRAM.progressText(70.0, 140.0))
        assertEquals("2,65 oz", oz.format(75.0))
        assertEquals("8,82 oz", oz.format(250.0))
    }

    @Test fun goalsAcceptDecimalsWithoutRoundingUnchangedValues() {
        assertEquals(140.0, oz.parseGoal("4,94", 140.0)!!, 0.0)
        assertEquals(42.5242846875, oz.parseGoal("1.5", 140.0)!!, 1e-9)
        assertEquals(oz.parseGoal("1.5", 140.0), oz.parseGoal("1,5", 140.0))
        for (invalid in listOf("0", "-1", "NaN", "1.555", "4000", "")) {
            assertNull(oz.parseGoal(invalid, 140.0))
        }
    }

    @Test fun ounceLabelRoundTrip() {
        val label = requireNotNull(parseLabel(listOf("45", "0,2", "0.1", "0.5", "0,05"), oz))
        val portion = label.forGrams(oz.toGrams(2.0))
        assertEquals(90.0, portion.calories, 1e-9)
        assertEquals("0,40 oz", oz.format(portion.protein))
        assertEquals("0,20 oz", oz.format(portion.fat))
        assertEquals("1,00 oz", oz.format(portion.carbs))
        assertEquals("0,10 oz", oz.format(portion.fiber))
        assertNull(parseLabel(listOf("10", "1.1", "", "", ""), oz))
    }
}
