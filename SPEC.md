# SPEC — Rediseño visual y técnico de ListaCompras

**Versión:** 1.1  
**Estado:** implementación inicial aplicada; pendiente de validación en entorno Android  
**Base:** código fuente de `ListaCompras` incluido en el archivo revisado  
**Objetivo:** mejorar claridad visual, facilidad de uso táctil, fiabilidad y mantenibilidad sin cambiar el propósito ni perder datos existentes.

---

## 1. Principios y límites

1. La lista de compras y el presupuesto son el centro de la aplicación.
2. Las acciones frecuentes deben requerir pocos toques.
3. La interfaz debe permanecer despejada: las acciones secundarias no deben competir con la lista.
4. Los gestos complementan controles visibles; nunca serán el único modo de ejecutar una acción.
5. Mantener Kotlin, Jetpack Compose, Material 3 y almacenamiento JSON local en esta iteración.
6. No introducir Room, navegación compleja, librerías de gestos ni capas arquitectónicas que no aporten valor demostrado.
7. Mantener compatibilidad de lectura con el JSON actual (`presupuesto`, `compras`, `catalogo`). No eliminar ni renombrar campos existentes.
8. No cambiar reglas de negocio sin pruebas y sin preservar el comportamiento actual.

## 2. Estado actual verificado

- `MainActivity.kt` administra la pantalla actual, diálogos, importación/exportación y snackbar.
- `PantallaLista.kt` presenta la lista y el resumen de presupuesto.
- `PantallaCatalogo.kt` muestra el catálogo y permite abrir la edición de un producto.
- `Dialogos.kt` contiene los formularios y confirmaciones.
- `Componentes.kt` centraliza componentes comunes, campos y formato numérico.
- `Tema.kt` define paletas clara y oscura personalizadas.
- `ComprasViewModel.kt` mantiene el estado con `StateFlow` y realiza la persistencia.
- `Datos.kt` define modelos y serialización JSON.
- La edición y eliminación se dirigen actualmente por índices de lista.
- `Almacen.cargar()` y `Almacen.guardar()` usan operaciones de archivo síncronas.
- `ComprasViewModel.cambiar()` publica el estado y ejecuta `guardar()` con `runCatching`, sin exponer el error.
- `Compra.subtotal`, `Datos.total` y `Datos.restante` usan aritmética `Long` sin comprobación explícita de desbordamiento.
- `CampoTexto` limitaba las entradas numéricas a nueve dígitos y las de texto a 60 caracteres.
- El catálogo no ofrece búsqueda ni ordenación.
- La compilación release utiliza una keystore PKCS#12 dedicada, inyectada mediante secretos de GitHub Actions.
- La keystore privada no forma parte del repositorio y los patrones de firma están excluidos por `.gitignore`.
- El workflow instala Gradle 8.9 mediante `gradle/actions/setup-gradle`; el proyecto no incluye Gradle Wrapper.

## 3. Experiencia visual (UI)

### 3.1 Dirección visual

Adoptar una estética minimalista, compacta y consistente con Material 3. No rediseñar mediante tarjetas anidadas, sombras fuertes o decoración innecesaria.

- Conservar las paletas clara y oscura existentes como punto de partida.
- Definir una escala común de espaciado (4, 8, 12, 16, 24 dp) y radios (12, 16, 20 dp).
- Reducir bordes redundantes: separar secciones principalmente mediante espacio y jerarquía tipográfica.
- Mantener contraste suficiente en ambos temas.
- Usar color de acento para acciones principales y datos relevantes, no para cada elemento.
- Mantener áreas táctiles de al menos 48 dp para controles interactivos.
- Evitar texto truncado en importes y controles esenciales; permitir adaptación en pantallas estrechas.

### 3.2 Pantalla de lista

Jerarquía propuesta:

1. Encabezado compacto con título y acceso a opciones secundarias.
2. Resumen financiero compacto, con el importe restante como dato más destacado.
3. Presupuesto, total gastado y progreso como información secundaria.
4. Lista de compras como superficie principal.
5. FAB «Agregar» como acción primaria persistente.

Estados visuales requeridos:

- Lista vacía: explicación breve y acción para agregar.
- Presupuesto no definido: mostrar estado claro y acceso para establecerlo; no abrir un diálogo inesperado repetidamente.
- Presupuesto excedido: indicador textual y visual distinguible, no depender solo del color.
- Lista extensa: desplazamiento fluido y elementos de altura consistente.

No añadir gráficas, estadísticas históricas ni paneles que no estén respaldados por datos existentes.

### 3.3 Catálogo

