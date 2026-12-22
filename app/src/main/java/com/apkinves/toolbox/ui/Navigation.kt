package com.apkinves.toolbox.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.apkinves.toolbox.BuildConfig
import com.apkinves.toolbox.R
import com.apkinves.toolbox.core.remote.AppStatus
import com.apkinves.toolbox.core.remote.AppStatusClient
import com.apkinves.toolbox.features.apkanalyzer.ApkAnalyzerScreen
import com.apkinves.toolbox.features.atmfinder.AtmFinderScreen
import com.apkinves.toolbox.features.batchquery.BatchQueryScreen
import com.apkinves.toolbox.features.btscan.BtScanScreen
import com.apkinves.toolbox.features.casegraph.CaseGraphScreen
import com.apkinves.toolbox.features.cidr.CidrScreen
import com.apkinves.toolbox.features.currency.CurrencyScreen
import com.apkinves.toolbox.features.cve.CveScreen
import com.apkinves.toolbox.features.directory.DirectoryScreen
import com.apkinves.toolbox.features.emailverify.EmailVerifyScreen
import com.apkinves.toolbox.features.encoder.EncoderScreen
import com.apkinves.toolbox.features.exif.ExifScreen
import com.apkinves.toolbox.features.filehash.FileHashScreen
import com.apkinves.toolbox.features.filetype.FileTypeScreen
import com.apkinves.toolbox.features.freqbands.FreqBandsScreen
import com.apkinves.toolbox.features.geoutils.GeoUtilsScreen
import com.apkinves.toolbox.features.hash.HashScreen
import com.apkinves.toolbox.features.httpcodes.HttpCodesScreen
import com.apkinves.toolbox.features.history.HistoryScreen
import com.apkinves.toolbox.features.iban.ValidatorsScreen
import com.apkinves.toolbox.features.imageforensics.ImageForensicsScreen
import com.apkinves.toolbox.features.localnet.LocalNetScreen
import com.apkinves.toolbox.features.mediameta.MediaMetaScreen
import com.apkinves.toolbox.features.morse.MorseScreen
import com.apkinves.toolbox.features.nettools.NetToolsScreen
import com.apkinves.toolbox.features.nfc.NfcScreen
import com.apkinves.toolbox.features.password.PasswordScreen
import com.apkinves.toolbox.features.pdfmeta.PdfMetaScreen
import com.apkinves.toolbox.features.phoneprefix.PhonePrefixScreen
import com.apkinves.toolbox.features.privacycheck.PrivacyCheckScreen
import com.apkinves.toolbox.features.qcodes.QCodesScreen
import com.apkinves.toolbox.features.qrscan.QrScanScreen
import com.apkinves.toolbox.features.reverseimg.ReverseImageScreen
import com.apkinves.toolbox.features.rss.RssScreen
import com.apkinves.toolbox.features.servicehealth.ServiceHealthScreen
import com.apkinves.toolbox.features.settings.SettingsScreen
import com.apkinves.toolbox.features.textdiff.TextDiffScreen
import com.apkinves.toolbox.features.textextractor.TextExtractorScreen
import com.apkinves.toolbox.features.traceroute.TracerouteScreen
import com.apkinves.toolbox.features.unified.UnifiedQueryScreen
import com.apkinves.toolbox.features.urlexpander.UrlExpanderScreen
import com.apkinves.toolbox.features.username.UsernameCheckScreen
import com.apkinves.toolbox.features.vindecoder.VinDecoderScreen
import com.apkinves.toolbox.features.watchlist.WatchlistScreen
import com.apkinves.toolbox.features.wifirange.WifiRangeScreen
import com.apkinves.toolbox.features.wifiscan.WifiScanScreen

