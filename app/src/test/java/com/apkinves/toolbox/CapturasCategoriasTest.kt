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

    private val casoDeEjemplo = listOf(
        com.apkinves.toolbox.data.CaseEntry("1", "Ficha del dato", "ejemplo-tienda.es", "", "", 1_766_400_000_000),
        com.apkinves.toolbox.data.CaseEntry("2", "Consulta de wallet", "TQn9Y2khEsLJW1ChVWFMSMeRDow5KcbLSE", "", "", 1_766_396_400_000),
        com.apkinves.toolbox.data.CaseEntry("3", "Verificador de email", "contacto@ejemplo-tienda.es", "", "", 1_766_392_800_000),
    )

    private fun capturar(oscuro: Boolean, nombre: String, conCaso: Boolean = false) {
        compose.setContent {
            ToolboxThemeFijo(oscuro) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    HomeScreenContent(TOOLS, entradasCaso = if (conCaso) casoDeEjemplo else emptyList()) {}
                }
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        compose.onNodeWithText("Atender una denuncia").performClick()
        compose.onNodeWithText("Dinero").performClick()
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
    @Test fun portadaConCaso() = capturar(true, "portada_caso_activo", conCaso = true)
}
