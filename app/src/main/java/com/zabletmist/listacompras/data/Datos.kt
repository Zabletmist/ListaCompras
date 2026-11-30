package com.zabletmist.listacompras.data

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.math.BigDecimal
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.UUID

data class ResultadoCarga(val datos: Datos, val advertencia: String? = null)

/** Lectura, normalización y escritura segura del JSON. Conserva compatibilidad con archivos sin IDs. */
object Almacen {

    private fun JSONObject.entero(clave: String): Long? =
        (opt(clave) as? Number)?.let { numero ->
            runCatching { BigDecimal(numero.toString()).longValueExact() }.getOrNull()
        }

    private fun JSONObject.texto(clave: String): String =
        (opt(clave) as? String ?: "").trim()

    private fun JSONObject.idUnico(clave: String, usados: MutableSet<String>): String {
        val existente = texto(clave)
        if (existente.isNotBlank() && usados.add(existente)) return existente
        return nuevoId().also(usados::add)
    }

    private inline fun JSONArray?.paraCadaObjeto(accion: (JSONObject) -> Unit) {
        if (this == null) return
        for (i in 0 until length()) optJSONObject(i)?.let(accion)
    }

    /** Los objetos válidos se conservan; la ausencia de IDs se resuelve generando identificadores. */
    @Throws(JSONException::class)
    fun parsear(texto: String): Datos {
        val raiz = JSONObject(texto)
        val presupuesto = raiz.entero("presupuesto")?.takeIf { it >= 0 } ?: 0L

        val idsCompras = mutableSetOf<String>()
        val compras = mutableListOf<Compra>()
        var migrarComprasAlCatalogo = false
        raiz.optJSONArray("compras").paraCadaObjeto { o ->
            if (o.texto("id").isBlank()) migrarComprasAlCatalogo = true
            val nombre = o.texto("nombre")
            val precio = o.entero("precio")
            val cantidad = if (o.has("cantidad")) o.entero("cantidad") else 1L
            if (nombre.isNotEmpty() && precio != null && precio >= 0 &&
                cantidad != null && cantidad in 1..MAX_CANTIDAD.toLong()
            ) {
                val id = o.idUnico("id", idsCompras)
                compras += Compra(nombre, precio, cantidad.toInt(), id)
            }
        }

        val idsCatalogo = mutableSetOf<String>()
        val catalogo = mutableListOf<Producto>()
        val vistos = mutableSetOf<String>()
        raiz.optJSONArray("catalogo").paraCadaObjeto { o ->
            val nombre = o.texto("nombre")
            val precio = o.entero("precio")
            val clave = nombre.lowercase(Locale.ROOT)
            if (nombre.isNotEmpty() && clave !in vistos && precio != null && precio >= 0) {
                catalogo += Producto(nombre, precio, o.idUnico("id", idsCatalogo))
                vistos += clave
            }
        }

        // Solo migra compras de archivos antiguos. En el formato actual, borrar
        // un elemento del catálogo debe seguir siendo una decisión persistente.
        if (migrarComprasAlCatalogo) {
            for (compra in compras) {
                val clave = compra.nombre.lowercase(Locale.ROOT)
                if (clave !in vistos) {
                    catalogo += Producto(compra.nombre, compra.precio)
                    vistos += clave
                }
            }
        }

        return try {
            Datos(presupuesto, compras, catalogo).also(Datos::validar)
        } catch (e: IllegalArgumentException) {
            throw JSONException("Los datos contienen valores no válidos: ${e.message}")
        } catch (e: ArithmeticException) {
            throw JSONException("Los importes superan el límite numérico admitido")
        }
    }

    fun serializar(datos: Datos): String {
        datos.validar()
        val compras = JSONArray()
        datos.compras.forEach {
            compras.put(
                JSONObject()
                    .put("id", it.id)
                    .put("nombre", it.nombre)
                    .put("precio", it.precio)
                    .put("cantidad", it.cantidad)
            )
        }
        val catalogo = JSONArray()
        datos.catalogo.forEach {
            catalogo.put(
                JSONObject()
                    .put("id", it.id)
                    .put("nombre", it.nombre)
                    .put("precio", it.precio)
            )
        }
        return JSONObject()
            .put("presupuesto", datos.presupuesto)
            .put("compras", compras)
            .put("catalogo", catalogo)
            .toString(2) + "\n"
    }

    /** Recupera el archivo dañado sin sobrescribirlo y devuelve una advertencia explícita. */
    fun cargar(archivo: File): ResultadoCarga {
        if (!archivo.exists()) return ResultadoCarga(Datos())
        return try {
            val texto = archivo.readText(Charsets.UTF_8)
            val datos = parsear(texto)
            if (necesitaIds(texto)) {
                val errorMigracion = runCatching { guardar(archivo, datos) }.exceptionOrNull()
                if (errorMigracion != null) {
                    ResultadoCarga(datos, "Los datos se cargaron, pero no se pudieron guardar los identificadores nuevos.")
                } else {
                    ResultadoCarga(datos)
                }
            } else {
                ResultadoCarga(datos)
            }
        } catch (e: Exception) {
            val copia = File(archivo.parentFile, archivo.name + ".danado")
            val copiaCreada = runCatching {
                if (!copia.exists()) archivo.copyTo(copia)
                copia.exists()
            }.getOrDefault(false)
            val detalle = if (copiaCreada) {
                "El archivo de datos no se pudo leer. Se conservó una copia en datos_compra.json.danado."
            } else {
                "El archivo de datos no se pudo leer y no se pudo crear una copia de recuperación."
            }
            ResultadoCarga(Datos(), detalle)
        }
    }

    /** Solo reescribe archivos antiguos o IDs repetidos, para que la migración sea persistente. */
    private fun necesitaIds(texto: String): Boolean {
        val raiz = JSONObject(texto)
        return listOf("compras", "catalogo").any { clave ->
            val usados = mutableSetOf<String>()
            var necesita = false
            raiz.optJSONArray(clave).paraCadaObjeto { objeto ->
                val id = objeto.texto("id")
                if (id.isBlank() || !usados.add(id)) necesita = true
            }
            necesita
        }
    }

    /** Escribe y sincroniza un temporal; el archivo anterior se conserva si el reemplazo falla. */
    fun guardar(archivo: File, datos: Datos) {
        val contenido = serializar(datos).toByteArray(Charsets.UTF_8)
        val directorio = archivo.parentFile
        if (directorio != null && !directorio.exists() && !directorio.mkdirs()) {
            error("No se pudo crear el directorio de datos")
        }

        val temporal = File(directorio, archivo.name + ".tmp")
        FileOutputStream(temporal).use { stream ->
            stream.write(contenido)
            stream.flush()
            stream.fd.sync()
        }

        try {
            Files.move(
                temporal.toPath(),
                archivo.toPath(),
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING,
            )
        } catch (_: AtomicMoveNotSupportedException) {
            reemplazarConRespaldo(temporal, archivo)
        } catch (e: Exception) {
            temporal.delete()
            throw e
        }
    }

    private fun reemplazarConRespaldo(temporal: File, destino: File) {
        val respaldo = File(destino.parentFile, destino.name + ".bak")
        if (destino.exists()) {
            destino.copyTo(respaldo, overwrite = true)
        }
        try {
            Files.move(temporal.toPath(), destino.toPath(), StandardCopyOption.REPLACE_EXISTING)
            respaldo.delete()
        } catch (e: Exception) {
            temporal.delete()
            if (!destino.exists() && respaldo.exists()) {
                runCatching { respaldo.copyTo(destino, overwrite = true) }
            }
            throw e
        }
    }
}
