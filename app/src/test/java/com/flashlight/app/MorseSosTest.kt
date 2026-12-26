package com.flashlight.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseSosTest {

    @Test
    fun sequenceHasNineOnPulsesForSos() {
        val onPulses = MorseSos.sequence.filter { it.isTorchOn }
        assertEquals(9, onPulses.size)
    }

    @Test
    fun pulseDurationsMatchStandardSosPattern() {
        val onDurations = MorseSos.sequence.filter { it.isTorchOn }.map { it.durationMs }
        val expected = listOf(
            // S: 3 dots
            MorseSos.DOT_MS, MorseSos.DOT_MS, MorseSos.DOT_MS,
            // O: 3 dashes
            MorseSos.DASH_MS, MorseSos.DASH_MS, MorseSos.DASH_MS,
            // S: 3 dots
            MorseSos.DOT_MS, MorseSos.DOT_MS, MorseSos.DOT_MS
        )
        assertEquals(expected, onDurations)
    }

    @Test
    fun stepsAlternateBetweenOnAndOffAndEndWithWordGap() {
        MorseSos.sequence.forEachIndexed { index, step ->
            if (index % 2 == 0) {
                assertTrue("Expected torch ON at step $index", step.isTorchOn)
            } else {
                assertFalse("Expected torch OFF at step $index", step.isTorchOn)
            }
        }
        val last = MorseSos.sequence.last()
        assertFalse(last.isTorchOn)
        assertEquals(MorseSos.WORD_GAP_MS, last.durationMs)
    }

    @Test
    fun symbolIndicesCoverZeroToEight() {
        val indices = MorseSos.sequence.filter { it.isTorchOn }.map { it.symbolIndex }
        assertEquals((0..8).toList(), indices)
    }
}
