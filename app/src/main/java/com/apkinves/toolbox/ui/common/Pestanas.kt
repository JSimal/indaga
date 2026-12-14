package com.apkinves.toolbox.ui.common

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Varias herramientas pequeñas bajo una sola entrada del catálogo (p. ej.
 * «Referencias»): una fila de chips para elegir y debajo la pantalla elegida,
 * que conserva su propio scroll.
 */
@Composable
fun Pestanas(opciones: List<Pair<String, @Composable () -> Unit>>) {
    var elegida by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            opciones.forEachIndexed { i, (titulo, _) ->
                FilterChip(selected = i == elegida, onClick = { elegida = i }, label = { Text(titulo) })
            }
        }
        Box(Modifier.weight(1f)) { opciones[elegida].second() }
    }
}