- Añadir campo de búsqueda por nombre, ignorando mayúsculas/minúsculas.
- Añadir ordenación simple: nombre ascendente y precio ascendente/descendente.
- Mantener una lista compacta y legible.
- Presentar un estado vacío con acceso para volver y agregar el primer producto desde la acción principal.
- Conservar la explicación de que cambiar o eliminar un producto del catálogo no modifica compras ya añadidas.

### 3.4 Diálogos y formularios

- Mantener los formularios cortos y con etiquetas explícitas.
- Mostrar errores junto al campo que los origina.
- Evitar que teclado y botones de acción se solapen en pantallas pequeñas.
- Asegurar que el contenido pueda desplazarse cuando no quepa.
- Usar confirmación para importación destructiva y eliminación cuando no exista una acción de deshacer.
- No convertir cada acción en un diálogo: preferir edición directa o interacción contextual cuando resulte clara.

## 4. Gestos e interacción

Implementar gestos solo en filas de productos y con comportamiento predecible.

### 4.1 Deslizar una compra

- Deslizar hacia un lado revela/ejecuta eliminar, con umbral claro y animación breve.
- La acción debe mostrar una snackbar con «Deshacer».
- Mientras la fila está desplazada, el usuario debe poder cancelar el gesto sin ejecutar nada.
- El botón/acción de eliminar debe seguir disponible por un medio accesible alternativo (menú contextual o edición).
- Evitar que el desplazamiento horizontal interfiera con el scroll vertical.

### 4.2 Tocar y mantener pulsado

No asignar una acción destructiva al long press. Puede abrir un menú contextual compacto con «Editar» y «Eliminar», siempre que no duplique controles de forma confusa.

### 4.3 Botón Agregar

- Toque normal: abrir el flujo actual de agregar.
- No asignar long press en la primera iteración; mantener una única función principal reconocible.

### 4.4 Accesibilidad de gestos

Toda acción disponible por gesto debe tener alternativa visible o accesible, etiqueta semántica y soporte de navegación por teclado/lector de pantalla cuando corresponda.

## 5. Arquitectura y estado

### 5.1 Identificadores estables

Sustituir el uso de índices como identidad de compras y productos por identificadores estables.

- Añadir `id` a `Compra` y `Producto` con valor predeterminado generado para nuevas instancias.
- Deserializar archivos antiguos sin `id` generando uno al cargar.
- Serializar los identificadores nuevos.
- Mantener el parser tolerante a elementos antiguos y preservar el nombre/precio/cantidad.
- Revisar la compatibilidad con datos duplicados: no fusionar compras automáticamente.
- Usar `key = { it.id }` en listas lazy.
- Actualizar eventos del ViewModel para editar/eliminar por ID, no por índice.

La migración debe ser aditiva y no debe descartar datos válidos.

### 5.2 Separación de responsabilidades

Mantener el tamaño de la arquitectura proporcional a la aplicación:

- `data/model`: modelos de datos.
- `data/local`: lectura/escritura y serialización JSON.
- `data/repository`: coordinación de almacenamiento si la separación simplifica el ViewModel.
- `ui/components`: controles reutilizables.
- `ui/screens`: pantallas.
- `ui/dialogs`: formularios y confirmaciones.

No crear casos de uso o interfaces por cada función trivial. Extraer solo cuando mejore pruebas, claridad o aislamiento.

### 5.3 ViewModel y persistencia

- Ejecutar lectura y escritura en `Dispatchers.IO`.
- Exponer estado de carga y errores de almacenamiento de forma observable.
- Evitar que escrituras concurrentes terminen guardando un estado anterior después de uno nuevo. Serializar escrituras o usar un mecanismo de cola/mutex.
- Mantener el estado de UI consistente con el resultado de la operación. Definir y documentar si la actualización es optimista o espera persistencia.
- No ocultar excepciones con `runCatching` sin reportarlas.
- Mantener importación/exportación en operaciones fuera del hilo principal.
- En importación, validar el archivo completo antes de sustituir los datos actuales.
- En exportación, comprobar que el stream se abrió y que la escritura finalizó correctamente.

### 5.4 Escritura segura

- Escribir primero a un archivo temporal en el mismo directorio.
- Sustituir el archivo anterior mediante una operación atómica cuando esté disponible.
- No sobrescribir el archivo original con una ruta de fallback insegura sin conservar copia recuperable.
- Mantener la copia `.danado` actual cuando el JSON sea inválido y comunicar al usuario que se recuperó un estado vacío; no ocultar la recuperación.

## 6. Integridad de datos y validación

