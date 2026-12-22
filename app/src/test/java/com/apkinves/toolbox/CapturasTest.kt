package com.apkinves.toolbox

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performTextInput
import com.apkinves.toolbox.features.directory.DirectoryScreen
import com.apkinves.toolbox.ui.HomeScreenContent
import com.apkinves.toolbox.ui.TOOLS
import com.apkinves.toolbox.ui.theme.ToolboxThemeFijo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * No comprueba nada: genera capturas de pantallas clave en claro y oscuro
 * para revisar el diseño sin emulador. Salida en app/build/capturas/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h1500dp-xhdpi")
class CapturasTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun guardar(nombre: String) {
        compose.waitForIdle()
        // captureToImage() necesita PixelCopy, que Robolectric no tiene:
        // se dibuja la vista raíz directamente en un Bitmap.
        val vista = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(vista.width, vista.height, Bitmap.Config.ARGB_8888)
        vista.draw(android.graphics.Canvas(bmp))
        val dir = File("build/capturas").apply { mkdirs() }
        File(dir, "$nombre.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun portada(oscuro: Boolean, texto: String?, nombre: String) {
        compose.setContent {
            ToolboxThemeFijo(oscuro) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HomeScreenContent(TOOLS, entradasCaso = emptyList()) {}
                }
            }
        }
        if (texto != null) compose.onNode(hasSetTextAction()).performTextInput(texto)
        compose.mainClock.advanceTimeBy(1500)
        guardar(nombre)
    }

    @Test fun portadaOscura() = portada(true, null, "portada_oscura")
    @Test fun portadaClara() = portada(false, null, "portada_clara")
    @Test fun ibanOscuro() = portada(true, "ES91 2100 0418 4502 0005 1332", "iban_oscuro")
    @Test fun telefonoClaro() = portada(false, "612 345 678", "telefono_claro")
    @Test fun telefonoTarificacion() = portada(true, "806 123 456", "telefono_806")
    @Test fun walletOscura() = portada(true, "TQn9Y2khEsLJW1ChVWFMSMeRDow5KcbLSE", "wallet_oscura")
    @Test fun sinCoincidencia() = portada(true, "zzzz", "sin_coincidencia")

    @Test fun directorioOscuro() {
        compose.setContent {
            ToolboxThemeFijo(true) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { DirectoryScreen() }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        guardar("directorio_oscuro")
    }
}
