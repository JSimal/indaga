package com.apkinves.toolbox.core.net

import com.apkinves.toolbox.ui.ProxyPreference
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

/**
 * Punto único para abrir conexiones HTTP en toda la app: si el usuario ha
 * activado un proxy SOCKS5 (Ajustes → Proxy/Tor), todas las consultas de red
 * pasan por él en vez de salir directamente con la IP del dispositivo.
 */
object NetClient {
    fun openConnection(urlStr: String): HttpURLConnection =
        URL(urlStr).openConnection(ProxyPreference.currentProxy()) as HttpURLConnection

    fun openConnection(url: URL): HttpURLConnection =
        url.openConnection(ProxyPreference.currentProxy()) as HttpURLConnection

    /**
     * Socket TCP conectado a host:port, por el proxy si está activado. Con proxy,
     * la dirección va sin resolver para que el nombre lo resuelva el proxy (Tor)
     * y no el DNS del móvil, que también delataría la consulta.
     */
    fun socket(host: String, port: Int, timeoutMs: Int): Socket {
        val proxy = ProxyPreference.currentProxy()
        val destino = if (ProxyPreference.enabled) InetSocketAddress.createUnresolved(host, port) else InetSocketAddress(host, port)
        val s = Socket(proxy)
        try {
            s.connect(destino, timeoutMs)
        } catch (e: Exception) {
            runCatching { s.close() }
            throw e
        }
        return s
    }

    /** true si hay proxy activado: las herramientas que no pueden usarlo (ping, DNS…) lo avisan. */
    val proxyActivo: Boolean get() = ProxyPreference.enabled
}
