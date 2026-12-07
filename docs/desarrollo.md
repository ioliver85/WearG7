# Compilar y publicar G7 Direct

Esta guía está dirigida a quien mantiene el repositorio. Para instalar una APK ya publicada en un reloj, usa la [guía de instalación](instalacion.md).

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
