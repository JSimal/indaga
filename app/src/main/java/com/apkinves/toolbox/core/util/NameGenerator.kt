package com.apkinves.toolbox.core.util

/** Bancos de palabras concepto (español) por temática, e idiomas "exóticos" en alfabeto latino para traducirlas. */
object NameGenerator {
    enum class Theme(val label: String) {
        GENERAL("General"),
        PELICULAS("Películas"),
        FRIKIS("Frikis"),
        MARVEL("Marvel"),
        TRONOS("Juego de tronos"),
        MATRIX("Matrix"),
        CIBER("Ciber"),
        MITOLOGIA("Mitología"),
        ESPACIO("Espacio"),
        ANIMALES("Animales"),
        ELEMENTOS("Elementos"),
    }

    data class Language(val code: String, val label: String)

    /** Idiomas con alfabeto latino que suelen dar resultados legibles y llamativos. Alemán primero: es el que más juego da. */
    val LANGUAGES = listOf(
        Language("de", "Alemán"),
        Language("fi", "Finés"),
        Language("eu", "Euskera"),
        Language("et", "Estonio"),
        Language("sw", "Suajili"),
        Language("mi", "Maorí"),
        Language("id", "Indonesio"),
        Language("no", "Noruego"),
        Language("sv", "Sueco"),
        Language("da", "Danés"),
        Language("nl", "Neerlandés"),
        Language("it", "Italiano"),
        Language("af", "Afrikáans"),
        Language("so", "Somalí"),
        Language("tl", "Filipino"),
        Language("ca", "Catalán"),
        Language("gl", "Gallego"),
        Language("zu", "Zulú"),
        Language("xh", "Xhosa"),
        Language("yo", "Yoruba"),
        Language("sm", "Samoano"),
        Language("fr", "Francés"),
        Language("pt", "Portugués"),
        Language("la", "Latín"),
        Language("co", "Corso"),
        Language("fy", "Frisón"),
        Language("lb", "Luxemburgués"),
        Language("oc", "Occitano"),
        Language("ms", "Malayo"),
        Language("su", "Sundanés"),
        Language("ht", "Criollo haitiano"),
        Language("ig", "Igbo"),
        Language("ha", "Hausa"),
        Language("rw", "Kinyarwanda"),
        Language("st", "Sesoto"),
        Language("sn", "Shona"),
        Language("mg", "Malgache"),
        Language("haw", "Hawaiano"),
        Language("fj", "Fiyiano"),
        Language("ny", "Chichewa"),
        Language("tn", "Setsuana"),
        Language("ts", "Tsonga"),
    )