object Routes {
    const val HOME = "home"
    const val UNIFIED = "unified"
    const val DIRECTORY = "directory"
    const val EVIDENCE = "evidence"
    const val TIME = "time"
    const val OCR = "ocr"
    const val NAME_GENERATOR = "name_generator"
    const val CHULETAS = "chuletas"
    const val WALLET = "wallet"
    const val BATCH_QUERY = "batch_query"
    const val TRACEROUTE = "traceroute"
    const val CIDR = "cidr"
    const val HASH = "hash"
    const val ENCODER = "encoder"
    const val PASSWORD = "password"
    const val HISTORY = "history"

    const val RSS = "rss"
    const val VALIDATORS = "validators"
    const val PHONE_PREFIX = "phone_prefix"
    const val ATM_FINDER = "atm_finder"
    const val EMAIL_VERIFY = "email_verify"

    const val FILE_TYPE = "file_type"
    const val FILE_HASH = "file_hash"
    const val EXIF = "exif"
    const val PDF_META = "pdf_meta"

    const val LOCAL_NET = "local_net"
    const val WIFI_SCAN = "wifi_scan"
    const val BT_SCAN = "bt_scan"
    const val NFC = "nfc"
    const val APK_ANALYZER = "apk_analyzer"

    const val GEO_UTILS = "geo_utils"
    const val HTTP_CODES = "http_codes"
    const val FREQ_BANDS = "freq_bands"
    const val WIFI_RANGE = "wifi_range"
    const val REVERSE_IMG = "reverse_img"
    const val NET_TOOLS = "net_tools"
    const val PRIVACY_CHECK = "privacy_check"
    const val WATCHLIST = "watchlist"
    const val QR_SCAN = "qr_scan"
    const val CVE = "cve"
    const val USERNAME_CHECK = "username_check"
    const val CURRENCY = "currency"
    const val QCODES = "qcodes"
    const val URL_EXPANDER = "url_expander"
    const val TEXT_EXTRACTOR = "text_extractor"
    const val MORSE = "morse"
    const val VIN_DECODER = "vin_decoder"
    const val TEXT_DIFF = "text_diff"
    const val IMAGE_FORENSICS = "image_forensics"
    const val MEDIA_META = "media_meta"
    const val SERVICE_HEALTH = "service_health"
    const val SETTINGS = "settings"
    const val CASE_GRAPH = "case_graph"
}

data class ToolEntry(val route: String, val title: String, val description: String, val category: String)

private const val CAT_DENUNCIA = "Atender una denuncia"
private const val CAT_DINERO = "Dinero"
private const val CAT_PERSONAS = "Personas y cuentas"
private const val CAT_WEB = "Web, dominios e IP"
private const val CAT_ARCHIVOS = "Archivos e imágenes"
private const val CAT_CASO = "El caso"
private const val CAT_UTILIDADES = "Utilidades"
private const val CAT_LABORATORIO = "Laboratorio (sensores del móvil)"

/**
 * Grupos de la portada, por TAREA (lo que el investigador tiene entre manos),
 * no por tipo técnico. El orden es el de la portada.
 */
val CATEGORIAS = listOf(
    CAT_DENUNCIA to "Primeros pasos, evidencias y a quién requerir",
    CAT_DINERO to "IBAN, tarjetas, wallets y cajeros",
    CAT_PERSONAS to "Teléfonos, correos, usuarios e imágenes",
    CAT_WEB to "Quién está detrás de una web o una IP",
    CAT_ARCHIVOS to "Metadatos, manipulación y huellas",
    CAT_CASO to "Lo consultado, correlaciones y nombre de la operación",
    CAT_UTILIDADES to "Conversores, códigos y referencias",
    CAT_LABORATORIO to "WiFi, Bluetooth, NFC, red local y APK",
)

