package com.apkinves.toolbox

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performTextInput
import com.apkinves.toolbox.features.iban.ValidatorsScreen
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

/** Texto al 200 % (Ajustes de Android › Tamaño de fuente): nada debe cortarse ni solaparse (WCAG 1.4.4). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h1800dp-xhdpi", fontScale = 2.0f)
class CapturasLetraGrandeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capturar(nombre: String, texto: String? = null, pantalla: @Composable () -> Unit) {
        compose.setContent {
            ToolboxThemeFijo(true) { Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { pantalla() } }
        }
        if (texto != null) compose.onNode(hasSetTextAction()).performTextInput(texto)
        compose.mainClock.advanceTimeBy(1500)
        compose.waitForIdle()
        val vista = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(vista.width, vista.height, Bitmap.Config.ARGB_8888)
        vista.draw(android.graphics.Canvas(bmp))
        File("build/capturas").mkdirs()
        File("build/capturas/$nombre.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun portada() = capturar("grande_portada", "ES91 2100 0418 4502 0005 1332") { HomeScreenContent(TOOLS, entradasCaso = emptyList()) {} }
    @Test fun validadores() = capturar("grande_validadores") { ValidatorsScreen() }
}
