package com.zabletmist.listacompras

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zabletmist.listacompras.data.Almacen
import com.zabletmist.listacompras.data.Compra
import com.zabletmist.listacompras.data.Datos
import com.zabletmist.listacompras.data.Producto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ComprasViewModel(app: Application) : AndroidViewModel(app) {

    private val archivo = File(app.filesDir, "datos_compra.json")
    private val _datos = MutableStateFlow(Datos())
    val datos: StateFlow<Datos> = _datos.asStateFlow()

    private val _cargado = MutableStateFlow(false)
    val cargado: StateFlow<Boolean> = _cargado.asStateFlow()

    private val canalMensajes = Channel<MensajeUi>(capacity = Channel.BUFFERED)
    val mensajes: Flow<MensajeUi> = canalMensajes.receiveAsFlow()

    private val mutex = Mutex()
    private val eliminacionesPendientes = mutableMapOf<String, EliminacionPendiente>()

    init {
        viewModelScope.launch {
            val resultado = withContext(Dispatchers.IO) { Almacen.cargar(archivo) }
            _datos.value = resultado.datos
            _cargado.value = true
            resultado.advertencia?.let { avisar(it) }
        }
    }

    private fun cambiar(transformar: (Datos) -> Datos) {
        viewModelScope.launch {
            mutex.withLock {
                val anterior = _datos.value
                try {
                    val nuevos = transformar(anterior)
                    nuevos.validar()
                    _datos.value = nuevos
                    withContext(Dispatchers.IO) { Almacen.guardar(archivo, nuevos) }
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (e: Exception) {
                    _datos.value = anterior
                    avisar(e.mensajeUsuario())
                }
            }
        }
    }

    private fun avisar(texto: String, tokenDeshacer: String? = null) {
        canalMensajes.trySend(MensajeUi(texto, tokenDeshacer))
    }

    private fun Exception.mensajeUsuario(): String = when (this) {
        is ArithmeticException -> "La operación supera el límite numérico permitido"
        is IllegalArgumentException -> message ?: "Los datos introducidos no son válidos"
        else -> "No se pudieron guardar los cambios. Comprueba el espacio disponible."
    }

    // ── Presupuesto ──────────────────────────────────────────────────────────
    fun cambiarPresupuesto(valor: Long) = cambiar { it.copy(presupuesto = valor) }

    // ── Lista ────────────────────────────────────────────────────────────────
    fun agregarDesdeCatalogo(producto: Producto, cantidad: Int, precio: Long) = cambiar {
        it.copy(compras = it.compras + Compra(producto.nombre, precio, cantidad))
    }

    /** No reemplaza el precio habitual de un producto que ya está en el catálogo. */
    fun agregarNuevo(nombre: String, precio: Long, cantidad: Int) = cambiar { d ->
        val limpio = nombre.trim()
        require(limpio.isNotEmpty()) { "Escribe el nombre del producto" }
        val existente = d.catalogo.firstOrNull { it.nombre.equals(limpio, ignoreCase = true) }
        val catalogo = if (existente == null) d.catalogo + Producto(limpio, precio) else d.catalogo
        d.copy(
            catalogo = catalogo,
            compras = d.compras + Compra(existente?.nombre ?: limpio, precio, cantidad),
        )
    }

    fun editarCompra(id: String, compra: Compra) = cambiar { d ->
        d.copy(compras = d.compras.map { actual -> if (actual.id == id) compra.copy(id = id) else actual })
    }

    fun eliminarCompra(id: String) {
        viewModelScope.launch {
            mutex.withLock {
                val anterior = _datos.value
                val indice = anterior.compras.indexOfFirst { it.id == id }
                if (indice < 0) return@withLock
                val compra = anterior.compras[indice]
                try {
                    val nuevos = anterior.copy(compras = anterior.compras.filterNot { it.id == id })
                    nuevos.validar()
                    _datos.value = nuevos
                    withContext(Dispatchers.IO) { Almacen.guardar(archivo, nuevos) }
                    val token = UUID.randomUUID().toString()
                    eliminacionesPendientes[token] = EliminacionPendiente(compra, indice)
                    avisar("${compra.nombre} eliminado", tokenDeshacer = token)
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (e: Exception) {
                    _datos.value = anterior
                    avisar(e.mensajeUsuario())
                }
            }
        }
    }

    fun deshacerEliminacion(token: String) {
        viewModelScope.launch {
            mutex.withLock {
                val pendiente = eliminacionesPendientes[token] ?: return@withLock
                val anterior = _datos.value
                if (anterior.compras.any { it.id == pendiente.compra.id }) {
                    eliminacionesPendientes.remove(token)
                    return@withLock
                }

                val nuevos = anterior.copy(compras = anterior.compras.toMutableList().apply {
                    add(pendiente.indice.coerceIn(0, size), pendiente.compra)
                })
                try {
                    nuevos.validar()
                    _datos.value = nuevos
                    withContext(Dispatchers.IO) { Almacen.guardar(archivo, nuevos) }
                    eliminacionesPendientes.remove(token)
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (e: Exception) {
                    _datos.value = anterior
                    eliminacionesPendientes.remove(token)
                    avisar(e.mensajeUsuario())
                }
            }
        }
    }

    fun descartarDeshacer(token: String) {
        viewModelScope.launch {
            mutex.withLock { eliminacionesPendientes.remove(token) }
        }
    }

    // ── Catálogo ─────────────────────────────────────────────────────────────
    fun cambiarPrecioCatalogo(id: String, precio: Long) = cambiar { d ->
        d.copy(catalogo = d.catalogo.map { producto ->
            if (producto.id == id) producto.copy(precio = precio) else producto
        })
    }

    fun eliminarDelCatalogo(id: String) = cambiar { d ->
        d.copy(catalogo = d.catalogo.filterNot { it.id == id })
    }

    // ── Importar / exportar ─────────────────────────────────────────────────
    fun importar(uri: Uri) {
        viewModelScope.launch {
            try {
                val nuevos = withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    val texto = resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("No se pudo abrir el archivo")
                    Almacen.parsear(texto)
                }
                mutex.withLock {
                    val anterior = _datos.value
                    nuevos.validar()
                    _datos.value = nuevos
                    try {
                        withContext(Dispatchers.IO) { Almacen.guardar(archivo, nuevos) }
                        eliminacionesPendientes.clear()
                        avisar("Datos importados")
                    } catch (cancelacion: CancellationException) {
                        throw cancelacion
                    } catch (e: Exception) {
                        _datos.value = anterior
                        avisar(e.mensajeUsuario())
                    }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (e: Exception) {
                avisar("No se pudo importar: ${e.message ?: "archivo no válido"}")
            }
        }
    }

    fun exportar(uri: Uri) {
        viewModelScope.launch {
            try {
                val contenido = Almacen.serializar(_datos.value)
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri, "wt")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(contenido) }
                        ?: error("No se pudo abrir el archivo de destino")
                }
                avisar("Datos exportados")
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (e: Exception) {
                avisar("No se pudo exportar: ${e.message ?: "error de escritura"}")
            }
        }
    }
}

data class MensajeUi(val texto: String, val tokenDeshacer: String? = null)

private data class EliminacionPendiente(val compra: Compra, val indice: Int)
