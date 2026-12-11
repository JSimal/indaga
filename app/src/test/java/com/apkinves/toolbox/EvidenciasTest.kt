package com.apkinves.toolbox

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.apkinves.toolbox.core.util.ActaEvidencias
import com.apkinves.toolbox.data.Acta
import com.apkinves.toolbox.data.EvidenceRepository
import com.apkinves.toolbox.features.evidence.EvidenceScreen
import com.apkinves.toolbox.ui.theme.ToolboxThemeFijo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h1700dp-xhdpi")
class EvidenciasTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val ctx get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun png(color: Int, texto: String): ByteArray {
        val b = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)
        val c = Canvas(b); c.drawColor(color)
        c.drawText(texto, 40f, 240f, Paint().apply { textSize = 48f; this.color = Color.WHITE })
        return ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }

    private fun actaDePrueba(repo: EvidenceRepository): Acta {
        var a = repo.nueva().copy(referencia = "Diligencias 123/2026", lugar = "Puesto de Ejemplo", actuante = "Agente de prueba")
        a = repo.incorporarFlujo(a, png(Color.rgb(20, 60, 110), "Perfil").inputStream(), "Screenshot_perfil.png", "image/png", EvidenceRepository.ORIGEN_ARCHIVO)
        a = repo.incorporarFlujo(a, png(Color.rgb(110, 40, 40), "Chat").inputStream(), "Screenshot_chat.png", "image/png", EvidenceRepository.ORIGEN_ARCHIVO)
        a = repo.incorporarFlujo(a, "hola".byteInputStream(), "nota.txt", "text/plain", EvidenceRepository.ORIGEN_ARCHIVO)
        return repo.guardar(a.copy(evidencias = a.evidencias.mapIndexed { i, e -> if (i == 0) e.copy(nota = "https://ejemplo.social/usuario_x") else e }))
    }

    @Test fun hashSeCalculaSobreLosBytesOriginales() {
        val repo = EvidenceRepository(ctx)
        val a = repo.incorporarFlujo(repo.nueva(), "hola".byteInputStream(), "../../raro:nombre.txt", "text/plain", "x")
        val e = a.evidencias.single()
        assertEquals("b221d9dbb083a7f33428d7c2a3c3198ae925614d70210e28716ccaa7cd4ddb79", e.sha256)
        assertEquals(4L, e.bytes)
        assertEquals("01_raro_nombre.txt", e.archivo) // sin rutas ni caracteres raros
        assertTrue(repo.intacta(a, e))
        repo.archivo(a, e).writeText("adios")
        assertFalse(repo.intacta(a, e))
    }

    @Test fun quitarNoReutilizaNumeros() {
        val repo = EvidenceRepository(ctx)
        var a = repo.incorporarFlujo(repo.nueva(), "a".byteInputStream(), "x.txt", "text/plain", "x")
        a = repo.incorporarFlujo(a, "b".byteInputStream(), "x.txt", "text/plain", "x")
        a = repo.quitar(a, a.evidencias.first())
        a = repo.incorporarFlujo(a, "c".byteInputStream(), "x.txt", "text/plain", "x")
        assertEquals(listOf("02_x.txt", "03_x.txt"), a.evidencias.map { it.archivo })
    }

    @Test fun paqueteConManifiestoYHashes() {
        val repo = EvidenceRepository(ctx)
        val a = actaDePrueba(repo)
        val p = ActaEvidencias.generar(ctx, repo, a) { it.writeText("%PDF de prueba") }
        ZipFile(p.zip).use { z ->
            val nombres = z.entries().toList().map { it.name }
            assertTrue(nombres.containsAll(listOf("acta.pdf", "manifiesto.json", "SHA256SUMS.txt")))
            val sums = z.getInputStream(z.getEntry("SHA256SUMS.txt")).readBytes().toString(Charsets.UTF_8).trim().lines()
            assertEquals(3, sums.size)
            sums.forEach { linea ->
                val (hash, ruta) = linea.split("  ")
                assertEquals(hash, EvidenceRepository.sha256De(z.getInputStream(z.getEntry(ruta))))
            }
        }
        assertEquals(p.sha256, p.zip.inputStream().use { EvidenceRepository.sha256De(it) })
        val guardada = repo.leer(a.id)!!
        assertEquals(p.sha256, guardada.zipSha256)
        assertEquals(3, guardada.evidenciasEnZip)
    }

    @Test fun paginasDelActa() {
        val repo = EvidenceRepository(ctx)
        val paginas = ActaEvidencias.paginasComoImagen(ctx, repo, actaDePrueba(repo))
        assertTrue(paginas.isNotEmpty())
        File("build/capturas").mkdirs()
        paginas.forEachIndexed { i, b -> File("build/capturas/acta_p${i + 1}.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    @Test fun capturaFicha() {
        val repo = EvidenceRepository(ctx)
        val a = actaDePrueba(repo)
        compose.setContent {
            ToolboxThemeFijo(true) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { EvidenceScreen(abrir = a.id) }
            }
        }
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        val vista = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(vista.width, vista.height, Bitmap.Config.ARGB_8888)
        vista.draw(Canvas(bmp))
        File("build/capturas").mkdirs()
        File("build/capturas/evidencias_ficha.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
