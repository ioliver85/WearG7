# Install G7 Direct on your watch

[Español](#español)

> The G7 Direct APK is awaiting release. This guide describes the steps to follow once an installer is available.

These steps apply to Windows, macOS, and Linux with a watch that supports **Wireless debugging**. Connect your watch and computer to the same Wi-Fi network. Menu names may vary with your watch model and language.

## 1. Get the two downloads

1. On the repository's GitHub home page, open **Releases**. If an installer is available, open **Assets** for that release and download the file ending in `.apk`. That is the installer. [How GitHub Releases work](https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository)
2. Download and extract **Android SDK Platform-Tools** for your computer. It includes `adb`, the tool you'll use to send the app to the watch. Copy the installer into the `platform-tools` folder and name the copy `g7-direct.apk`. Make sure the filename ends in a single `.apk` extension. [Official Platform-Tools download](https://developer.android.com/tools/releases/platform-tools)
3. Open a terminal in that folder. On Windows, type `powershell` in the File Explorer address bar and press Enter. On macOS or Linux, type `cd ` (with a trailing space), drag the `platform-tools` folder into the terminal, and press Enter.

## 2. Prepare the watch

1. On Pixel Watch, open **Settings → System → About → Versions → Build number**. Tap **Build number** seven times to enable developer options. [Android developer options guide](https://developer.android.com/studio/debug/dev-options)
2. Go back to **Settings → Developer options**. Turn on **ADB debugging**, then **Wireless debugging**. If the watch asks whether to allow debugging on this network, allow it on your trusted network.
3. Under **Wireless debugging**, tap **Pair new device**. The watch shows an IP address, a port (the numbers after `:`), and a temporary pairing code. Leave that screen open for the next step. [Wear OS Wi-Fi debugging guide](https://developer.android.com/training/wearables/get-started/debug-wifi)

## 3. Connect the computer and install the app

The commands below are for **Windows PowerShell**. On **macOS or Linux**, replace `./adb.exe` with `./adb` at the start of each line. Enter one command at a time and press Enter.

1. Replace `WATCH_IP:PAIRING_PORT` with the IP address and port displayed under **Pair new device**, keeping the colon between them.

   ```powershell
   ./adb.exe pair WATCH_IP:PAIRING_PORT
   ```

   When prompted, enter the temporary code shown on the watch. This pairs the computer and watch. You'll use the four-digit sensor code later, inside G7 Direct.

2. On the watch, return to the main **Wireless debugging** screen and find the connection IP address and port there. This is usually a different port from the one you just used. Use these values in the next command.

   ```powershell
   ./adb.exe connect WATCH_IP:CONNECTION_PORT
   ./adb.exe devices
   ```

   Continue when the watch appears in the list with the status `device`. If multiple devices are listed, use `./adb.exe -s WATCH_IP:CONNECTION_PORT install -r g7-direct.apk` to select the watch.

3. Install the file and wait for the terminal to show `Success`.

   ```powershell
   ./adb.exe install -r g7-direct.apk
   ```

4. Open the app list on your watch and look for **G7 Direct**, with a turquoise drop icon. You can now turn off **Wireless debugging** and **ADB debugging**. Leave Bluetooth on and [connect your sensor](uso.md#connect-your-sensor).

## Update or uninstall

- **Update.** Download the new installer from the same repository and repeat the installation using `install -r`. Android keeps the app data if it accepts an update signed with the same key. If you see `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, ask the repository maintainer for an installer with the same signing key as the previous version. Uninstalling to switch keys clears the saved pairing and local Nightscout settings. [How Android verifies app signatures during updates](https://developer.android.com/studio/publish/app-signing)
- **Uninstall.** Open **Settings → Apps** on the watch, find **G7 Direct**, and select **Uninstall**. If the sensor still appears as paired in the watch's Bluetooth settings, you can forget it there. Manage any readings already uploaded to Nightscout on that server.

## If your computer cannot find the watch

| What you see | What to do |
| --- | --- |
| The terminal cannot find `adb` | Check that you opened the terminal inside the extracted `platform-tools` folder. |
| The pairing code expired | Open **Pair new device** again and use the new code and port. |
| The watch is missing from `devices`, shows as `offline`, or fails to connect | Check that both devices are on the same network and that the `connect` port is the one on the main wireless debugging screen. If you are on a guest network, try your home network. |
| The terminal cannot find `g7-direct.apk` | Check the filename and make sure the APK is in the same folder as `adb`. |
| Android says the watch OS is too old | Check the watch model and Wear OS version. The app requires Android 11 (API 30) or later on the watch. |

[Troubleshoot wireless debugging on Wear OS](https://developer.android.com/training/wearables/get-started/debug-wifi#troubleshooting)

---

# Español

**Instalar G7 Direct en el reloj**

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
