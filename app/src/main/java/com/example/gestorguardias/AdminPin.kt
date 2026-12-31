package com.example.gestorguardias

import android.content.Context
import java.security.MessageDigest

object AdminPin {

    private const val PREFS = "gestor_guardias"
    private const val KEY_HASH = "admin_pin_hash"
    private const val PIN_DEFAULT = "0000"

    private fun hash(pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(pin.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verificar(context: Context, pin: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val guardado = prefs.getString(KEY_HASH, null)
        val hashIngresado = hash(pin)
        return if (guardado == null) {
            // Aún no hay PIN configurado: aceptar el default y guardarlo
            if (pin == PIN_DEFAULT) {
                prefs.edit().putString(KEY_HASH, hash(PIN_DEFAULT)).apply()
                true
            } else {
                false
            }
        } else {
            guardado == hashIngresado
        }
    }

    fun cambiar(context: Context, nuevoPin: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HASH, hash(nuevoPin)).apply()
    }
}