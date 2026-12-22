package com.apkinves.toolbox

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.apkinves.toolbox.core.util.NavPrefill
import com.apkinves.toolbox.features.cidr.CidrScreen
import com.apkinves.toolbox.features.time.TimeScreen
import com.apkinves.toolbox.features.ocr.OcrScreen
import com.apkinves.toolbox.features.namegen.NameGeneratorScreen
import com.apkinves.toolbox.features.chuletas.ChuletasScreen
import com.apkinves.toolbox.features.wallet.WalletScreen
import com.apkinves.toolbox.ui.common.Pestanas
import com.apkinves.toolbox.features.httpcodes.HttpCodesScreen
import com.apkinves.toolbox.features.qcodes.QCodesScreen
import com.apkinves.toolbox.features.encoder.EncoderScreen
import com.apkinves.toolbox.features.geoutils.GeoUtilsScreen
import com.apkinves.toolbox.features.iban.ValidatorsScreen
import com.apkinves.toolbox.features.password.PasswordScreen
import com.apkinves.toolbox.features.settings.SettingsScreen
import com.apkinves.toolbox.features.unified.UnifiedQueryScreen
import com.apkinves.toolbox.features.username.UsernameCheckScreen
import com.apkinves.toolbox.features.watchlist.WatchlistScreen
import com.apkinves.toolbox.ui.theme.ToolboxThemeFijo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Capturas de pantallas sueltas para revisar el tema en todas (salida en app/build/capturas/). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h1500dp-xhdpi")
class CapturasPantallasTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capturar(nombre: String, oscuro: Boolean = true, pantalla: @Composable () -> Unit) {
        compose.setContent {
            ToolboxThemeFijo(oscuro) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { pantalla() }
            }
        }
        compose.mainClock.advanceTimeBy(800)
        compose.waitForIdle()
        val vista = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(vista.width, vista.height, Bitmap.Config.ARGB_8888)
        vista.draw(android.graphics.Canvas(bmp))
        val dir = File("build/capturas").apply { mkdirs() }
        File(dir, "$nombre.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun infoDominios() { NavPrefill.dejar("unified", "ejemplo.es"); capturar("p_info_dominios") { UnifiedQueryScreen() } }
    @Test fun validadores() { NavPrefill.dejar("validators", "ES9121000418450200051332"); capturar("p_validadores", oscuro = false) { ValidatorsScreen() } }
    @Test fun ajustes() = capturar("p_ajustes") { SettingsScreen() }
    @Test fun contrasenas() = capturar("p_contrasenas") { PasswordScreen() }
    @Test fun encoder() = capturar("p_encoder", oscuro = false) { EncoderScreen() }
    @Test fun geo() = capturar("p_geo") { GeoUtilsScreen() }
    @Test fun usuario() = capturar("p_usuario") { UsernameCheckScreen() }
    @Test fun cidr() = capturar("p_cidr") { CidrScreen() }
    @Test fun chuletas() = capturar("p_chuletas") { ChuletasScreen() }
    @Test fun chuletaCripto() = capturar("p_chuleta_cripto", oscuro = false) { ChuletasScreen(inicial = "inversion_cripto") }
    @Test fun ocr() = capturar("p_ocr") {
        OcrScreen(textoInicial = "Bizum enviado a +34 612 345 678\nIBAN ES91 2100 0418 4502 0005 1332\nEnvía USDT a TQn9Y2khEsLJW1ChVWFMSMeRDow5KcbLSE\nMás info: https://cripto-invest.example.com")
    }
    @Test fun nombresOperacion() = capturar("p_nombres_operacion") { NameGeneratorScreen() }
    @Test fun filtraciones() = capturar("p_filtraciones") {
        androidx.compose.foundation.layout.Column(
            androidx.compose.ui.Modifier.padding(16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            com.apkinves.toolbox.ui.common.FiltracionesContenido("adobe.com", Result.success(listOf(
                com.apkinves.toolbox.core.net.FiltracionesClient.Filtracion("Adobe", "2013-10-04", 152445165,
                    listOf("Email addresses", "Password hints", "Passwords", "Usernames"), true))))
            com.apkinves.toolbox.ui.common.FiltracionesContenido("empresa-ejemplo.es", Result.success(emptyList()))
            com.apkinves.toolbox.ui.common.FiltracionesContenido("otra-ejemplo.es", null)
        }
    }
    @Test fun verificarEmail() = capturar("p_verificar_email") { com.apkinves.toolbox.features.emailverify.EmailVerifyScreen() }
    @Test fun expansorOpsec() = capturar("p_expansor_opsec") { com.apkinves.toolbox.features.urlexpander.UrlExpanderScreen() }
    @Test fun vigilanciaOpsec() = capturar("p_vigilancia_opsec") { com.apkinves.toolbox.features.watchlist.WatchlistScreen() }
    @Test fun ficha() = capturar("p_ficha") {
        val d = com.apkinves.toolbox.core.util.IdentifierDetector.detectar("203.0.113.7")
        com.apkinves.toolbox.features.ficha.FichaContenido(
            detecciones = d,
            bloques = listOf(listOf(
                com.apkinves.toolbox.core.ficha.Bloque("Qué es", emptyList()),
                com.apkinves.toolbox.core.ficha.Bloque("Proveedor y ubicación aproximada", listOf("Proveedor" to "Hosting Ejemplo B.V.", "Sistema autónomo" to "AS64500 Ejemplo", "Ubicación (aprox.)" to "Ámsterdam, Holanda Septentrional, Países Bajos", "Tipo" to "Servidor / centro de datos")),
                com.apkinves.toolbox.core.ficha.Bloque("Lo que ya se sabe de esa IP (Shodan)", listOf("Puertos vistos" to "80, 443", "Nombre" to "tienda-ejemplo.com"), pivotes = listOf("tienda-ejemplo.com")),
                com.apkinves.toolbox.core.ficha.Bloque("Registro del dominio", emptyList(), error = "Sin conexión con el servidor (tiempo agotado)"),
            )),
            guardado = true,
            onPivote = {},
            onAccion = {},
        )
    }
    @Test fun busquedaInversa() = capturar("p_busqueda_inversa") { com.apkinves.toolbox.features.reverseimg.ReverseImageScreen() }
    @Test fun hora() { capturar("p_hora", oscuro = false) { TimeScreen() } }
    @Test fun wallet() { NavPrefill.dejar("wallet", "TQn9Y2khEsLJW1ChVWFMSMeRDow5KcbLSE"); capturar("p_wallet") { WalletScreen() } }
    @Test fun referencias() = capturar("p_referencias") { Pestanas(listOf("Códigos HTTP" to { HttpCodesScreen() }, "Código Q" to { QCodesScreen() })) }
    @Test fun vigilancia() = capturar("p_vigilancia") { WatchlistScreen() }
}