    private val WORDS: Map<Theme, List<String>> = mapOf(
        Theme.GENERAL to listOf(
            "despierto", "sombra", "fuego", "trueno", "estrella", "libertad", "silencio", "tormenta",
            "fantasma", "cazador", "guardián", "viajero", "eco", "relámpago", "aurora", "niebla",
            "espejo", "vigilante", "errante", "nómada", "centinela", "amanecer", "ocaso", "abismo",
            "horizonte", "tempestad", "susurro", "refugio", "destino", "enigma", "raíz", "cumbre",
            "corriente", "brasa", "marea", "cristal", "yunque", "brújula", "faro", "vértice",
            "umbral", "semilla", "cauce", "cima", "hielo", "ceniza", "roca", "vendaval",
        ),
        Theme.PELICULAS to listOf(
            "redención", "venganza", "traición", "renacer", "fugitivo", "legado", "odisea", "vendetta",
            "renegado", "sacrificio", "resistencia", "eclipse", "némesis", "escape", "conspiración",
            "revelación", "caída", "ascenso", "impostor", "testigo", "cómplice", "rehén", "emboscada",
        ),
        Theme.FRIKIS to listOf(
            "pixel", "circuito", "nebulosa", "cuántico", "vector", "nova", "prisma", "vórtice",
            "hexágono", "algoritmo", "simulación", "holograma", "sintético", "digital", "binario",
            "androide", "cíborg", "servidor", "terminal", "portal", "anomalía", "singularidad", "paradoja",
        ),
        Theme.MARVEL to listOf(
            "multiverso", "infinito", "cuántico", "cósmico", "escudo", "trueno", "poder", "mutación",
            "guardián", "titán", "estelar", "dimensión", "anomalía", "portal", "energía", "fusión",
            "catalizador", "metamorfosis", "vibración",
        ),
        Theme.TRONOS to listOf(
            "invierno", "dragón", "trono", "cuervo", "muro", "lobo", "fuego", "hielo", "corona",
            "corriente", "espada", "escudo", "estandarte", "linaje", "reino", "traición", "conquista",
            "profecía", "guerra", "alianza", "exilio", "heredero", "usurpador", "vasallo",
        ),
        Theme.MATRIX to listOf(
            "matriz", "código", "simulación", "realidad", "despertar", "oráculo", "nexo", "binario",
            "arquitecto", "anomalía", "programa", "sistema", "ilusión", "consciencia", "elegido",
            "rebelión", "enjambre", "interfaz", "constructo", "espejismo",
        ),
        Theme.CIBER to listOf(
            "cortafuegos", "núcleo", "intermediario", "carga", "fantasma", "cifrado", "vulnerabilidad",
            "puerta trasera", "intrusión", "anonimato", "encriptación", "rastro", "huella", "camuflaje",
            "infiltración", "vigilancia", "contraseña", "protocolo", "nodo", "enjambre", "brecha",
            "exploit", "carnada", "señuelo", "escudo", "centinela", "búnker", "acceso", "eco",
        ),
        Theme.MITOLOGIA to listOf(
            "olimpo", "titán", "oráculo", "hidra", "cíclope", "minotauro", "quimera", "destino",
            "profecía", "inmortal", "divino", "sagrado", "maldición", "ofrenda", "templo", "guardián",
            "leyenda", "origen", "valhalla", "fénix", "sirena", "centauro", "walquiria", "esfinge",
        ),
        Theme.ESPACIO to listOf(
            "nebulosa", "cometa", "supernova", "meteoro", "galaxia", "eclipse", "órbita", "estelar",
            "cuásar", "constelación", "horizonte", "pulsar", "asteroide", "satélite", "cosmos", "vacío",
            "infinito", "gravedad", "nova", "aurora", "solsticio", "eclíptica", "meridiano", "zenit",
        ),
        Theme.ANIMALES to listOf(
            "lobo", "águila", "halcón", "pantera", "cuervo", "búho", "lince", "tiburón", "serpiente",
            "escorpión", "jaguar", "cóndor", "zorro", "oso", "mantis", "avispa", "araña", "gavilán",
        ),
        Theme.ELEMENTOS to listOf(
            "fuego", "hielo", "viento", "tierra", "rayo", "vapor", "azufre", "obsidiana", "cuarzo",
            "magma", "escarcha", "polvo", "sal", "plomo", "hierro", "cobre", "arena", "rocío",
        ),
    )

    /** Todas las palabras de todas las temáticas, para el modo "cualquiera". */
    private val ALL_WORDS: List<String> = WORDS.values.flatten().distinct()

    fun randomWord(theme: Theme?): String =
        if (theme == null) ALL_WORDS.random() else WORDS.getValue(theme).random()

    fun randomLanguage(): Language = LANGUAGES.random()

    /**
     * Deja pasar solo lo que sirve como nombre de operación: UNA palabra en
     * letras latinas (acentos y letras especiales se reducen: «è»→«e», «œ»→«oe»;
     * cirílico, griego o mezclas se rechazan), de 3 a 14 letras, que se pueda
     * pronunciar: con vocales (la «y» cuenta), sin cuatro consonantes seguidas
     * (los dígrafos «sch», «ch», «sh», «th», «ph», «ck», «gh», «qu» cuentan como
     * un solo sonido) y sin la misma letra tres veces. Si la traducción devuelve
     * la palabra original sin traducir, tampoco vale.
     * Devuelve la palabra con la inicial en mayúscula, o null.
     */
    fun nombreValido(traducido: String, original: String): String? {
        val latino = LatinTextFilter.toPlainLatinOrNull(traducido.trim()) ?: return null
        val w = latino.lowercase()
        if (!Regex("^[a-zñ]{3,14}$").matches(w)) return null
        val orig = LatinTextFilter.toPlainLatinOrNull(original.trim())?.lowercase()
        if (w == orig) return null
        if (Regex("(.)\\1\\1").containsMatchIn(w)) return null
        val sonidos = DIGRAFOS.fold(w) { acc, (d, r) -> acc.replace(d, r) }
        val vocales = "aeiouy"
        if (sonidos.none { it in vocales }) return null
        if (Regex("[^aeiouy]{4,}").containsMatchIn(sonidos)) return null
        if (sonidos.count { it in vocales } * 5 < sonidos.length) return null
        return w.replaceFirstChar { it.uppercase() }
    }

    private val DIGRAFOS = listOf("sch" to "S", "ch" to "C", "sh" to "S", "th" to "T", "ph" to "F", "ck" to "K", "gh" to "G", "qu" to "K")
}
