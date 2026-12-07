# Build and release G7 Direct

[Español](#español)

This guide is for repository maintainers. To install a published APK on a watch, follow the [installation guide](instalacion.md).

## Build a debug APK

1. Open the project root in Android Studio. Install the **Android SDK 37.0 platform** under **Tools → SDK Manager** and configure the Gradle JDK (version 17 or later). The SDK level is used to compile the app. The watch can run an earlier version of Android. [Gradle Java requirements](https://developer.android.com/build/jdks) · [Android Gradle Plugin 9.1](https://developer.android.com/build/releases/agp-9-1-0-release-notes)
2. Run the tests and build from the project root. The first build may need internet access to download Gradle and the dependencies.

   **Windows PowerShell**

   ```powershell
   .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
   ```

   **macOS or Linux**

   ```bash
   bash ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```

3. The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The debug build includes diagnostic screens. Use this APK for your own checks and prepare a **release** build for distribution.

## Before making the repository public

- [ ] **License and attribution.** Keep the GPL-3.0-or-later license for project code and the notices for third-party components. Link each release to the source code and build instructions for that APK. [WearG7 license](../LICENSE) · [Juggluco notice](../app/src/main/resources/juggluco/NOTICE.txt)
- [ ] **Source and commit history privacy.** Review the commits you intend to publish, especially specifications, diagnostics, and test addresses. The address previously used in debug builds was removed from the current code and remains in older local history. Exclude personal data, credentials, local settings, and signing keys from anything you share.
- [ ] **Sensor authentication.** The current local build includes a shared private key for sensor authentication. Replace that dependency with an authentication mechanism authorized for distribution, and keep that credential out of the history you intend to publish. Android app signing is separate from sensor authentication.
- [ ] **Signed installer.** In Android Studio, choose **Build → Generate Signed Bundle / APK → APK**, select the `app` module, and choose the **release** build variant. Store the keystore outside Git and keep a protected backup. Updates to the same package must use the same release signing key and increment `versionCode`. [Sign an APK in Android Studio](https://developer.android.com/studio/publish/app-signing)
- [ ] **On-device testing.** Install the signed APK on a test watch. Check setup and the first reading, several updates with the screen off, notifications, pause and resume, switching sensors, and updating from the previous build if one exists. If Nightscout is part of the release, check uploads against a test server. Record the watch and versions tested and which checks remain open.
- [ ] **First GitHub release.** Draft a GitHub **Release** for the corresponding commit and attach the signed APK. Include the version, tested hardware, known limitations, and a link to the installation guide. Before publishing, verify that the attachment downloads and matches the APK you tested. [How to create a GitHub release](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository)

Gradle tests verify automated behavior. Watch and sensor compatibility must be checked on the actual hardware. [Validation of recent changes (Spanish)](../specs/034-desemparejar-sensor/validation.md)

---

# Español

**Compilar y publicar G7 Direct**

Esta guía está dirigida a quien mantiene el repositorio. Para instalar una APK ya publicada en un reloj, usa la [guía de instalación](instalacion.md#español).

## Compilar una APK de prueba

1. Abre la raíz del proyecto con Android Studio. Instala la **plataforma Android SDK 37.0** desde **Tools → SDK Manager** y configura el JDK de Gradle (17 como mínimo). El reloj puede usar una versión de Android anterior. El nivel 37 se usa para compilar. [Requisitos de Java para Gradle](https://developer.android.com/build/jdks) · [Android Gradle Plugin 9.1](https://developer.android.com/build/releases/agp-9-1-0-release-notes)
2. Ejecuta las pruebas y compila desde la raíz del proyecto. La primera compilación puede necesitar Internet para descargar Gradle y las dependencias.

   **Windows PowerShell**

   ```powershell
   .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
   ```

   **macOS o Linux**

   ```bash
   bash ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```

3. Encontrarás la APK de prueba en `app/build/outputs/apk/debug/app-debug.apk`. La variante de depuración incluye pantallas de diagnóstico. Usa esta APK para comprobaciones propias y prepara la variante **release** para distribuir a otras personas.

## Antes de hacer público el repositorio

- [ ] **Licencia y atribuciones.** Conserva la licencia GPL-3.0-or-later del código propio y los avisos de los componentes de terceros. Enlaza desde cada Release el código fuente correspondiente a la APK y sus instrucciones de compilación. [Licencia de WearG7](../LICENSE) · [Aviso de Juggluco](../app/src/main/resources/juggluco/NOTICE.txt)
- [ ] **Privacidad del código y del historial.** Revisa los commits que vayas a publicar, en particular las especificaciones, los diagnósticos y las direcciones de prueba. La dirección que antes se usaba en depuración se eliminó del código actual y sigue en el historial local anterior. Excluye del contenido que compartas los datos personales, las credenciales, las configuraciones locales y las claves de firma.
- [ ] **Autenticación del sensor.** La compilación local actual incluye una clave privada compartida para autenticarse ante el sensor. Sustituye esa dependencia por un mecanismo de autenticación autorizado para distribución y prepara el historial que se vaya a subir sin esa credencial. La firma de instalación de Android es independiente de la autenticación ante el sensor.
- [ ] **Instalador firmado.** En Android Studio, usa **Build → Generate Signed Bundle / APK → APK**, selecciona el módulo `app` y la variante **release**. Guarda el almacén de claves fuera de Git y conserva una copia protegida. Las actualizaciones del mismo paquete deben conservar la firma de publicación y aumentar el `versionCode`. [Firma de APK en Android Studio](https://developer.android.com/studio/publish/app-signing)
- [ ] **Prueba física.** Instala la APK firmada en un reloj de prueba. Comprueba el alta y la primera lectura, varias actualizaciones con la pantalla apagada, los avisos, la pausa, la reanudación, el cambio de sensor y una actualización desde la compilación anterior si existe. Si incluyes Nightscout en el alcance de la versión, comprueba el envío con un servidor de prueba. Registra el reloj y las versiones probadas junto con las comprobaciones pendientes.
- [ ] **Primera versión en GitHub.** Crea un borrador de **Release** para el commit correspondiente y adjunta la APK firmada. Incluye la versión, el equipo probado, los límites conocidos y un enlace a la guía de instalación. Comprueba que se puede descargar el adjunto y que corresponde a la APK probada antes de publicar la versión. [Cómo crear una Release en GitHub](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository)

Las pruebas de Gradle comprueban el comportamiento automatizado. La compatibilidad con el reloj y el sensor se comprueba físicamente. [Validación de los cambios recientes](../specs/034-desemparejar-sensor/validation.md)
