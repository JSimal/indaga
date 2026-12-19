package com.apkinves.toolbox

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

/** Portada con categorías desplegadas, en pantalla alta para ver cabeceras y herramientas juntas. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h2400dp-xxhdpi")
class CapturasCategoriasTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capturar(oscuro: Boolean, nombre: String) {
        compose.setContent {
            ToolboxThemeFijo(oscuro) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { HomeScreenContent(TOOLS) {} }
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithText("Identidad / OSINT personal").performClick()
        compose.onNodeWithText("General").performClick()
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        val vista = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(vista.width, vista.height, Bitmap.Config.ARGB_8888)
        vista.draw(android.graphics.Canvas(bmp))
        File("build/capturas").mkdirs()
        File("build/capturas/$nombre.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun categoriasOscuro() = capturar(true, "categorias_oscuro")
    @Test fun categoriasClaro() = capturar(false, "categorias_claro")
}
