package com.easytecno0719.app.data.local.datasource

import com.benasher44.uuid.uuid4
import com.russhwolf.settings.Settings
import com.russhwolf.settings.get
import com.russhwolf.settings.set

/**
 * Almacena datos volátiles/sensibles que no ameritan una tabla SQL:
 * el token de sesión de FileMaker Data API y su expiración estimada.
 *
 * Nota: `Settings` (multiplatform-settings) usa EncryptedSharedPreferences-like
 * storage según la plataforma; para producción se recomienda envolverlo con
 * cifrado adicional (p. ej. Android Keystore) si el dispositivo lo requiere.
 */
class SessionSettingsDataSource(
    private val settings: Settings,
) {
    fun getFileMakerToken(database: String): String? = settings[tokenKey(database)]

    fun saveFileMakerToken(database: String, token: String, issuedAtEpochMillis: Long) {
        settings[tokenKey(database)] = token
        settings[issuedAtKey(database)] = issuedAtEpochMillis
    }

    fun getFileMakerTokenIssuedAt(database: String): Long = settings[issuedAtKey(database), 0L]

    fun clearFileMakerToken(database: String) {
        settings.remove(tokenKey(database))
        settings.remove(issuedAtKey(database))
    }

    fun getLoggedInUsername(): String? = settings[LOGGED_IN_USER_KEY]

    fun setLoggedInUsername(username: String?) {
        if (username == null) settings.remove(LOGGED_IN_USER_KEY) else settings[LOGGED_IN_USER_KEY] = username
    }

    /** Identificador de dispositivo estable (persistido), usado para atar la licencia a este equipo. */
    fun getOrCreateDeviceId(): String {
        val existing: String? = settings[DEVICE_ID_KEY]
        if (existing != null) return existing
        val generated = uuid4().toString()
        settings[DEVICE_ID_KEY] = generated
        return generated
    }

    private fun tokenKey(database: String) = "fm_token_$database"
    private fun issuedAtKey(database: String) = "fm_token_issued_at_$database"

    companion object {
        private const val LOGGED_IN_USER_KEY = "logged_in_username"
        private const val DEVICE_ID_KEY = "device_id"
    }
}
