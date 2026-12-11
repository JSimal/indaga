package com.apkinves.toolbox.core.util

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import androidx.core.content.res.ResourcesCompat
import androidx.exifinterface.media.ExifInterface
import com.apkinves.toolbox.BuildConfig
import com.apkinves.toolbox.R
import com.apkinves.toolbox.data.Acta
import com.apkinves.toolbox.data.EvidenceRepository
import com.apkinves.toolbox.data.Evidencia
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Genera el paquete de un acta de evidencias: acta.pdf (relación legible),
 * manifiesto.json + SHA256SUMS.txt (para comprobarlo con cualquier
 * herramienta: `sha256sum -c SHA256SUMS.txt`) y las copias originales, todo
 * en un ZIP cuyo propio SHA-256 se devuelve para anotarlo aparte (no puede ir
 * dentro de sí mismo).
 *
 * El acta no cita artículos ni da por hechos datos que no aporta el usuario:
 * lo que falta se deja [entre corchetes] para completarlo a mano.
 */
object ActaEvidencias {

    data class Paquete(val zip: File, val sha256: String)

    private const val HUECO = "[ … ]"

    private fun fecha(ms: Long): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("es", "ES")).format(Date(ms))

    private fun husoHorario(ms: Long): String {
        val tz = TimeZone.getDefault()
        val off = tz.getOffset(ms) / 60000
        return "UTC%s%02d:%02d".format(if (off >= 0) "+" else "-", kotlin.math.abs(off) / 60, kotlin.math.abs(off) % 60)
    }

    fun tamano(bytes: Long): String = when {
        bytes >= 1_048_576 -> "%.1f MB".format(Locale("es", "ES"), bytes / 1_048_576.0)
        bytes >= 1024 -> "%.1f KB".format(Locale("es", "ES"), bytes / 1024.0)
        else -> "$bytes bytes"
    }

    @Serializable
    private data class Manifiesto(
        val acta: String,
        val referencia: String,
        val generado: String,
        val husoHorario: String,
        val aplicacion: String,
        val dispositivo: String,
        val evidencias: List<Item>,
    ) {
        @Serializable
        data class Item(
            val n: Int,
            val archivo: String,
            val nombreOriginal: String,
            val mime: String,
            val bytes: Long,
            val sha256: String,
            val incorporada: String,
            val origen: String,
            val nota: String,
        )
    }

    fun rutaEnZip(i: Int, e: Evidencia) = "evidencias/" + e.archivo.ifBlank { "%02d".format(i + 1) }

    /** Fecha de toma según los metadatos EXIF (dato del propio archivo, no comprobado). */
    fun fechaExif(f: File): String? = runCatching {
        val exif = ExifInterface(f)
        exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
    }.getOrNull()

    /**
     * @param pdfDe solo para tests: sustituye la escritura del PDF (PdfDocument
     *   no funciona en la JVM). En la app se deja en null.
     */
    fun generar(context: Context, repo: EvidenceRepository, acta: Acta, pdfDe: ((File) -> Unit)? = null): Paquete {
        val ahora = System.currentTimeMillis()
        val salida = File(context.cacheDir, "exports").apply { mkdirs() }
        val pdf = File(salida, "acta.pdf")
        if (pdfDe != null) pdfDe(pdf) else escribirPdf(context, repo, acta, ahora, pdf)

        val manifiesto = Manifiesto(
            acta = acta.id,
            referencia = acta.referencia,
            generado = fecha(ahora),
            husoHorario = husoHorario(ahora),
            aplicacion = "INDAGA ${BuildConfig.VERSION_NAME}",
            dispositivo = "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})",
            evidencias = acta.evidencias.mapIndexed { i, e ->
                Manifiesto.Item(i + 1, rutaEnZip(i, e), e.nombreOriginal, e.mime, e.bytes, e.sha256, fecha(e.incorporada), e.origen, e.nota)
            },
        )
        val sums = acta.evidencias.mapIndexed { i, e -> "${e.sha256}  ${rutaEnZip(i, e)}" }.joinToString("\n", postfix = "\n")

        val ref = EvidenceRepository.nombreSeguro(acta.referencia.ifBlank { "acta" }).replace(' ', '_')
        val zip = File(salida, "evidencias_${ref}_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(ahora))}.zip")
        salida.listFiles { f -> f.name.startsWith("evidencias_") && f.name.endsWith(".zip") }?.forEach { it.delete() }
        ZipOutputStream(zip.outputStream().buffered()).use { z ->
            fun poner(nombre: String, bytes: ByteArray) {
                z.putNextEntry(ZipEntry(nombre)); z.write(bytes); z.closeEntry()
            }
            poner("acta.pdf", pdf.readBytes())
            poner("manifiesto.json", Json { prettyPrint = true }.encodeToString(manifiesto).toByteArray(Charsets.UTF_8))
            poner("SHA256SUMS.txt", sums.toByteArray(Charsets.UTF_8))
            acta.evidencias.forEachIndexed { i, e ->
                z.putNextEntry(ZipEntry(rutaEnZip(i, e)))
                repo.archivo(acta, e).inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
        pdf.delete()
        val sha = zip.inputStream().use { EvidenceRepository.sha256De(it) }
        repo.guardar(acta.copy(generada = ahora, zipSha256 = sha, evidenciasEnZip = acta.evidencias.size))
        return Paquete(zip, sha)
    }

    // ------------------------------------------------------------------ PDF

    private fun escribirPdf(context: Context, repo: EvidenceRepository, acta: Acta, ahora: Long, destino: File) {
        val doc = PdfDocument()
        var pagina: PdfDocument.Page? = null
        dibujar(
            context, repo, acta, ahora,
            abrir = { n -> doc.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, n).create()).also { pagina = it }.canvas },
            cerrar = { pagina?.let { doc.finishPage(it) } },
        )
        destino.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    /** Las mismas páginas del acta dibujadas en imágenes (para revisar la maquetación en tests). */
    fun paginasComoImagen(context: Context, repo: EvidenceRepository, acta: Acta, escala: Float = 2f): List<android.graphics.Bitmap> {
        val paginas = mutableListOf<android.graphics.Bitmap>()
        dibujar(
            context, repo, acta, System.currentTimeMillis(),
            abrir = { _ ->
                val b = android.graphics.Bitmap.createBitmap((ANCHO * escala).toInt(), (ALTO * escala).toInt(), android.graphics.Bitmap.Config.ARGB_8888)
                paginas += b
                Canvas(b).apply { drawColor(Color.WHITE); scale(escala, escala) }
            },
            cerrar = {},
        )
        return paginas
    }

    private const val ANCHO = 595 // A4 a 72 ppp
    private const val ALTO = 842

    private fun dibujar(
        context: Context, repo: EvidenceRepository, acta: Acta, ahora: Long,
        abrir: (Int) -> Canvas, cerrar: () -> Unit,
    ) {
        fun fuente(id: Int, def: Typeface) = runCatching { ResourcesCompat.getFont(context, id) }.getOrNull() ?: def
        val texto = fuente(R.font.barlow_regular, Typeface.SANS_SERIF)
        val negrita = fuente(R.font.barlow_semicondensed_bold, Typeface.DEFAULT_BOLD)
        val mono = fuente(R.font.plex_mono_regular, Typeface.MONOSPACE)

        val ancho = ANCHO; val alto = ALTO; val m = 48f
        val util = ancho - 2 * m
        val pTitulo = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = negrita; textSize = 17f }
        val pSub = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = negrita; textSize = 11.5f }
        val pTexto = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = texto; textSize = 10f }
        val pSuave = Paint(pTexto).apply { color = Color.rgb(90, 98, 110) }
        val pMono = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = mono; textSize = 8.6f }
        val pLinea = Paint().apply { color = Color.rgb(200, 206, 214); strokeWidth = 0.6f }

        var num = 0
        lateinit var c: Canvas
        var y = 0f

        fun pie() {
            val t = "Acta ${acta.id} · página $num"
            c.drawText(t, ancho - m - pSuave.measureText(t), alto - 24f, pSuave)
        }
        fun nueva() {
            if (num > 0) { pie(); cerrar() }
            num++
            c = abrir(num)
            y = m
        }
        fun sitio(h: Float) { if (y + h > alto - m) nueva() }

        /** Escribe texto ajustado al ancho; devuelve la altura usada. */
        fun parrafo(s: String, p: Paint, x: Float = m, w: Float = util, interlineado: Float = 1.35f) {
            val alturaLinea = p.textSize * interlineado
            s.split('\n').forEach { linea ->
                var resto = linea
                if (resto.isEmpty()) { y += alturaLinea; return@forEach }
                while (resto.isNotEmpty()) {
                    var n = p.breakText(resto, true, w, null)
                    if (n < resto.length) {
                        val corte = resto.lastIndexOf(' ', n)
                        if (corte > 0) n = corte + 1
                    }
                    sitio(alturaLinea)
                    y += p.textSize
                    c.drawText(resto.substring(0, n).trimEnd(), x, y, p)
                    y += alturaLinea - p.textSize
                    resto = resto.substring(n)
                }
            }
        }
        fun campo(etiqueta: String, valor: String) {
            sitio(16f)
            y += 10f
            c.drawText(etiqueta, m, y, pSuave)
            y -= 10f
            parrafo(valor.ifBlank { HUECO }, pTexto, x = m + 130f, w = util - 130f)
            y += 3f
        }

        nueva()
        parrafo("Acta de incorporación de evidencias digitales", pTitulo)
        y += 8f
        campo("Diligencias / atestado", acta.referencia)
        campo("Lugar", acta.lugar)
        campo("Actuante", acta.actuante)
        campo("Generada", "${fecha(ahora)} (${husoHorario(ahora)}, hora del dispositivo)")
        campo("Dispositivo", "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}, INDAGA ${BuildConfig.VERSION_NAME}")
        if (acta.descripcion.isNotBlank()) campo("Descripción", acta.descripcion)
        y += 8f
        parrafo(
            "Se relacionan ${acta.evidencias.size} archivo(s) incorporados con la aplicación INDAGA. De cada uno se " +
                "calculó la huella SHA-256 en el momento de incorporarlo, sobre el archivo tal y como se recibió, y se " +
                "guardó una copia sin modificar. Cualquier alteración posterior del archivo produce una huella distinta, " +
                "por lo que puede comprobarse recalculándola (en el paquete se incluye SHA256SUMS.txt). Las horas son las " +
                "del reloj del dispositivo y no constituyen un sellado de tiempo cualificado. Las fechas de los metadatos " +
                "(EXIF) son datos del propio archivo y no se han comprobado.",
            pTexto,
        )
        y += 10f

        acta.evidencias.forEachIndexed { i, e ->
            val f = repo.archivo(acta, e)
            val esImagen = e.mime.startsWith("image/")
            val miniatura = if (esImagen) runCatching {
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.path, o)
                var s = 1
                while (o.outWidth / (s * 2) >= 220 && o.outHeight / (s * 2) >= 220) s *= 2
                BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
            }.getOrNull() else null

            sitio(if (miniatura != null) 120f else 70f)
            c.drawLine(m, y, ancho - m, y, pLinea)
            y += 8f
            val inicio = y
            val xTexto = if (miniatura != null) m + 112f else m
            val wTexto = util - (xTexto - m)
            parrafo("${i + 1}. ${e.nombreOriginal}", pSub, x = xTexto, w = wTexto)
            parrafo(
                "${e.mime} · ${tamano(e.bytes)} · ${e.origen}\nIncorporado: ${fecha(e.incorporada)}" +
                    (if (esImagen) fechaExif(f)?.let { "\nFecha en metadatos (EXIF): $it" } ?: "" else "") +
                    (if (e.nota.isNotBlank()) "\nContexto: ${e.nota}" else ""),
                pTexto, x = xTexto, w = wTexto,
            )
            y += 2f
            parrafo("SHA-256: ${e.sha256}", pMono, x = xTexto, w = wTexto)
            if (miniatura != null) {
                val lado = 100f
                val esc = minOf(lado / miniatura.width, lado / miniatura.height)
                val w = miniatura.width * esc; val h = miniatura.height * esc
                c.drawBitmap(miniatura, null, RectF(m, inicio, m + w, inicio + h), null)
                y = maxOf(y, inicio + h)
                miniatura.recycle()
            }
            y += 10f
        }

        sitio(110f)
        y += 18f
        parrafo("Firma del actuante: $HUECO", pTexto)
        y += 40f
        parrafo("Observaciones: $HUECO", pTexto)
        pie()
        cerrar()
    }
}
