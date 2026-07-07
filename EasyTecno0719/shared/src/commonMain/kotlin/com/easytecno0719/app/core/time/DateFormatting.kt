package com.easytecno0719.app.core.time

private val MESES = listOf(
    "ENERO", "FEBRERO", "MARZO", "ABRIL", "MAYO", "JUNIO",
    "JULIO", "AGOSTO", "SEPTIEMBRE", "OCTUBRE", "NOVIEMBRE", "DICIEMBRE",
)
private val DIAS = listOf("LUNES", "MARTES", "MIÉRCOLES", "JUEVES", "VIERNES", "SÁBADO", "DOMINGO")

private const val MILLIS_PER_DAY = 86_400_000L

/** Formatea como "LUNES, 06 JULIO", sin depender de ninguna librería de fechas. */
fun formatHumanDate(epochMillis: Long): String {
    val epochDay = epochMillis.floorDiv(MILLIS_PER_DAY)
    val (_, month, day) = civilDateFromEpochDay(epochDay)
    // epoch day 0 (1970-01-01) fue jueves -> índice 3 en la lista (0=lunes).
    val dayOfWeek = DIAS[((epochDay + 3) % 7 + 7).toInt() % 7]
    return "$dayOfWeek, ${day.toString().padStart(2, '0')} ${MESES[month - 1]}"
}

/** http://howardhinnant.github.io/date_algorithms.html#civil_from_days (dominio público). */
private fun civilDateFromEpochDay(epochDay: Long): Triple<Int, Int, Int> {
    val z = epochDay + 719468
    val era = z.floorDiv(146097L)
    val dayOfEra = z - era * 146097L
    val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36524 - dayOfEra / 146096) / 365
    val year = yearOfEra + era * 400
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val mp = (5 * dayOfYear + 2) / 153
    val day = dayOfYear - (153 * mp + 2) / 5 + 1
    val month = if (mp < 10) mp + 3 else mp - 9
    val finalYear = if (month <= 2) year + 1 else year
    return Triple(finalYear.toInt(), month.toInt(), day.toInt())
}
