# Firma permanente de ListaCompras

Esta versión usa una keystore PKCS#12 de producción, exclusiva para ListaCompras. No es la antigua `debug.keystore` y no debe añadirse al repositorio.

## Secrets obligatorios

En GitHub abre `Settings → Secrets and variables → Actions → New repository secret` y crea:

| Nombre | Valor |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Contenido completo del archivo `ANDROID_KEYSTORE_BASE64.txt` entregado por separado |
| `ANDROID_KEYSTORE_PASSWORD` | Contraseña indicada en el paquete privado de firma |
| `ANDROID_KEY_ALIAS` | `listacompras-release` |
| `ANDROID_KEY_PASSWORD` | La misma contraseña indicada en el paquete privado de firma |

No publiques estos valores en Issues, commits, archivos del proyecto ni mensajes públicos.

## Compilación

El workflow `.github/workflows/build.yml` se ejecuta al hacer push a `main` o manualmente. Instala Java 17 y Gradle 8.9, valida los secretos y el alias, ejecuta `testDebugUnitTest` y compila `assembleRelease`. El APK firmado queda en los artefactos de la ejecución de GitHub Actions.

Si falta un secreto, el workflow falla deliberadamente; no genera un APK con una firma alternativa.

## Custodia de la clave

Conserva al menos dos copias privadas de `listacompras-release.p12`, en ubicaciones seguras e independientes. La keystore y sus contraseñas son necesarias para publicar futuras actualizaciones de esta aplicación. Si se pierden, no podrás actualizar instalaciones firmadas con esta clave.

La keystore no está incluida en este repositorio. El archivo privado de firma se entrega por separado. No lo subas a GitHub.

## Identidad de la aplicación

- `applicationId`: `com.zabletmist.listacompras`
- `versionName`: `1.0.0`
- `versionCode`: `1`
- Firma: keystore PKCS#12 dedicada a ListaCompras

Esta es una instalación nueva. Desinstala la versión anterior antes de instalar este APK, ya que la firma será diferente. Desinstalar puede borrar los datos locales de la aplicación.
