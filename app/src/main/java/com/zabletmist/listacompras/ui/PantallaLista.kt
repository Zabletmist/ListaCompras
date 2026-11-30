package com.zabletmist.listacompras.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zabletmist.listacompras.data.Compra
import com.zabletmist.listacompras.data.Datos
import kotlin.math.roundToInt

sealed interface Dialogo {
    data object Presupuesto : Dialogo
    data object Agregar : Dialogo
    data object ConfirmarImportar : Dialogo
    data class EditarCompra(val id: String) : Dialogo
    data class ConfirmarEliminar(val id: String) : Dialogo
}

@Composable
fun PantallaLista(
    datos: Datos,
    padding: PaddingValues,
    onPresupuesto: () -> Unit,
    onCompra: (String) -> Unit,
    onEliminarCompra: (String) -> Unit,
    onCatalogo: () -> Unit,
    onImportar: () -> Unit,
    onExportar: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 104.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { Encabezado(onCatalogo, onImportar, onExportar) }
        item { TarjetaResumen(datos, onPresupuesto) }
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Etiqueta("DETALLE DE LA COMPRA")
                    Text(
                        "Toca para editar · desliza a la izquierda para eliminar",
                        color = LocalPaleta.current.textoSuave,
                        fontSize = 11.sp,
                    )
                }
                Etiqueta("${datos.compras.size} ${if (datos.compras.size == 1) "producto" else "productos"}")
            }
        }
        if (datos.compras.isEmpty()) {
            item { EstadoVacio() }
        } else {
            items(items = datos.compras, key = { it.id }) { compra ->
                FilaCompraDeslizable(
                    compra = compra,
                    onClick = { onCompra(compra.id) },
                    onEliminar = { onEliminarCompra(compra.id) },
                )
            }
            item { FilaTotal(datos.total) }
        }
    }
}

@Composable
private fun Encabezado(onCatalogo: () -> Unit, onImportar: () -> Unit, onExportar: () -> Unit) {
    val p = LocalPaleta.current
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Lista de compras",
                color = p.texto,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            )
            Text(
                "Organiza tus compras y tu presupuesto",
                color = p.textoSuave,
                fontSize = 13.sp,
            )
        }
        Box {
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Más opciones", tint = p.texto)
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text("Catálogo permanente") }, onClick = { menu = false; onCatalogo() })
                DropdownMenuItem(text = { Text("Importar datos") }, onClick = { menu = false; onImportar() })
                DropdownMenuItem(text = { Text("Exportar datos") }, onClick = { menu = false; onExportar() })
            }
        }
    }
}

@Composable
private fun TarjetaResumen(datos: Datos, onPresupuesto: () -> Unit) {
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(22.dp)
    val sinPresupuesto = datos.presupuesto == 0L
    val excedido = !sinPresupuesto && datos.restante < 0
    val colorEstado = when {
        excedido -> p.mal
        sinPresupuesto -> p.presupuesto
        else -> p.ok
    }
    val proporcion = if (datos.presupuesto > 0) {
        (datos.total.toDouble() / datos.presupuesto.toDouble()).coerceIn(0.0, 1.0).toFloat()
    } else {
        0f
    }
    val animada by animateFloatAsState(proporcion, tween(500), label = "uso-presupuesto")

    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(Brush.linearGradient(listOf(p.superficieAlta, p.superficie)))
            .border(1.dp, p.borde, forma)
            .padding(horizontal = 18.dp, vertical = 17.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Etiqueta("DINERO RESTANTE")
                Text(
                    if (sinPresupuesto) "—" else formato(datos.restante),
                    color = colorEstado,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Etiqueta("ESTADO")
                Text(
                    when {
                        excedido -> "Excedido"
                        sinPresupuesto -> "Sin presupuesto"
                        else -> "Disponible"
                    },
                    color = colorEstado,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Spacer(Modifier.height(13.dp))
        Box(
            Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(p.borde),
        ) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(animada).clip(CircleShape).background(colorEstado),
            )
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (sinPresupuesto) "Define un presupuesto para ver el progreso" else "Uso del presupuesto",
                color = p.textoSuave,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
            )
            if (!sinPresupuesto) {
                Text("${(proporcion * 100).roundToInt()}%", color = colorEstado, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Dato(
                "PRESUPUESTO", formato(datos.presupuesto), p.presupuesto,
                modifier = Modifier.weight(1f).clickable(onClick = onPresupuesto), editable = true,
            )
            Dato("GASTADO", formato(datos.total), p.gastado, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun Dato(
    etiqueta: String,
    valor: String,
    color: Color,
    modifier: Modifier = Modifier,
    editable: Boolean = false,
) {
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(14.dp)
    Row(
        modifier.clip(forma).background(p.fondo.copy(alpha = 0.45f)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Etiqueta(etiqueta)
            Text(valor, color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (editable) {
            Icon(Icons.Default.Edit, contentDescription = "Editar presupuesto", tint = p.textoSuave, modifier = Modifier.size(15.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilaCompraDeslizable(compra: Compra, onClick: () -> Unit, onEliminar: () -> Unit) {
    val p = LocalPaleta.current
    val estado = rememberSwipeToDismissBoxState(positionalThreshold = { distancia -> distancia * 0.32f })

    LaunchedEffect(estado.currentValue) {
        if (estado.currentValue == SwipeToDismissBoxValue.EndToStart) {
            // Restablece el estado antes de quitar la fila. Si Deshacer la inserta
            // de nuevo con la misma key, no debe conservar el gesto de borrado.
            estado.reset()
            onEliminar()
        }
    }

    SwipeToDismissBox(
        state = estado,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Row(
                Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(p.mal.copy(alpha = 0.14f)).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar ${compra.nombre}", tint = p.mal)
            }
        },
    ) {
        FilaCompra(compra, onClick)
    }
}

@Composable
private fun FilaCompra(compra: Compra, onClick: () -> Unit) {
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(forma).background(p.superficie).border(1.dp, p.borde, forma)
            .clickable(onClick = onClick).padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(compra.nombre, color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${compra.cantidad} × ${formato(compra.precio)}", color = p.textoSuave, fontSize = 12.sp)
        }
        Spacer(Modifier.size(12.dp))
        Text(formato(compra.subtotal), color = p.acento, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun FilaTotal(total: Long) {
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(forma).background(p.superficieAlta).border(1.dp, p.acento.copy(alpha = 0.4f), forma)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("TOTAL", color = p.texto, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.weight(1f))
        Text(formato(total), color = p.acento, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EstadoVacio() {
    val p = LocalPaleta.current
    Column(
        Modifier.fillMaxWidth().padding(vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = p.textoSuave.copy(alpha = 0.65f), modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(10.dp))
        Text("Todavía no hay productos", color = p.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text("Pulsa «Agregar» para comenzar tu lista.", color = p.textoSuave, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}
