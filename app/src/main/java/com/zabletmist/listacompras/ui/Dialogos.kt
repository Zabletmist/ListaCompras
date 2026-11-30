package com.zabletmist.listacompras.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zabletmist.listacompras.data.Compra
import com.zabletmist.listacompras.data.Producto
import com.zabletmist.listacompras.data.MAX_CANTIDAD

private fun errorEntero(texto: String, minimo: Long): String? {
    if (texto.isEmpty()) return null
    val numero = texto.toLongOrNull() ?: return "El número es demasiado grande"
    return if (numero < minimo) "El valor mínimo es $minimo" else null
}

private fun errorCantidad(texto: String): String? {
    val error = errorEntero(texto, 1)
    if (error != null || texto.isEmpty()) return error
    val numero = texto.toLongOrNull() ?: return "El número es demasiado grande"
    return if (numero > MAX_CANTIDAD) "Máximo $MAX_CANTIDAD" else null
}

private fun valido(texto: String, minimo: Long): Boolean =
    texto.isNotEmpty() && texto.toLongOrNull()?.let { it >= minimo } == true

private fun validoCantidad(texto: String): Boolean =
    texto.toLongOrNull()?.let { it in 1..MAX_CANTIDAD.toLong() } == true

@Composable
fun DialogoPresupuesto(actual: Long, onDismiss: () -> Unit, onGuardar: (Long) -> Unit) {
    var texto by remember(actual) { mutableStateOf(if (actual > 0) actual.toString() else "") }
    Marco(
        titulo = "Presupuesto",
        onDismiss = onDismiss,
        acciones = {
            BotonTexto("Cancelar", onClick = onDismiss)
            BotonPrimario("Guardar", habilitado = valido(texto, 0)) { onGuardar(texto.toLong()) }
        },
    ) {
        CampoTexto(texto, { texto = it }, "Presupuesto", error = errorEntero(texto, 0), numerico = true)
    }
}

@Composable
fun DialogoAgregar(
    catalogo: List<Producto>,
    onDismiss: () -> Unit,
    onCatalogo: (Producto, Int, Long) -> Unit,
    onNuevo: (String, Long, Int) -> Unit,
) {
    val p = LocalPaleta.current
    var modo by remember { mutableIntStateOf(if (catalogo.isNotEmpty()) 0 else 1) }

    var seleccion by remember { mutableStateOf<Producto?>(null) }
    var precioCat by remember { mutableStateOf("") }
    var cantidadCat by remember { mutableStateOf("1") }
    var menu by remember { mutableStateOf(false) }

    var nombre by remember { mutableStateOf("") }
    var precioNuevo by remember { mutableStateOf("") }
    var cantidadNueva by remember { mutableStateOf("1") }

    val puede = if (modo == 0) {
        seleccion != null && valido(precioCat, 0) && validoCantidad(cantidadCat)
    } else {
        nombre.isNotBlank() && valido(precioNuevo, 0) && validoCantidad(cantidadNueva)
    }

    Marco(
        titulo = "Agregar producto",
        onDismiss = onDismiss,
        acciones = {
            BotonTexto("Cancelar", onClick = onDismiss)
            BotonPrimario("Agregar", habilitado = puede) {
                if (modo == 0) {
                    seleccion?.let { onCatalogo(it, cantidadCat.toInt(), precioCat.toLong()) }
                } else {
                    onNuevo(nombre, precioNuevo.toLong(), cantidadNueva.toInt())
                }
            }
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Del catálogo", "Nuevo").forEachIndexed { i, etiqueta ->
                FilterChip(
                    selected = modo == i,
                    onClick = { modo = i },
                    label = { Text(etiqueta) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = p.acento,
                        selectedLabelColor = p.sobreAcento,
                        labelColor = p.textoSuave,
                    ),
                )
            }
        }

        if (modo == 0) {
            if (catalogo.isEmpty()) {
                Text(
                    "El catálogo está vacío. Agrega un producto nuevo.",
                    color = p.textoSuave,
                    fontSize = 14.sp,
                )
            } else {
                val forma = RoundedCornerShape(14.dp)
                Box {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(forma)
                            .border(1.dp, p.textoSuave.copy(alpha = 0.55f), forma)
                            .clickable { menu = true }
                            .padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = seleccion?.let { "${it.nombre} — ${formato(it.precio)}" }
                                ?: "Elegir producto",
                            modifier = Modifier.weight(1f),
                            color = if (seleccion != null) p.texto else p.textoSuave,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = p.textoSuave)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        catalogo.forEach { producto ->
                            DropdownMenuItem(
                                text = { Text("${producto.nombre} — ${formato(producto.precio)}") },
                                onClick = {
                                    seleccion = producto
                                    precioCat = producto.precio.toString()
                                    menu = false
                                },
                            )
                        }
                    }
                }
                CampoTexto(
                    cantidadCat, { cantidadCat = it }, "Cantidad",
                    error = errorCantidad(cantidadCat),
                    numerico = true,
                )
                CampoTexto(precioCat, { precioCat = it }, "Precio por unidad", error = errorEntero(precioCat, 0), numerico = true)
            }
        } else {
            CampoTexto(nombre, { nombre = it }, "Producto")
            CampoTexto(precioNuevo, { precioNuevo = it }, "Precio habitual", error = errorEntero(precioNuevo, 0), numerico = true)
            CampoTexto(
                cantidadNueva, { cantidadNueva = it }, "Cantidad",
                error = errorCantidad(cantidadNueva),
                numerico = true,
            )
        }
    }
}

