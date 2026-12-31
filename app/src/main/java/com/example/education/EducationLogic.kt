package com.example.education

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class Sm2State(
    val easeFactor: Float,
    val intervalDays: Int,
    val repetitions: Int,
    val nextReviewMillis: Long,
)

/**
 * Pure-Kotlin SM-2-inspired spaced-repetition scheduler for LT Flashcard Studio.
 * quality: 0..2 = difficult/again, 3 = hard, 4 = good, 5 = easy.
 */
object EducationLogic {
    private const val DAY_MS = 86_400_000L

    fun scheduleSm2(
        easeFactor: Float,
        intervalDays: Int,
        repetitions: Int,
        quality: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): Sm2State {
        val q = quality.coerceIn(0, 5)
        var ef = easeFactor
        var reps = repetitions
        val nextInterval: Int

        if (q < 3) {
            reps = 0
            nextInterval = 1
        } else {
            nextInterval = when (reps) {
                0 -> 1
                1 -> 6
                else -> (intervalDays * ef).roundToInt().coerceAtLeast(1)
            }
            reps += 1
        }
        ef = max(1.3f, ef + (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f)))
        return Sm2State(
            easeFactor = ef,
            intervalDays = nextInterval,
            repetitions = reps,
            nextReviewMillis = nowMillis + nextInterval * DAY_MS,
        )
    }

    fun daysUntilIso(dateIso: String, nowMillis: Long = System.currentTimeMillis()): Long? = runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val target = fmt.parse(dateIso)?.time ?: return null
        val today = fmt.parse(fmt.format(Date(nowMillis)))?.time ?: return null
        ((target - today) / DAY_MS)
    }.getOrNull()
}