val TOOLS = listOf(
    ToolEntry(Routes.UNIFIED, "Info Dominios Web", "WHOIS, DNS, hosting, puertos, SSL, subdominios, tecnologías, email, listas negras, dominios parecidos, fraude/scam, dorks y más", CAT_WEB),
    ToolEntry(Routes.CHULETAS, "Chuletas por delito", "Qué preguntar, qué hacer ya, qué conservar y a quién pedir, paso a paso", CAT_DENUNCIA),
    ToolEntry(Routes.DIRECTORY, "¿A quién requerir?", "Canal, plazos de conservación y requisitos de plataformas, exchanges, operadoras y bancos + petición de conservación lista para enviar", CAT_DENUNCIA),
    ToolEntry(Routes.EVIDENCE, "Captura de evidencias", "Fotos, capturas y archivos con su huella SHA-256 y hora, acta en PDF y paquete ZIP para adjuntar a las diligencias", CAT_DENUNCIA),
    ToolEntry(Routes.OCR, "Datos de una captura", "Lee una captura o foto en el propio móvil y saca IBAN, wallets, teléfonos, correos y enlaces", CAT_DENUNCIA),
    ToolEntry(Routes.TIME, "Hora y zona horaria", "Unix, UTC, Península y Canarias con el cambio de hora bien aplicado, y tiempo entre dos horas", CAT_DENUNCIA),
    ToolEntry(Routes.NAME_GENERATOR, "Generador de nombres para operaciones", "Palabra por temática traducida a un idioma poco habitual, + traductor libre", CAT_CASO),
    ToolEntry(Routes.HISTORY, "Historial / Caso", "Consultas guardadas, exportación PDF/JSON/CSV con hash de custodia", CAT_CASO),
    ToolEntry(Routes.CASE_GRAPH, "Correlación de casos", "IPs y dominios que se repiten entre distintas consultas guardadas", CAT_CASO),
    ToolEntry(Routes.WATCHLIST, "Vigilancia", "Avisos si cambia una web o aparecen subdominios nuevos", CAT_WEB),
    ToolEntry(Routes.BATCH_QUERY, "Consulta por lotes", "Varios dominios/IPs a la vez, informe combinado", CAT_WEB),

    ToolEntry(Routes.EMAIL_VERIFY, "Verificador de email", "Sintaxis, MX, permutador de direcciones y analizador de cabeceras", CAT_PERSONAS),
    ToolEntry(Routes.URL_EXPANDER, "Expansor de enlaces", "Sigue redirecciones de bit.ly/tinyurl/etc. sin abrirlos", CAT_WEB),

    ToolEntry(Routes.CIDR, "Calculadora CIDR", "Rango, máscara, hosts usables", CAT_WEB),
    ToolEntry(Routes.NET_TOOLS, "Ping y puertos", "¿Responde el destino y con qué latencia? Ping y conexión TCP en crudo", CAT_WEB),
    ToolEntry(Routes.PRIVACY_CHECK, "Qué expone tu conexión", "IP pública, ISP, DNS en uso", CAT_UTILIDADES),

    ToolEntry(Routes.PHONE_PREFIX, "Prefijo telefónico", "País por prefijo internacional", CAT_PERSONAS),
    ToolEntry(Routes.USERNAME_CHECK, "Buscador de username", "¿Existe ese usuario en otras plataformas?", CAT_PERSONAS),
    ToolEntry(Routes.REVERSE_IMG, "Búsqueda inversa de imágenes", "Con una foto del móvil o una URL: Yandex, Google Lens, TinEye", CAT_PERSONAS),

    ToolEntry(Routes.VALIDATORS, "Validadores", "Tarjeta (Luhn+BIN), IBAN (+lista de países), NIF/NIE/CIF", CAT_DINERO),
    ToolEntry(Routes.ATM_FINDER, "Cajeros cercanos", "Mapa explorable + proximidad (OpenStreetMap)", CAT_DINERO),
    ToolEntry(Routes.WALLET, "Consulta de wallet", "Saldo, movimientos y fechas de una dirección BTC, Ethereum, TRON o TON (con USDT)", CAT_DINERO),
    ToolEntry(Routes.CURRENCY, "Divisas y cripto", "Euros a USD, USDT, USDC, BTC y ETH en una fecha concreta, para cuantificar el perjuicio", CAT_DENUNCIA),

    ToolEntry(Routes.HASH, "Hashes", "MD5, SHA-1, SHA-256 y SHA-512 de un texto, o comparar dos archivos byte a byte", CAT_ARCHIVOS),
    ToolEntry(Routes.ENCODER, "Encoder/Decoder", "Base64, Hex, URL, JWT", CAT_UTILIDADES),
    ToolEntry(Routes.PASSWORD, "Contraseñas", "Generador + medidor de fortaleza + filtraciones (HIBP)", CAT_UTILIDADES),
    ToolEntry(Routes.QR_SCAN, "Escáner QR", "Lee códigos QR/barras y analiza el contenido", CAT_UTILIDADES),
    ToolEntry(Routes.CVE, "Vulnerabilidades (CVE)", "Busca por tecnología/versión en la NVD del NIST", CAT_WEB),

    ToolEntry(Routes.FILE_TYPE, "Tipo de archivo real", "Detecta por cabecera binaria", CAT_ARCHIVOS),
    ToolEntry(Routes.EXIF, "Metadatos EXIF", "Cámara, fecha, ubicación GPS + dirección aproximada", CAT_ARCHIVOS),
    ToolEntry(Routes.PDF_META, "Metadatos PDF", "Autor, creador, fechas ocultas", CAT_ARCHIVOS),
    ToolEntry(Routes.MEDIA_META, "Metadatos audio/vídeo", "Título, artista, duración, resolución, GPS si lo incluye", CAT_ARCHIVOS),
    ToolEntry(Routes.IMAGE_FORENSICS, "Análisis de manipulación (ELA)", "Detecta zonas recomprimidas de forma distinta en un JPEG", CAT_ARCHIVOS),

    ToolEntry(Routes.LOCAL_NET, "Red local", "Dispositivos activos en tu WiFi", CAT_LABORATORIO),
    ToolEntry(Routes.WIFI_SCAN, "WiFi cercanas", "Redes visibles + detector de evil twin (pide ubicación)", CAT_LABORATORIO),
    ToolEntry(Routes.BT_SCAN, "Bluetooth cercano", "Dispositivos BT alrededor (pide permiso)", CAT_LABORATORIO),
    ToolEntry(Routes.NFC, "Lector NFC", "Lee tags/tarjetas NFC", CAT_LABORATORIO),
    ToolEntry(Routes.APK_ANALYZER, "Analizador de APK", "Permisos y firma de un .apk elegido", CAT_LABORATORIO),

    ToolEntry(Routes.GEO_UTILS, "Utilidades geográficas", "Decimal↔DMS, país por TLD, orto/ocaso y fase lunar, Plus Codes", CAT_UTILIDADES),
    ToolEntry(Routes.HTTP_CODES, "Referencias", "Códigos HTTP, código Q, Morse, bandas de frecuencia y alcance WiFi", CAT_UTILIDADES),
    ToolEntry(Routes.VIN_DECODER, "Decodificador VIN", "Fabricante, país y año de un número de bastidor", CAT_UTILIDADES),
    ToolEntry(Routes.TEXT_EXTRACTOR, "Extractor de enlaces/emails/teléfonos", "Saca esos datos de un texto pegado", CAT_UTILIDADES),
    ToolEntry(Routes.TEXT_DIFF, "Comparador de textos", "Diferencias línea a línea entre dos versiones", CAT_UTILIDADES),
    ToolEntry(Routes.SETTINGS, "Ajustes", "Proxy SOCKS5 / Tor y estado de los servicios externos que usa la app", CAT_UTILIDADES),
)

