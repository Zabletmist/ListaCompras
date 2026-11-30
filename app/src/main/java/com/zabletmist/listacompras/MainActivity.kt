package com.zabletmist.listacompras

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zabletmist.listacompras.ui.Confirmar
import com.zabletmist.listacompras.ui.Dialogo
import com.zabletmist.listacompras.ui.DialogoAgregar
import com.zabletmist.listacompras.ui.DialogoEditarCompra
import com.zabletmist.listacompras.ui.DialogoEditarProducto
import com.zabletmist.listacompras.ui.DialogoPresupuesto
import com.zabletmist.listacompras.ui.LocalPaleta
import com.zabletmist.listacompras.ui.PantallaCatalogo
import com.zabletmist.listacompras.ui.PantallaLista
import com.zabletmist.listacompras.ui.TemaCompras

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TemaCompras { AppCompras() } }
    }
}

private enum class Pantalla { Lista, Catalogo }

@Composable
private fun AppCompras(vm: ComprasViewModel = viewModel()) {
    val p = LocalPaleta.current
    val datos by vm.datos.collectAsStateWithLifecycle()
    val cargado by vm.cargado.collectAsStateWithLifecycle()

    var pantalla by rememberSaveable { mutableStateOf(Pantalla.Lista) }
    var dialogo by remember { mutableStateOf<Dialogo?>(null) }
    var productoAbierto by remember { mutableStateOf<String?>(null) }
    var productoPorEliminar by remember { mutableStateOf<String?>(null) }

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.mensajes.collect { evento ->
            val resultado = snackbar.showSnackbar(
                message = evento.texto,
                actionLabel = if (evento.tokenDeshacer != null) "Deshacer" else null,
                withDismissAction = evento.tokenDeshacer != null,
                duration = if (evento.tokenDeshacer != null) SnackbarDuration.Short else SnackbarDuration.Long,
            )
            evento.tokenDeshacer?.let { token ->
                if (resultado == SnackbarResult.ActionPerformed) vm.deshacerEliminacion(token)
                else vm.descartarDeshacer(token)
            }
        }
    }


    val importador = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importar(uri)
    }
    val exportador = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) vm.exportar(uri) }

    BackHandler(enabled = pantalla == Pantalla.Catalogo) { pantalla = Pantalla.Lista }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (cargado && pantalla == Pantalla.Lista) {
                ExtendedFloatingActionButton(
                    onClick = { dialogo = Dialogo.Agregar },
                    containerColor = p.acento,
                    contentColor = p.sobreAcento,
                ) {
                    Row {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text("  Agregar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
    ) { padding ->
        if (!cargado) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = p.acento)
            }
        } else {
            Crossfade(targetState = pantalla, label = "pantalla") { actual ->
                when (actual) {
                    Pantalla.Lista -> PantallaLista(
                        datos = datos,
                        padding = padding,
                        onPresupuesto = { dialogo = Dialogo.Presupuesto },
                        onCompra = { dialogo = Dialogo.EditarCompra(it) },
                        onEliminarCompra = { vm.eliminarCompra(it) },
                        onCatalogo = { pantalla = Pantalla.Catalogo },
                        onImportar = { dialogo = Dialogo.ConfirmarImportar },
                        onExportar = { exportador.launch("datos_compra.json") },
                    )

                    Pantalla.Catalogo -> PantallaCatalogo(
                        catalogo = datos.catalogo,
                        padding = padding,
                        onAtras = { pantalla = Pantalla.Lista },
                        onProducto = { productoAbierto = it },
                    )
                }
            }
        }
    }

    val cerrar = { dialogo = null }
    when (val actual = dialogo) {
        null -> Unit

        Dialogo.Presupuesto -> DialogoPresupuesto(
            actual = datos.presupuesto,
            onDismiss = cerrar,
            onGuardar = { vm.cambiarPresupuesto(it); dialogo = null },
        )

        Dialogo.Agregar -> DialogoAgregar(
            catalogo = datos.catalogo,
            onDismiss = cerrar,
            onCatalogo = { producto, cantidad, precio ->
                vm.agregarDesdeCatalogo(producto, cantidad, precio)
                dialogo = null
            },
            onNuevo = { nombre, precio, cantidad ->
                vm.agregarNuevo(nombre, precio, cantidad)
                dialogo = null
            },
        )

        is Dialogo.EditarCompra -> {
            datos.compras.firstOrNull { it.id == actual.id }?.let { compra ->
                DialogoEditarCompra(
                    compra = compra,
                    onDismiss = cerrar,
                    onGuardar = { vm.editarCompra(actual.id, it); dialogo = null },
                    onEliminar = { dialogo = Dialogo.ConfirmarEliminar(actual.id) },
                )
            } ?: run { dialogo = null }
        }

        is Dialogo.ConfirmarEliminar -> {
            datos.compras.firstOrNull { it.id == actual.id }?.let { compra ->
                Confirmar(
                    titulo = "Eliminar compra",
                    mensaje = "¿Eliminar «${compra.nombre} ×${compra.cantidad}» de la lista?",
                    textoConfirmar = "Eliminar",
                    onConfirmar = { vm.eliminarCompra(actual.id); dialogo = null },
                    onDismiss = cerrar,
                )
            } ?: run { dialogo = null }
        }

        Dialogo.ConfirmarImportar -> Confirmar(
            titulo = "Importar datos",
            mensaje = "Esto reemplaza tu presupuesto, tu lista y tu catálogo actuales por los del archivo.",
            textoConfirmar = "Elegir archivo",
            onConfirmar = { dialogo = null; importador.launch(arrayOf("*/*")) },
            onDismiss = cerrar,
        )
    }

    val abierto = productoAbierto?.let { id -> datos.catalogo.firstOrNull { it.id == id } }
    if (abierto != null) {
        DialogoEditarProducto(
            producto = abierto,
            onDismiss = { productoAbierto = null },
            onGuardar = { vm.cambiarPrecioCatalogo(abierto.id, it); productoAbierto = null },
            onEliminar = { productoPorEliminar = abierto.id; productoAbierto = null },
        )
    } else if (productoAbierto != null) {
        productoAbierto = null
    }

    val porEliminar = productoPorEliminar?.let { id -> datos.catalogo.firstOrNull { it.id == id } }
    if (porEliminar != null) {
        Confirmar(
            titulo = "Eliminar del catálogo",
            mensaje = "¿Eliminar «${porEliminar.nombre}» del catálogo? No afecta a la lista actual.",
            textoConfirmar = "Eliminar",
            onConfirmar = { vm.eliminarDelCatalogo(porEliminar.id); productoPorEliminar = null },
            onDismiss = { productoPorEliminar = null },
        )
    } else if (productoPorEliminar != null) {
        productoPorEliminar = null
    }
}
