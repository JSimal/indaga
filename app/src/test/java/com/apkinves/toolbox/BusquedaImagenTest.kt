package com.apkinves.toolbox

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import com.apkinves.toolbox.core.net.BusquedaImagen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BusquedaImagenTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    /** Foto «de móvil»: JPEG con GPS, marca y modelo en el EXIF. */
    private fun fotoConGps(): File {
        val f = File(ctx.cacheDir, "original.jpg")
        val bmp = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(30, 120, 200)) }
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        ExifInterface(f.absolutePath).apply {
            setLatLong(40.4168, -3.7038)
            setAttribute(ExifInterface.TAG_MAKE, "MarcaDelMovil")
            setAttribute(ExifInterface.TAG_MODEL, "ModeloDelMovil")
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:12:01 10:00:00")
            saveAttributes()
        }
        assertTrue("el original de prueba debe llevar GPS", ExifInterface(f.absolutePath).latLong != null)
        return f
    }

    @Test fun laCopiaQueSeEnviaNoLlevaMetadatos() {
        val limpia = BusquedaImagen.limpiar(ctx, Uri.fromFile(fotoConGps()))
        val exif = ExifInterface(limpia.absolutePath)
        assertNull("GPS", exif.latLong)
        assertNull("marca", exif.getAttribute(ExifInterface.TAG_MAKE))
        assertNull("modelo", exif.getAttribute(ExifInterface.TAG_MODEL))
        assertNull("fecha", exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
        assertTrue(limpia.length() > 0)
    }

    @Test fun lasImagenesGrandesSeReducen() {
        val f = File(ctx.cacheDir, "grande.png")
        Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, f.outputStream())
        val limpia = BusquedaImagen.limpiar(ctx, Uri.fromFile(f))
        val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(limpia.absolutePath, o)
        assertTrue("${o.outWidth}x${o.outHeight}", maxOf(o.outWidth, o.outHeight) <= BusquedaImagen.LADO_MAX)
    }

    @Test fun leeLaRespuestaDeYandex() {
        val json = """{"cnt":"pageview_candidate","blocks":[{"name":{"block":"b-page_type_search-by-image__link"},
            "params":{"originalImageUrl":"https://avatars.mds.yandex.net/x/orig","cbirId":"6525405/eNwQJgJSMxja2_TKmqvvEw9687","bundles":[]},"html":""}]}"""
        val id = BusquedaImagen.cbirIdDeYandex(json)
        assertEquals("6525405/eNwQJgJSMxja2_TKmqvvEw9687", id)
        assertEquals(
            "https://yandex.com/images/search?rpt=imageview&cbir_id=6525405%2FeNwQJgJSMxja2_TKmqvvEw9687",
            BusquedaImagen.urlResultadosYandex(id!!),
        )
    }

    @Test fun siYandexCambiaElFormatoNoRevienta() {
        assertNull(BusquedaImagen.cbirIdDeYandex("""{"error":"captcha"}"""))
        assertNull(BusquedaImagen.cbirIdDeYandex("<html>captcha</html>"))
    }
}
