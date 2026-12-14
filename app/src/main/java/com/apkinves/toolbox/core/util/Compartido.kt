package com.apkinves.toolbox.core.util

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Lo que llega con «Compartir → INDAGA» desde otra app.
 * - Archivos (capturas, fotos, PDF, audios…): van a «Captura de evidencias»,
 *   donde el usuario elige el acta; hasta entonces no se copia nada.
 * - Texto suelto (un enlace, un teléfono, un IBAN): va a «¿Qué tienes?».
 *
 * El permiso de lectura que concede la otra app dura lo que viva esta
 * actividad, así que la copia se hace en la misma sesión, sin guardar las URI.
 */
object Compartido {
    val archivos = mutableStateListOf<Uri>()
    var texto by mutableStateOf<String?>(null)

    /** Devuelve true si el intent traía algo compartido. */
    fun recibir(intent: Intent?): Boolean {
        if (intent == null) return false
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val uri = extraUri(intent)
                if (uri != null) {
                    archivos.clear(); archivos += uri
                } else {
                    val t = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                    if (t.isNullOrEmpty()) return false
                    texto = t.take(2000)
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val uris = extraUris(intent)
                if (uris.isEmpty()) return false
                archivos.clear(); archivos += uris
            }
            else -> return false
        }
        // Que una rotación o volver a la app no lo procese dos veces.
        intent.action = Intent.ACTION_MAIN
        return true
    }

    fun descartarArchivos() = archivos.clear()

    @Suppress("DEPRECATION")
    private fun extraUri(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else intent.getParcelableExtra(Intent.EXTRA_STREAM)

    @Suppress("DEPRECATION")
    private fun extraUris(intent: Intent): List<Uri> =
        (if (Build.VERSION.SDK_INT >= 33) intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
        else intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)).orEmpty()
}
