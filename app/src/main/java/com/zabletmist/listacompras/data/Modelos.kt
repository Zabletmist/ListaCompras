package com.zabletmist.listacompras.data

import java.util.UUID
internal fun nuevoId(): String = UUID.randomUUID().toString()

const val MAX_CANTIDAD = 999_999_999

data class Compra(
    val nombre: String,
    val precio: Long,
    val cantidad: Int,
    val id: String = nuevoId(),
) {
    val subtotal: Long get() = Math.multiplyExact(precio, cantidad.toLong())
}

data class Producto(
    val nombre: String,
    val precio: Long,
    val id: String = nuevoId(),
)

data class Datos(
    val presupuesto: Long = 0,
    val compras: List<Compra> = emptyList(),
    val catalogo: List<Producto> = emptyList(),
) {
    val total: Long
        get() = compras.fold(0L) { acumulado, compra -> Math.addExact(acumulado, compra.subtotal) }

    val restante: Long get() = Math.subtractExact(presupuesto, total)

    /** Comprueba las invariantes en la frontera de persistencia y antes de cada actualización. */
    fun validar() {
        require(presupuesto >= 0) { "El presupuesto no puede ser negativo" }
        val idsCompras = mutableSetOf<String>()
        compras.forEach { compra ->
            require(compra.id.isNotBlank() && idsCompras.add(compra.id)) { "Identificador de compra inválido o repetido" }
            require(compra.nombre.isNotBlank()) { "El nombre de una compra está vacío" }
            require(compra.precio >= 0) { "El precio no puede ser negativo" }
            require(compra.cantidad in 1..MAX_CANTIDAD) { "La cantidad debe estar entre 1 y $MAX_CANTIDAD" }
            compra.subtotal
        }
        total // Fuerza la comprobación de desbordamiento de la suma.

        val idsCatalogo = mutableSetOf<String>()
        catalogo.forEach { producto ->
            require(producto.id.isNotBlank() && idsCatalogo.add(producto.id)) { "Identificador de catálogo inválido o repetido" }
            require(producto.nombre.isNotBlank()) { "El nombre de un producto está vacío" }
            require(producto.precio >= 0) { "El precio no puede ser negativo" }
        }
    }
}