@Composable
fun DialogoEditarCompra(
    compra: Compra,
    onDismiss: () -> Unit,
    onGuardar: (Compra) -> Unit,
    onEliminar: () -> Unit,
) {
    val p = LocalPaleta.current
    var nombre by remember(compra.id) { mutableStateOf(compra.nombre) }
    var precio by remember(compra.id) { mutableStateOf(compra.precio.toString()) }
    var cantidad by remember(compra.id) { mutableStateOf(compra.cantidad.toString()) }
    val puede = nombre.isNotBlank() && valido(precio, 0) && validoCantidad(cantidad)

    Marco(
        titulo = "Editar compra",
        onDismiss = onDismiss,
        acciones = {
            BotonTexto("Eliminar", color = p.mal, onClick = onEliminar)
            Box(Modifier.weight(1f))
            BotonTexto("Cancelar", onClick = onDismiss)
            BotonPrimario("Guardar", habilitado = puede) {
                onGuardar(Compra(nombre.trim(), precio.toLong(), cantidad.toInt(), compra.id))
            }
        },
    ) {
        CampoTexto(nombre, { nombre = it }, "Nombre")
        CampoTexto(precio, { precio = it }, "Precio por unidad", error = errorEntero(precio, 0), numerico = true)
        CampoTexto(
            cantidad, { cantidad = it }, "Cantidad",
            error = errorCantidad(cantidad),
            numerico = true,
        )
    }
}

@Composable
fun DialogoEditarProducto(
    producto: Producto,
    onDismiss: () -> Unit,
    onGuardar: (Long) -> Unit,
    onEliminar: () -> Unit,
) {
    val p = LocalPaleta.current
    var precio by remember(producto.id) { mutableStateOf(producto.precio.toString()) }
    Marco(
        titulo = producto.nombre,
        onDismiss = onDismiss,
        acciones = {
            BotonTexto("Eliminar", color = p.mal, onClick = onEliminar)
            Box(Modifier.weight(1f))
            BotonTexto("Cancelar", onClick = onDismiss)
            BotonPrimario("Guardar", habilitado = valido(precio, 0)) { onGuardar(precio.toLong()) }
        },
    ) {
        CampoTexto(precio, { precio = it }, "Precio habitual", error = errorEntero(precio, 0), numerico = true)
    }
}