@Composable
fun ToolboxApp() {
    var status by remember { mutableStateOf<AppStatus?>(null) }
    // Si se llega desde «Compartir», no se hace esperar la animación de inicio.
    var showSplash by remember {
        mutableStateOf(com.apkinves.toolbox.core.util.Compartido.archivos.isEmpty() && com.apkinves.toolbox.core.util.Compartido.texto == null)
    }

    LaunchedEffect(Unit) {
        status = AppStatusClient.fetch()
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(2000)
        showSplash = false
    }

    if (showSplash) {
        SplashScreen()
        return
    }

    val current = status
    val blocked = current != null && (!current.enabled || (current.minVersionCode > 0 && BuildConfig.VERSION_CODE < current.minVersionCode))

    if (blocked) {
        BlockedScreen(current!!.message.ifBlank { "Esta versión de Indaga ya no está disponible. Actualiza a la última versión." })
    } else {
        ToolboxNavigation()
    }
}

@Composable
private fun BlockedScreen(message: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("INDAGA", style = MaterialTheme.typography.headlineSmall)
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp, bottom = 16.dp),
        )
        Button(onClick = {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/JSimal/indaga/releases"))
            runCatching { context.startActivity(intent) }
        }) { Text("Ir a la página de descargas") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ToolboxNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val currentTitle = if (currentRoute.startsWith("ficha/")) "Ficha del dato"
    else TOOLS.firstOrNull { it.route == currentRoute }?.title ?: "Indaga"
    val context = androidx.compose.ui.platform.LocalContext.current
    val recentToolsRepo = remember { com.apkinves.toolbox.data.RecentToolsRepository(context) }

    LaunchedEffect(currentRoute) {
        if (currentRoute != Routes.HOME && !currentRoute.startsWith("ficha/")) recentToolsRepo.recordVisit(currentRoute)
    }

    // «Compartir → INDAGA»: archivos a Captura de evidencias, texto a «¿Qué tienes?».
    val compartido = com.apkinves.toolbox.core.util.Compartido
    LaunchedEffect(compartido.archivos.size, compartido.texto) {
        if (compartido.archivos.isNotEmpty() && navController.currentDestination?.route != Routes.EVIDENCE) {
            navController.navigate(Routes.EVIDENCE) { launchSingleTop = true }
        }
        compartido.texto?.let { t ->
            compartido.texto = null
            com.apkinves.toolbox.core.util.NavPrefill.dejar(Routes.HOME, t)
            navController.popBackStack(Routes.HOME, inclusive = true)
            navController.navigate(Routes.HOME)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (currentRoute == Routes.HOME) "INDAGA" else currentTitle,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    if (currentRoute != Routes.HOME) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(painterResource(R.drawable.ic_back), contentDescription = "Volver")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { com.apkinves.toolbox.ui.theme.ThemePreference.cycle(context) }) {
                        Icon(
                            painterResource(com.apkinves.toolbox.ui.theme.ThemePreference.icon()),
                            contentDescription = com.apkinves.toolbox.ui.theme.ThemePreference.label() + ". Toca para cambiarlo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                ),
            )
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.HOME) { HomeScreen(navController) }
            composable("ficha/{valor}") { entrada ->
                com.apkinves.toolbox.features.ficha.FichaDatoScreen(
                    valor = entrada.arguments?.getString("valor").orEmpty(),
                    onAbrirRuta = { navController.navigate(it) },
                )
            }
            composable(Routes.UNIFIED) { UnifiedQueryScreen(navController) }
            composable(Routes.DIRECTORY) { DirectoryScreen() }
            composable(Routes.WALLET) { com.apkinves.toolbox.features.wallet.WalletScreen() }
            composable(Routes.CHULETAS) { com.apkinves.toolbox.features.chuletas.ChuletasScreen(onAbrirHerramienta = { ruta -> navController.navigate(ruta) }) }
            composable(Routes.TIME) { com.apkinves.toolbox.features.time.TimeScreen() }
            composable(Routes.EVIDENCE) {
                com.apkinves.toolbox.features.evidence.EvidenceScreen(onLeerDatos = { uri ->
                    com.apkinves.toolbox.core.util.NavPrefill.dejar(Routes.OCR, uri.toString())
                    navController.navigate(Routes.OCR)
                })
            }
            composable(Routes.NAME_GENERATOR) { com.apkinves.toolbox.features.namegen.NameGeneratorScreen() }
            composable(Routes.OCR) { com.apkinves.toolbox.features.ocr.OcrScreen(onAbrir = { ruta -> navController.navigate(ruta) }) }
            composable(Routes.BATCH_QUERY) { BatchQueryScreen() }
            composable(Routes.CIDR) { CidrScreen() }
            composable(Routes.HASH) { com.apkinves.toolbox.ui.common.Pestanas(listOf("Texto" to { HashScreen() }, "Comparar archivos" to { FileHashScreen() })) }
            composable(Routes.ENCODER) { EncoderScreen() }
            composable(Routes.PASSWORD) { PasswordScreen() }
            composable(Routes.HISTORY) { HistoryScreen() }
            composable(Routes.CASE_GRAPH) { CaseGraphScreen() }
            composable(Routes.SETTINGS) { com.apkinves.toolbox.ui.common.Pestanas(listOf("Proxy / Tor" to { SettingsScreen() }, "Estado de servicios" to { ServiceHealthScreen() })) }

            composable(Routes.CVE) { CveScreen() }
            composable(Routes.RSS) { RssScreen() }
            composable(Routes.USERNAME_CHECK) { UsernameCheckScreen() }
            composable(Routes.VALIDATORS) { ValidatorsScreen() }
            composable(Routes.PHONE_PREFIX) { PhonePrefixScreen() }
            composable(Routes.ATM_FINDER) { AtmFinderScreen() }
            composable(Routes.EMAIL_VERIFY) { EmailVerifyScreen() }
            composable(Routes.CURRENCY) { CurrencyScreen() }
            composable(Routes.URL_EXPANDER) { UrlExpanderScreen() }

            composable(Routes.FILE_TYPE) { FileTypeScreen() }
            composable(Routes.EXIF) { ExifScreen() }
            composable(Routes.PDF_META) { PdfMetaScreen() }
            composable(Routes.MEDIA_META) { MediaMetaScreen() }
            composable(Routes.IMAGE_FORENSICS) { ImageForensicsScreen() }

            composable(Routes.LOCAL_NET) { LocalNetScreen() }
            composable(Routes.WIFI_SCAN) { WifiScanScreen() }
            composable(Routes.BT_SCAN) { BtScanScreen() }
            composable(Routes.NFC) { NfcScreen() }
            composable(Routes.APK_ANALYZER) { ApkAnalyzerScreen() }

            composable(Routes.GEO_UTILS) { GeoUtilsScreen() }
            composable(Routes.HTTP_CODES) {
                com.apkinves.toolbox.ui.common.Pestanas(listOf("Códigos HTTP" to { HttpCodesScreen() }, "Código Q" to { QCodesScreen() }, "Morse" to { MorseScreen() }, "Bandas" to { FreqBandsScreen() }, "Alcance WiFi" to { WifiRangeScreen() }))
            }
            composable(Routes.REVERSE_IMG) { ReverseImageScreen() }
            composable(Routes.NET_TOOLS) { com.apkinves.toolbox.ui.common.Pestanas(listOf("Latencia" to { TracerouteScreen() }, "Ping y TCP" to { NetToolsScreen() })) }
            composable(Routes.PRIVACY_CHECK) { PrivacyCheckScreen() }
            composable(Routes.WATCHLIST) { WatchlistScreen() }
            composable(Routes.QR_SCAN) { QrScanScreen() }
            composable(Routes.VIN_DECODER) { VinDecoderScreen() }
            composable(Routes.TEXT_EXTRACTOR) { TextExtractorScreen() }
            composable(Routes.TEXT_DIFF) { TextDiffScreen() }
        }
    }
}

@Composable
private fun HomeScreen(navController: NavHostController) {
    HomeScreenContent(
        tools = TOOLS,
        onToolClick = { route -> navController.navigate(route) },
    )
}