- Comprobar `precio >= 0`, `presupuesto >= 0` y `cantidad >= 1` tanto en UI como en la capa de dominio/datos.
- Usar los límites representables por el modelo (`Long` para importes y `Int` para cantidad), validarlos al escribir y antes de persistir. No truncar silenciosamente números fuera de rango.
- Comprobar multiplicación, suma y resta para evitar overflow de `Long`.
- Corregir `formato(Long)` para que `Long.MIN_VALUE` no provoque un resultado incorrecto al usar `abs()`.
- Si un valor supera el límite permitido, rechazarlo con un mensaje comprensible; no truncarlo silenciosamente.
- Normalizar nombres para detectar duplicados sin alterar la presentación original.
- Mantener la regla existente: agregar un producto ya presente no reemplaza su precio habitual en el catálogo.

## 7. Calidad de código y Compose

- Extraer subcomponentes de `PantallaLista` cuando tengan responsabilidad visual clara (encabezado, resumen, fila de compra, estado vacío).
- Evitar pasar índices por varias capas.
- Usar `collectAsStateWithLifecycle()` como patrón actual.
- Usar `rememberSaveable` para estado efímero que deba sobrevivir recreación cuando sea apropiado.
- Evitar `!!` en callbacks y referencias de elementos que pueden desaparecer; resolver el elemento por ID y manejar el caso nulo.
- Proporcionar `contentDescription` a iconos funcionales y eliminar semántica redundante en iconos decorativos.
- Revisar tamaños de fuente, escalado de fuente y contraste.
- Mantener animaciones breves, respetar configuración de animaciones reducidas cuando aplique y evitar animar toda la pantalla por cambios pequeños.

## 8. Gradle, repositorio y seguridad

- El workflow de GitHub Actions instala Gradle 8.9 y utiliza Java 17; no depende de un Gradle Wrapper en el repositorio.
- Eliminar `app/debug.keystore` del control de versiones y dejar que Android Gradle Plugin gestione la firma debug local.
- Firmar el APK release con una keystore PKCS#12 dedicada, recibida exclusivamente mediante GitHub Actions Secrets.
- No almacenar claves de firma ni contraseñas en el repositorio. Mantener la keystore y su respaldo fuera de Git.
- Excluir keystores, archivos locales, builds, IDE y artefactos temporales mediante `.gitignore`.
- Esta entrega reinicia explícitamente el historial Git como un único commit inicial, por decisión del propietario del proyecto.
- El ZIP de entrega incluye `.git/` para conservar ese commit inicial y el remoto configurado.
- No actualizar SDK, Kotlin, Compose BOM o dependencias de forma indiscriminada; cualquier actualización debe justificarse y compilarse.

## 9. Pruebas y criterios de aceptación

### 9.1 Pruebas unitarias

Cubrir como mínimo:

- JSON actual y JSON antiguo sin identificadores.
- JSON inválido y recuperación de copia `.danado`.
- Importación sin reemplazar los datos cuando el archivo es inválido.
- Serialización y lectura conservando presupuesto, compras y catálogo.
- Precios y cantidades inválidos.
- Subtotal, total y restante en límites numéricos.
- `Long.MIN_VALUE` en formato numérico.
- Duplicados de catálogo y compras repetidas.
- Edición/eliminación por ID.
- Deshacer eliminación.

### 9.2 Pruebas de interfaz/manuales

- Lista vacía y lista con muchos elementos.
- Presupuesto cero, normal y excedido.
- Teclado abierto en todos los diálogos.
- Pantalla estrecha y orientación soportada.
- Tema claro y oscuro.
- Deslizamiento horizontal sin bloquear scroll vertical.
- Cancelación de gesto y acción de deshacer.
- TalkBack/semántica de botones e iconos.
- Importación/exportación con éxito y con error.

### 9.3 Aceptación final

- El proyecto compila en una instalación limpia mediante Gradle Wrapper.
- Las pruebas automatizadas pasan.
- Los archivos JSON existentes se pueden abrir sin pérdida de información.
- Ninguna acción esencial depende exclusivamente de un gesto.
- Las pantallas no presentan desbordamientos con fuentes ampliadas o dispositivos estrechos.
- No hay errores silenciosos de persistencia.
- La interfaz se mantiene visualmente sobria y prioriza la lista de compras.

## 10. Orden de ejecución

### Fase 1 — Fiabilidad

1. Añadir Gradle Wrapper y corregir configuración del keystore.
2. Definir límites de datos y operaciones aritméticas seguras.
3. Separar persistencia y ejecutar I/O en `Dispatchers.IO`.
4. Exponer errores y estados de almacenamiento.
5. Añadir pruebas de modelo y JSON.

