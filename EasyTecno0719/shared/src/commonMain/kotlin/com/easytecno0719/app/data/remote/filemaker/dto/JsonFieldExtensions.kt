package com.easytecno0719.app.data.remote.filemaker.dto

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

/**
 * Helpers para leer valores tipados desde el `fieldData` (JsonObject) de un registro
 * de FileMaker Data API, que siempre serializa todo como string salvo que se
 * configure lo contrario en el layout.
 */
fun JsonObject.fmString(field: String): String? =
    (this[field] as? JsonPrimitive)?.takeIf { it.isString || it.content.isNotBlank() }?.content?.takeIf { it.isNotBlank() }

fun JsonObject.fmStringOrEmpty(field: String): String = fmString(field) ?: ""

fun JsonObject.fmDouble(field: String): Double =
    fmString(field)?.replace(",", "")?.trim()?.toDoubleOrNull() ?: 0.0

fun JsonObject.fmDoubleOrNull(field: String): Double? =
    fmString(field)?.replace(",", "")?.trim()?.toDoubleOrNull()

/**
 * Extrae los valores de un campo con repeticiones. FileMaker Data API entrega
 * cada repetición como una clave independiente: "Codigo de Barra(1)",
 * "Codigo de Barra(2)", ... hasta el máximo de repeticiones definido en el layout.
 */
fun JsonObject.fmRepeatingValues(fieldBaseName: String, maxRepetitions: Int = 20): List<String> {
    val values = mutableListOf<String>()
    for (index in 1..maxRepetitions) {
        val key = "$fieldBaseName($index)"
        val value = fmString(key) ?: continue
        values += value
    }
    // Algunos layouts exponen la repetición 1 sin sufijo "(1)".
    if (values.isEmpty()) {
        fmString(fieldBaseName)?.let { values += it }
    }
    return values.distinct()
}
