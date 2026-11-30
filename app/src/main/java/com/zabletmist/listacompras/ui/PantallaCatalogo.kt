package com.zabletmist.listacompras.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zabletmist.listacompras.data.Producto
import java.util.Locale

private enum class OrdenCatalogo(val etiqueta: String) {
    Nombre("Nombre"),
    PrecioAscendente("Precio: menor a mayor"),
    PrecioDescendente("Precio: mayor a menor"),
}

@Composable
fun PantallaCatalogo(
    catalogo: List<Producto>,
    padding: PaddingValues,
    onAtras: () -> Unit,
    onProducto: (String) -> Unit,
) {
    val p = LocalPaleta.current
    var busqueda by rememberSaveable { mutableStateOf("") }
    var orden by rememberSaveable { mutableStateOf(OrdenCatalogo.Nombre) }
    var menuOrden by rememberSaveable { mutableStateOf(false) }

    val filtrados = catalogo
        .filter { it.nombre.contains(busqueda.trim(), ignoreCase = true) }
        .let { productos ->
            when (orden) {
                OrdenCatalogo.Nombre -> productos.sortedBy { it.nombre.lowercase(Locale.ROOT) }
                OrdenCatalogo.PrecioAscendente -> productos.sortedWith(compareBy<Producto> { it.precio }.thenBy { it.nombre.lowercase(Locale.ROOT) })
                OrdenCatalogo.PrecioDescendente -> productos.sortedWith(compareByDescending<Producto> { it.precio }.thenBy { it.nombre.lowercase(Locale.ROOT) })
            }
        }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = padding.calculateTopPadding() + 4.dp,
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onAtras) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = p.texto)
                }
                Column(Modifier.padding(start = 4.dp)) {
                    Text("Catálogo permanente", color = p.texto, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Productos y precios habituales", color = p.textoSuave, fontSize = 13.sp)
                }
            }
        }

        item {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                placeholder = { Text("Buscar producto") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (busqueda.isNotEmpty()) {
                        IconButton(onClick = { busqueda = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
            )
        }

        if (catalogo.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("${filtrados.size} de ${catalogo.size} productos", color = p.textoSuave, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { menuOrden = true }) {
                        Text("Ordenar", color = p.acento, fontSize = 12.sp)
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Cambiar orden", tint = p.acento)
                    }
                    DropdownMenu(expanded = menuOrden, onDismissRequest = { menuOrden = false }) {
                        OrdenCatalogo.entries.forEach { opcion ->
                            DropdownMenuItem(
                                text = { Text(opcion.etiqueta) },
                                onClick = { orden = opcion; menuOrden = false },
                            )
                        }
                    }
                }
            }
        }

        when {
            catalogo.isEmpty() -> item {
                EstadoVacioCatalogo("El catálogo está vacío. Los productos nuevos que agregues aparecerán aquí.")
            }
            filtrados.isEmpty() -> item {
                EstadoVacioCatalogo("No hay productos que coincidan con «$busqueda».")
            }
            else -> items(items = filtrados, key = { it.id }) { producto ->
                val forma = RoundedCornerShape(15.dp)
                Row(
                    Modifier.fillMaxWidth().clip(forma).background(p.superficie).border(1.dp, p.borde, forma)
                        .clickable { onProducto(producto.id) }.padding(horizontal = 15.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        producto.nombre,
                        color = p.texto,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(formato(producto.precio), color = p.acento, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun EstadoVacioCatalogo(mensaje: String) {
    val p = LocalPaleta.current
    Text(
        mensaje,
        color = p.textoSuave,
        fontSize = 14.sp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 28.dp),
    )
}
