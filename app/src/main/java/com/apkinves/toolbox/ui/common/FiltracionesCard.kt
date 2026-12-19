package com.apkinves.toolbox.ui.common

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontWeight
import com.apkinves.toolbox.core.net.FiltracionesClient
import com.apkinves.toolbox.core.util.MensajesError
import com.apkinves.toolbox.ui.theme.Radar
import java.text.NumberFormat
import java.util.Locale

/**
 * Tarjeta «Filtraciones conocidas» de un dominio (catálogo público de Have I Been Pwned).
 * Se carga sola al aparecer; en correos gratuitos (gmail…) no se muestra.
 */
@Composable
fun FiltracionesCard(dominio: String) {
    if (!FiltracionesClient.dominioConSentido(dominio)) return
    var estado by remember(dominio) { mutableStateOf<Result<List<FiltracionesClient.Filtracion>>?>(null) }
    LaunchedEffect(dominio) { estado = FiltracionesClient.porDominio(dominio) }
    FiltracionesContenido(dominio, estado)
}

/** Lo que se dibuja, separado de la consulta para poder verlo en las capturas sin red. */
@Composable
internal fun FiltracionesContenido(dominio: String, r: Result<List<FiltracionesClient.Filtracion>>?) {
    InfoCard(title = "Filtraciones conocidas de $dominio") {
        when {
            r == null -> Text("Consultando Have I Been Pwned…", style = MaterialTheme.typography.bodySmall, color = Radar.senal)
            r.isFailure -> Text(
                "No se ha podido consultar: " + MensajesError.de(r.exceptionOrNull()!!),
                style = MaterialTheme.typography.bodySmall, color = Radar.peligro,
            )
            r.getOrThrow().isEmpty() -> Text(
                "Have I Been Pwned no tiene ninguna filtración de este servicio.",
                style = MaterialTheme.typography.bodySmall,
            )
            else -> {
                val miles = NumberFormat.getIntegerInstance(Locale("es", "ES"))
                r.getOrThrow().forEach { f ->
                    Column {
                        Text(
                            "${f.titulo} · ${f.fecha}" + if (f.verificada) "" else " · sin verificar",
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "${miles.format(f.cuentas)} cuentas. Se filtraron: " + f.datos.joinToString(", ") { FiltracionesClient.tipoDato(it) } + ".",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        Text(
            "Son filtraciones del servicio, no dicen si una cuenta concreta está en ellas. Fuente: Have I Been Pwned.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
