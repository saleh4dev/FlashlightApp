package com.flashlight.app

/**
 * International Morse code timing steps for the SOS distress signal (`... --- ...`).
 */
data class MorseStep(
    val isTorchOn: Boolean,
    val durationMs: Long,
    val symbolIndex: Int // 0..8 matching the 9 pulses in S-O-S
)

object MorseSos {
    const val UNIT_MS: Long = 200L
    const val DOT_MS: Long = UNIT_MS
    const val DASH_MS: Long = UNIT_MS * 3
    const val INTRA_LETTER_GAP_MS: Long = UNIT_MS
    const val INTER_LETTER_GAP_MS: Long = UNIT_MS * 3
    const val WORD_GAP_MS: Long = UNIT_MS * 7

    /**
     * Full repeating SOS cycle:
     * S: dot, dot, dot
     * O: dash, dash, dash
     * S: dot, dot, dot
     * Followed by a standard 7-unit word pause.
     */
    val sequence: List<MorseStep> = buildList {
        // S (3 dots)
        repeat(3) { i ->
            add(MorseStep(isTorchOn = true, durationMs = DOT_MS, symbolIndex = i))
            add(
                MorseStep(
                    isTorchOn = false,
                    durationMs = if (i < 2) INTRA_LETTER_GAP_MS else INTER_LETTER_GAP_MS,
                    symbolIndex = i
                )
            )
        }
        // O (3 dashes)
        repeat(3) { i ->
            val idx = 3 + i
            add(MorseStep(isTorchOn = true, durationMs = DASH_MS, symbolIndex = idx))
            add(
                MorseStep(
                    isTorchOn = false,
                    durationMs = if (i < 2) INTRA_LETTER_GAP_MS else INTER_LETTER_GAP_MS,
                    symbolIndex = idx
                )
            )
        }
        // S (3 dots)
        repeat(3) { i ->
            val idx = 6 + i
            add(MorseStep(isTorchOn = true, durationMs = DOT_MS, symbolIndex = idx))
            add(
                MorseStep(
                    isTorchOn = false,
                    durationMs = if (i < 2) INTRA_LETTER_GAP_MS else WORD_GAP_MS,
                    symbolIndex = idx
                )
            )
        }
    }
}
