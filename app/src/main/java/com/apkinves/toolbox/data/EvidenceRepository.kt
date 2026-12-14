package com.apkinves.toolbox.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID

/**
 * Captura de evidencias: cada «acta» es una carpeta en el almacenamiento
 * privado de la app (filesDir/evidencias/<id>/) con la copia exacta de cada
 * archivo incorporado y un acta.json con sus datos.
 *
 * Invariantes (de ellos depende que el acta sirva de algo):
 * - El SHA-256 se calcula sobre los bytes tal y como llegan, a la vez que se
 *   copian; la copia nunca se recomprime, se gira ni se le quitan metadatos.
 * - La hora es la del reloj del móvil en el momento de incorporar el archivo.
 *   No es un sellado de tiempo cualificado y el acta lo dice así.
 * - Nada sale del móvil salvo cuando el usuario comparte el ZIP. La carpeta
 *   queda fuera de las copias de seguridad de Android (backup_rules.xml y data_extraction_rules.xml).
 */
@Serializable
data class Evidencia(
    val archivo: String,          // nombre de la copia dentro de la carpeta del acta
    val nombreOriginal: String,
    val mime: String,
    val bytes: Long,
    val sha256: String,
    val incorporada: Long,        // epoch ms, reloj del dispositivo
    val origen: String,           // "Cámara de INDAGA" | "Archivo del móvil"
    val nota: String = "",        // contexto: URL, perfil, conversación…
)

@Serializable
data class Acta(
    val id: String,
    val creada: Long,
    val referencia: String = "",  // nº de diligencias / atestado
    val lugar: String = "",
    val actuante: String = "",    // TIP / identificación
    val descripcion: String = "",
    val evidencias: List<Evidencia> = emptyList(),
    val generada: Long? = null,   // última vez que se generó el paquete
    val zipSha256: String? = null,
    val evidenciasEnZip: Int = 0, // para avisar si se añadió algo después
)