### Fase 2 — Identidad y estructura

1. Añadir IDs con migración compatible.
2. Cambiar eventos del ViewModel y listas Compose para usar IDs.
3. Extraer componentes de pantalla y ordenar paquetes sin sobrearquitectura.

### Fase 3 — UI

1. Refinar jerarquía de la pantalla principal.
2. Compactar resumen financiero y filas.
3. Mejorar estados vacíos, diálogos y accesibilidad.
4. Añadir búsqueda y ordenación al catálogo.

### Fase 4 — Gestos y acabado

1. Implementar swipe-to-delete con deshacer.
2. Añadir alternativas accesibles a las acciones gestuales.
3. Ajustar animaciones, tamaños y comportamiento en pantallas pequeñas.
4. Ejecutar pruebas completas y revisión visual.

## 11. Reglas para el agente implementador

- Leer este documento y el código actual antes de modificar archivos.
- Trabajar por fases y mantener cambios pequeños y revisables.
- No reescribir la aplicación desde cero.
- No eliminar funcionalidades existentes: presupuesto, lista, catálogo, edición, eliminación, importación y exportación deben seguir funcionando.
- No cambiar el formato JSON de forma incompatible.
- No inventar resultados de compilación o pruebas. Informar exactamente qué comandos se ejecutaron y sus resultados.
- Si una decisión requiere cambiar reglas de negocio, detenerse y documentar la alternativa antes de aplicarla.
- Actualizar este documento si una limitación técnica obliga a cambiar el plan.
- Al terminar cada fase, entregar resumen de archivos modificados, decisiones, pruebas ejecutadas y problemas pendientes.


---

## 12. Registro de implementación (30-11-2026)

### Aplicado en el código

- `Compra` y `Producto` incorporan identificadores UUID con valores predeterminados.
- El lector acepta los JSON anteriores sin IDs, crea identificadores y los persiste al completar la primera carga.
- La serialización conserva `presupuesto`, `compras` y `catalogo`, y agrega el campo `id` a cada elemento.
- La migración solo repuebla el catálogo desde compras cuando detecta registros antiguos sin ID; borrar un producto del catálogo ya no hace que reaparezca al reiniciar.
- La migración solo repuebla el catálogo desde compras cuando detecta registros antiguos sin ID; borrar un producto del catálogo ya no hace que reaparezca al reiniciar.
- Los cálculos de subtotal, total y restante usan operaciones comprobadas; los datos inválidos y desbordamientos se rechazan.
- La escritura usa temporal sincronizado y reemplazo atómico cuando el sistema de archivos lo permite; el fallback conserva respaldo.
- La carga, persistencia, importación y exportación se ejecutan fuera del hilo principal. Las mutaciones se serializan mediante `Mutex` y revierten el estado si el guardado falla.
- Los errores de carga/importación/exportación y persistencia se muestran mediante snackbar; las cancelaciones de corrutinas no se convierten en errores de usuario.
- Edición y eliminación se dirigen por ID; las listas usan claves estables.
- El borrado por deslizamiento es de derecha a izquierda y ofrece una acción de deshacer asociada al elemento eliminado. La edición mantiene una alternativa accesible para eliminar.
- El catálogo incluye búsqueda insensible a mayúsculas y orden por nombre/precio.
- Se compactaron el resumen financiero y las filas, se mejoraron los estados vacíos y se amplió la validación de campos numéricos. El presupuesto sin definir se indica en pantalla sin abrir diálogos automáticamente y no se presenta como gasto excedido.
- La lista muestra una indicación discreta para descubrir el gesto de edición/eliminación; el progreso del presupuesto no muestra porcentajes engañosos cuando no hay presupuesto.
- Se eliminó la configuración de un keystore local y se amplió `.gitignore`.
- Se añadieron pruebas unitarias para migración JSON, persistencia de IDs, duplicados y desbordamientos.

### Pendiente de validación

- Ejecutar `gradle testDebugUnitTest` y `gradle assembleDebug` en un equipo con Android SDK y Gradle 8.9.
- Verificar visualmente tema claro/oscuro, tamaños de fuente ampliados, dispositivos estrechos, teclado y TalkBack.
- Incorporar Gradle Wrapper cuando se disponga de la distribución/artefactos oficiales. No se ha creado un wrapper incompleto o ficticio.
- Comprobar el comportamiento de escritura atómica en el dispositivo Android objetivo.

Este registro no afirma que el proyecto haya compilado: la sesión de edición no dispone de Gradle ni Android SDK instalados.
