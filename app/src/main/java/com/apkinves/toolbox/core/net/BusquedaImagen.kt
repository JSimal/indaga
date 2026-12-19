package com.apkinves.toolbox.core.net

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.URLEncoder

/**
 * Búsqueda inversa con una imagen del móvil (no una URL).
 *
 * Lo que sale del móvil es siempre una COPIA LIMPIA: se decodifica y se vuelve
 * a codificar en JPEG, así que no lleva EXIF (GPS, marca y modelo del móvil,
 * fecha). Una foto de la víctima o del investigador podría llevar su ubicación.
 * Las grandes se reducen a [LADO_MAX], que basta para buscar y sube más rápido.
 *
 * Yandex admite subir la imagen (devuelve un «cbirId» con el que se abren sus
 * resultados en el navegador); se sube por [NetClient], o sea, por el proxy si
 * está activo. Google Lens no tiene subida web estable: la imagen se le pasa a
 * su app con Compartir.
 */
object BusquedaImagen {
    const val LADO_MAX = 1600
    private const val CARPETA = "busqueda_imagen"
    private val json = Json { ignoreUnknownKeys = true }

    /** Copia limpia (sin EXIF, orientación aplicada, reducida) en la caché, lista para compartir o subir. */
    fun limpiar(context: Context, uri: Uri): File {
        val cr = context.contentResolver
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, limites) }
        require(limites.outWidth > 0) { "No es una imagen que se pueda leer" }
        var muestra = 1
        while (maxOf(limites.outWidth, limites.outHeight) / muestra > LADO_MAX * 2) muestra *= 2
        var bmp = cr.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = muestra })
        } ?: error("No se ha podido abrir la imagen")

        // La orientación va en el EXIF que se descarta: se aplica antes a los píxeles.
        val giro = runCatching {
            cr.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrNull() ?: 0f // sin EXIF legible (PNG, captura): no hay giro que aplicar
        if (giro != 0f) bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, Matrix().apply { postRotate(giro) }, true)

        val lado = maxOf(bmp.width, bmp.height)
        if (lado > LADO_MAX) {
            val f = LADO_MAX.toFloat() / lado
            bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * f).toInt(), (bmp.height * f).toInt(), true)
        }
        val dir = File(context.cacheDir, CARPETA).apply { mkdirs() }
        val salida = File(dir, "imagen.jpg")
        salida.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return salida
    }

    /** Sube la copia limpia a Yandex y devuelve la URL de sus resultados. */
    suspend fun subirAYandex(imagen: File): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val peticion = URLEncoder.encode("""{"blocks":[{"block":"b-page_type_search-by-image__link"}]}""", "UTF-8")
            val conn = NetClient.openConnection("https://yandex.com/images/search?rpt=imageview&format=json&request=$peticion")
            val limite = "----indaga" + System.nanoTime()
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
            conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$limite")
            try {
                conn.outputStream.use { o ->
                    o.write("--$limite\r\nContent-Disposition: form-data; name=\"upfile\"; filename=\"imagen.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n".toByteArray())
                    imagen.inputStream().use { it.copyTo(o) }
                    o.write("\r\n--$limite--\r\n".toByteArray())
                }
                if (conn.responseCode !in 200..299) error("Yandex respondió HTTP ${conn.responseCode}")
                val cuerpo = conn.inputStream.bufferedReader().readText()
                val id = cbirIdDeYandex(cuerpo) ?: error("Yandex no ha aceptado la imagen (puede pedir un captcha). Prueba con Compartir.")
                urlResultadosYandex(id)
            } finally {
                conn.disconnect()
            }
        }
    }

    /** El «cbirId» de la respuesta de Yandex, o null si no viene (captcha, cambio de formato…). */
    fun cbirIdDeYandex(respuesta: String): String? = runCatching {
        json.parseToJsonElement(respuesta).jsonObject["blocks"]!!.jsonArray
            .firstNotNullOfOrNull { (it.jsonObject["params"] as? JsonObject)?.get("cbirId")?.jsonPrimitive?.content }
    }.getOrNull()?.takeIf { it.isNotBlank() }

    fun urlResultadosYandex(cbirId: String): String =
        "https://yandex.com/images/search?rpt=imageview&cbir_id=" + URLEncoder.encode(cbirId, "UTF-8")
}
