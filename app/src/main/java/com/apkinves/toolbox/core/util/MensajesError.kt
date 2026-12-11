package com.apkinves.toolbox.core.util

import java.io.FileNotFoundException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Traduce una excepción a un mensaje que diga qué ha pasado y qué hacer,
 * con el mismo vocabulario en toda la app. Antes cada pantalla mostraba
 * «Error: <mensaje técnico en inglés>».
 */
object MensajesError {
    fun de(t: Throwable): String {
        // La causa útil puede venir envuelta (p. ej. una IOException dentro de otra).
        val cadena = generateSequence(t) { it.cause }.take(8).toList()
        val causa = cadena.firstOrNull {
            it is UnknownHostException || it is SocketTimeoutException || it is ConnectException ||
                it is SSLException || it is FileNotFoundException || it is SecurityException
        } ?: t
        return when (causa) {
            is UnknownHostException -> "Sin conexión, o ese servidor no existe. Comprueba la red y el nombre escrito."
            is SocketTimeoutException -> "El servidor tardó demasiado en responder. Vuelve a intentarlo en un momento."
            is ConnectException -> "El servidor rechazó la conexión o no está disponible ahora mismo."
            is SSLException -> "No se pudo establecer una conexión segura (certificado no válido o red que intercepta el tráfico)."
            is FileNotFoundException -> "No se encontró el recurso pedido (404)."
            is SecurityException -> "Falta un permiso para hacer esto. Concédelo en los ajustes del móvil y vuelve a intentarlo."
            else -> {
                val m = causa.message.orEmpty()
                when {
                    m.contains("429") -> "El servicio ha limitado las consultas. Espera unos minutos antes de repetir."
                    m.contains("403") -> "El servicio ha denegado el acceso (403). Puede bloquear consultas automáticas."
                    m.isBlank() -> "Ha fallado la operación sin dar motivo. Vuelve a intentarlo."
                    else -> "No se pudo completar: $m"
                }
            }
        }
    }
}
