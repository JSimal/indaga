package com.apkinves.toolbox.core.util

/** Traspaso ligero en memoria para abrir una pantalla ya con un valor precargado (ej: desde Consulta Única). */
object NavPrefill {
    var rssUrl: String? = null
    var cveKeyword: String? = null

    /** Valor pendiente por ruta (lo deja «¿Qué tienes?» de la portada). Se consume una sola vez. */
    private val porRuta = mutableMapOf<String, String>()

    fun dejar(ruta: String, valor: String) { porRuta[ruta] = valor }

    fun tomar(ruta: String): String? = porRuta.remove(ruta)
}
