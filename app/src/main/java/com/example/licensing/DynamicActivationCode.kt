package com.example.licensing

import java.util.Calendar
import java.util.TimeZone

/**
 * Calcule et vérifie le code d'activation dynamique basé sur l'équation secrète
 * évaluée avec la date et l'heure locales de l'appareil au moment exact de la validation :
 *
 * `Code = (hh + mm) * JJ² + MM! + aaaa`
 *
 * Exemple : le 19 décembre 2026 à 19h48 -> `(19 + 48) * 19² + 12! + 2026 = 479027813`.
 *
 * Accepte soit le résultat direct (ex. `479027813`), soit une expression mathématique
 * valide saisie dans la calculatrice qui donne exactement ce résultat.
 * Inclut par défaut une tolérance de 1 minute (minute précédente acceptée).
 */
object DynamicActivationCode {
    const val MILLIS_PER_MINUTE = 60_000L
    const val DEFAULT_PREVIOUS_MINUTE_TOLERANCE = 1

    fun computeForEpochMs(
        epochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val calendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMs
        }
        val hour24 = calendar.get(Calendar.HOUR_OF_DAY).toLong()
        val minute = calendar.get(Calendar.MINUTE).toLong()
        val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH).toLong()
        val month = calendar.get(Calendar.MONTH) + 1
        val year = calendar.get(Calendar.YEAR).toLong()
        val monthFactorial = CalculatorEvaluator.factorial(month)?.longValueExact()
            ?: error("Invalid month for factorial: $month")
        return ((hour24 + minute) * (dayOfMonth * dayOfMonth)) + monthFactorial + year
    }

    fun isValid(
        rawInput: String,
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        previousMinuteTolerance: Int = DEFAULT_PREVIOUS_MINUTE_TOLERANCE
    ): Boolean {
        val enteredResult = CalculatorEvaluator.evaluateToExactLongOrNull(rawInput) ?: return false
        val maxOffset = previousMinuteTolerance.coerceAtLeast(0)
        for (minutesBack in 0..maxOffset) {
            val targetEpochMs = nowEpochMs - (minutesBack * MILLIS_PER_MINUTE)
            if (enteredResult == computeForEpochMs(targetEpochMs, timeZone)) {
                return true
            }
        }
        return false
    }
}