class EvidenceRepository(private val context: Context) {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }
    private val raiz: File get() = File(context.filesDir, "evidencias").apply { mkdirs() }

    fun carpeta(acta: Acta): File = File(raiz, acta.id).apply { mkdirs() }
    fun archivo(acta: Acta, e: Evidencia): File = File(carpeta(acta), e.archivo)

    fun listar(): List<Acta> =
        raiz.listFiles { f -> f.isDirectory }.orEmpty()
            .mapNotNull { leer(it.name) }
            .sortedByDescending { it.creada }

    fun leer(id: String): Acta? = runCatching {
        json.decodeFromString<Acta>(File(File(raiz, id), "acta.json").readText(Charsets.UTF_8))
    }.getOrNull()

    fun guardar(acta: Acta): Acta {
        File(carpeta(acta), "acta.json").writeText(json.encodeToString(acta), Charsets.UTF_8)
        return acta
    }

    fun nueva(): Acta = guardar(Acta(id = UUID.randomUUID().toString().take(8), creada = System.currentTimeMillis()))

    fun borrar(acta: Acta) {
        File(raiz, acta.id).deleteRecursively()
    }

    /** Archivo donde la cámara del sistema escribirá la foto (luego se incorpora con [incorporarFoto]). */
    fun destinoFoto(acta: Acta): File {
        val n = siguiente(acta)
        return File(carpeta(acta), "%02d_foto_%d.jpg".format(n, System.currentTimeMillis()))
    }

    /** Incorpora una foto ya escrita por la cámara en [destino]. Devuelve null si la cámara se canceló. */
    fun incorporarFoto(acta: Acta, destino: File): Acta? {
        if (!destino.exists() || destino.length() == 0L) {
            destino.delete()
            return null
        }
        val sha = destino.inputStream().use { sha256De(it) }
        val e = Evidencia(
            archivo = destino.name,
            nombreOriginal = destino.name,
            mime = "image/jpeg",
            bytes = destino.length(),
            sha256 = sha,
            incorporada = System.currentTimeMillis(),
            origen = ORIGEN_CAMARA,
        )
        return guardar(acta.copy(evidencias = acta.evidencias + e))
    }

    /** Copia un archivo elegido por el usuario calculando su SHA-256 al vuelo. */
    fun incorporarArchivo(acta: Acta, uri: Uri, origen: String = ORIGEN_ARCHIVO): Acta {
        val resolver = context.contentResolver
        var nombre = "archivo"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) nombre = c.getString(0)
        }
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val entrada = resolver.openInputStream(uri) ?: error("No se puede leer el archivo")
        return entrada.use { incorporarFlujo(acta, it, nombre, mime, origen) }
    }

    fun incorporarFlujo(acta: Acta, entrada: InputStream, nombre: String, mime: String, origen: String): Acta {
        val n = siguiente(acta)
        val destino = File(carpeta(acta), "%02d_%s".format(n, nombreSeguro(nombre)))
        val md = MessageDigest.getInstance("SHA-256")
        var total = 0L
        destino.outputStream().use { salida ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val leidos = entrada.read(buf)
                if (leidos < 0) break
                md.update(buf, 0, leidos)
                salida.write(buf, 0, leidos)
                total += leidos
            }
        }
        val e = Evidencia(
            archivo = destino.name,
            nombreOriginal = nombre,
            mime = mime,
            bytes = total,
            sha256 = hex(md.digest()),
            incorporada = System.currentTimeMillis(),
            origen = origen,
        )
        return guardar(acta.copy(evidencias = acta.evidencias + e))
    }

    /**
     * Descarga una página tal cual la sirve el servidor (HTML, sin ejecutar nada)
     * y la incorpora con su SHA-256. La nota recoge la URL pedida, la final tras
     * redirecciones y el código HTTP. Sale con la IP del móvil o por el proxy.
     */
    fun incorporarWeb(acta: Acta, url: String): Acta {
        val pedida = url.trim().let { if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it" }
        var actual = java.net.URL(pedida)
        var conn: java.net.HttpURLConnection
        var saltos = 0
        while (true) {
            conn = com.apkinves.toolbox.core.net.NetClient.openConnection(actual)
            conn.instanceFollowRedirects = false
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
            val code = conn.responseCode
            val destino = conn.getHeaderField("Location")
            if (code in 300..399 && destino != null && saltos < 10) {
                actual = java.net.URL(actual, destino); saltos++; conn.disconnect(); continue
            }
            break
        }
        val code = conn.responseCode
        val mime = conn.contentType?.substringBefore(';')?.trim() ?: "text/html"
        val ext = when {
            mime.contains("html") -> "html"
            mime == "application/pdf" -> "pdf"
            mime.startsWith("image/") -> mime.substringAfter('/')
            else -> "bin"
        }
        val nombre = "web_" + actual.host + "." + ext
        val flujo = (if (code >= 400) conn.errorStream else conn.inputStream) ?: error("El servidor no devolvió contenido (HTTP $code)")
        val limitado = object : java.io.FilterInputStream(flujo) {
            var leidos = 0L
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                val n = super.read(b, off, len)
                if (n > 0) { leidos += n; if (leidos > MAX_WEB) error("La página supera 20 MB") }
                return n
            }
        }
        val a = try { limitado.use { incorporarFlujo(acta, it, nombre, mime, ORIGEN_WEB) } } finally { conn.disconnect() }
        val nota = buildString {
            append("URL: $pedida")
            if (actual.toString() != pedida) append(" · Final: $actual")
            append(" · HTTP $code")
        }
        val e = a.evidencias.last()
        return guardar(a.copy(evidencias = a.evidencias.dropLast(1) + e.copy(nota = nota)))
    }

    /** Número para el prefijo de la copia; nunca reutiliza uno ya usado aunque se haya quitado un archivo. */
    private fun siguiente(acta: Acta): Int =
        (acta.evidencias.mapNotNull { it.archivo.substringBefore('_').toIntOrNull() }.maxOrNull() ?: 0) + 1

    /** Quita un archivo incorporado por error (borra su copia). */
    fun quitar(acta: Acta, e: Evidencia): Acta {
        archivo(acta, e).delete()
        return guardar(acta.copy(evidencias = acta.evidencias - e))
    }

    /** Vuelve a calcular el hash de la copia guardada: true si sigue intacta. */
    fun intacta(acta: Acta, e: Evidencia): Boolean =
        runCatching { archivo(acta, e).inputStream().use { sha256De(it) } == e.sha256 }.getOrDefault(false)

    companion object {
        const val ORIGEN_CAMARA = "Cámara de INDAGA"
        const val ORIGEN_ARCHIVO = "Archivo del móvil"
        const val ORIGEN_COMPARTIDO = "Compartido desde otra app"
        const val ORIGEN_WEB = "Descargada de la web"
        private const val MAX_WEB = 20L * 1024 * 1024

        fun sha256De(entrada: InputStream): String {
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = entrada.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
            return hex(md.digest())
        }

        fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

        /** Nombre apto para el sistema de archivos y para un ZIP (sin rutas ni caracteres raros). */
        fun nombreSeguro(nombre: String): String {
            val limpio = nombre.substringAfterLast('/').substringAfterLast('\\')
                .replace(Regex("[^\\p{L}\\p{N}._ -]"), "_").trim().take(80)
            return limpio.ifBlank { "archivo" }
        }
    }
}
