# Instalar G7 Direct en el reloj

> La APK de G7 Direct está pendiente de publicación. Esta guía describe los pasos para cuando haya un instalador disponible.

Estos pasos sirven para Windows, macOS y Linux con un reloj que ofrece **Depuración inalámbrica**. Ten a mano el reloj y el ordenador conectados a la misma red Wi‑Fi. Los nombres de los menús pueden variar según el modelo y el idioma del reloj.

## 1. Consigue los dos archivos necesarios

1. En la página principal del repositorio de GitHub, abre **Releases** (versiones). Si hay una versión con instalador, abre **Assets** (archivos de la versión) y descarga el archivo que termina en `.apk`. Ese es el instalador. El archivo APK debe aparecer en la lista de descargas de la versión. [Cómo funcionan las versiones en GitHub](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository)
2. Descarga y descomprime **Android SDK Platform‑Tools** para tu ordenador. Incluye `adb`, la herramienta que usaremos para enviar la app al reloj. Crea una copia del instalador en la carpeta `platform-tools` y ponle el nombre `g7-direct.apk`. Conserva una sola extensión `.apk`. [Descarga oficial de Platform‑Tools](https://developer.android.com/tools/releases/platform-tools)
3. Abre una terminal en esa carpeta. En Windows, escribe `powershell` en la barra de direcciones del Explorador y pulsa Intro. En macOS o Linux, puedes escribir `cd ` (con un espacio), arrastrar la carpeta `platform-tools` a la terminal y pulsar Intro.

## 2. Prepara el reloj

1. En el Pixel Watch, abre **Ajustes → Sistema → Información → Versiones → Número de compilación**. Pulsa **Número de compilación** siete veces para activar las opciones de desarrollador. [Guía de opciones de desarrollador de Android](https://developer.android.com/studio/debug/dev-options)
2. Vuelve a **Ajustes → Opciones de desarrollador**. Activa **Depuración ADB** y después **Depuración inalámbrica**. Si el reloj pregunta si permites la depuración en esa red, acepta en tu red de confianza.
3. Dentro de **Depuración inalámbrica**, toca **Vincular nuevo dispositivo**. El reloj muestra una dirección con números separados por puntos, un puerto (los números después de `:`) y un código temporal. Mantén abierta esa pantalla para el paso siguiente. [Guía de conexión por Wi‑Fi de Wear OS](https://developer.android.com/training/wearables/get-started/debug-wifi)

## 3. Conecta el ordenador e instala la aplicación

Los comandos de abajo son para **Windows PowerShell**. En **macOS o Linux**, sustituye `./adb.exe` por `./adb` al inicio de cada línea. Escribe un comando cada vez y pulsa Intro.

1. Cambia `DIRECCION_DEL_RELOJ:PUERTO_DE_VINCULACION` por la dirección y el puerto que muestra **Vincular nuevo dispositivo**, manteniendo los dos puntos que separan ambos.

   ```powershell
   ./adb.exe pair DIRECCION_DEL_RELOJ:PUERTO_DE_VINCULACION
   ```

   Cuando el ordenador lo pida, escribe el código temporal que muestra el reloj. Este código vincula el ordenador y el reloj. El código de cuatro cifras del sensor se usa más tarde, dentro de G7 Direct.

2. En el reloj, vuelve a la pantalla principal de **Depuración inalámbrica**. Lee allí la dirección y el puerto de conexión. Suele ser un puerto distinto del que acabas de usar. Pon estos valores en el siguiente comando.

   ```powershell
   ./adb.exe connect DIRECCION_DEL_RELOJ:PUERTO_DE_CONEXION
   ./adb.exe devices
   ```

   Continúa cuando tu reloj aparezca en la lista con el estado `device`. Si hay varios, usa `./adb.exe -s DIRECCION_DEL_RELOJ:PUERTO_DE_CONEXION install -r g7-direct.apk` para elegir el reloj.

3. Instala el archivo y espera a que la terminal muestre `Success`.

   ```powershell
   ./adb.exe install -r g7-direct.apk
   ```

4. Abre la lista de aplicaciones del reloj y busca **G7 Direct**, con el icono de una gota turquesa. Ya puedes desactivar **Depuración inalámbrica** y **Depuración ADB**. Mantén Bluetooth activo y [conecta tu sensor](uso.md#conecta-tu-sensor).

## Actualizar o desinstalar

- **Actualizar.** Descarga el instalador nuevo del mismo repositorio y repite la instalación con `install -r`. Android conserva los datos de la app si acepta la actualización con la misma firma. Si aparece `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, pide al responsable del repositorio un instalador con la misma firma que la versión anterior. Al desinstalar para cambiar de firma, perderás el emparejamiento guardado y la configuración local de Nightscout. [Cómo verifica Android la firma al actualizar](https://developer.android.com/studio/publish/app-signing)
- **Desinstalar.** Abre **Ajustes → Aplicaciones** en el reloj, busca **G7 Direct** y elige **Desinstalar**. Si el sensor sigue apareciendo como vinculado en los ajustes Bluetooth del reloj, puedes olvidar ese vínculo allí. Tus lecturas ya enviadas a Nightscout se gestionan desde ese servidor.

## Si el ordenador no encuentra el reloj

| Lo que aparece | Qué hacer |
| --- | --- |
| `adb` no se encuentra | Comprueba que abriste la terminal dentro de la carpeta `platform-tools` descomprimida. |
| El código de vinculación caducó | Vuelve a abrir **Vincular nuevo dispositivo** y usa el código y el puerto nuevos. |
| El reloj no aparece en `devices`, dice `offline` o falla la conexión | Comprueba que ambos dispositivos están en la misma red y que el puerto de `connect` es el de la pantalla principal de depuración. Si usas una red de invitados, prueba en tu red doméstica. |
| La terminal no encuentra `g7-direct.apk` | Comprueba el nombre del archivo y que esté en la misma carpeta que `adb`. |
| Android indica que el sistema es demasiado antiguo | Comprueba el modelo y la versión de Wear OS. La app requiere Android 11 (API 30) o posterior en el reloj. |

[Solución de problemas de depuración inalámbrica de Wear OS](https://developer.android.com/training/wearables/get-started/debug-wifi#troubleshooting)
