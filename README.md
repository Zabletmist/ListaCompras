# ListaCompras

Aplicación Android de lista de compras y control de presupuesto, desarrollada en Kotlin con Jetpack Compose y Material 3. El tema claro/oscuro sigue la configuración del sistema y los datos se guardan localmente.

## Funciones

- Presupuesto, importe gastado, restante y barra de uso.
- Agregar productos desde el catálogo o crear uno nuevo.
- Editar compras y eliminar con deslizamiento; la eliminación ofrece Deshacer.
- Catálogo permanente con búsqueda por nombre y orden por nombre o precio.
- Importación y exportación de `datos_compra.json`.
- Migración automática de archivos antiguos sin identificadores.
- Copia de recuperación cuando el archivo interno no se puede leer.

## Compilación automática

Cada push a `main` ejecuta GitHub Actions. El workflow utiliza Java 17 y Gradle 8.9, ejecuta las pruebas unitarias y genera un APK release firmado.

Antes del primer push, configura los cuatro secretos indicados en [`FIRMA_GITHUB_ACTIONS.md`](FIRMA_GITHUB_ACTIONS.md). La keystore privada no forma parte del repositorio.

## Version inicial

- `applicationId`: `com.zabletmist.listacompras`
- `versionName`: `1.0.0`
- `versionCode`: `1`

## Estructura

- `app/src/main`: aplicación Android.
- `app/src/test`: pruebas unitarias.
- `tools/kotlin-puro`: comprobaciones Kotlin/JVM independientes.
- `.github/workflows/build.yml`: compilación automática del APK.
