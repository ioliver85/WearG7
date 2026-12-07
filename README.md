# G7 Direct (WearG7)

[Español](#español)

> **Project status.** This repository contains the G7 Direct source code and guides. The APK is awaiting release.

View the latest reading from your **Dexcom G7** sensor on a **Wear OS** watch. The watch receives glucose readings directly from the sensor over Bluetooth. Viewing readings in G7 Direct requires neither a companion phone app from this project nor internet access on the watch.

> **Independent, experimental project.** Use G7 Direct as an additional display and keep using your usual monitoring and alert system. Follow your usual system's instructions for treatment decisions. If your sensor reading does not match your symptoms or expectations, Dexcom advises using a blood glucose meter. [Dexcom G7 safety information](https://www.dexcom.com/es-ES/dexcom-g7?ipc=US)

## Before you start

- **A Wear OS watch with Bluetooth.** The project has been tested with a **Google Pixel Watch 3 and a Dexcom G7**. The minimum requirement is Wear OS based on Android 11 (API 30). Compatibility with other watches remains unconfirmed. Apple Watch support is outside the scope of the app.
- **An active Dexcom G7 and its four-digit pairing code.** The code is on the applicator. Compatibility with other Dexcom variants and models remains unconfirmed. [Where to find the code](https://www.dexcom.com/es-ES/faqs/que-hay-de-novedad-en-dexcom-g7)
- **A computer on the same Wi-Fi network as your watch** for installation and updates.

## Get started

1. **[Read the installation guide](docs/instalacion.md).** It covers the requirements and the steps to follow once an APK is available.
2. **[Connect your sensor and check the first reading](docs/uso.md#connect-your-sensor).** Open **G7 Direct** on the watch, enter the sensor code, and tap **Conectar sensor** (Connect sensor).
3. **[Find out what to do if the connection drops](docs/uso.md#troubleshooting).** The same guide explains how to pause the connection and switch sensors.

## What you'll see on the watch

- The latest glucose reading in **mg/dL**, how long ago it was taken, and the change from the previous reading when it can be calculated.
- Background tracking that attempts to get a new reading about every five minutes, even with the screen off. Gaps are possible. Glucose history and backfill are outside the scope of this version.
- An optional notification when the watch misses an expected reading. Your usual system still handles high and low glucose alerts.
- If you already use **Nightscout**, you can [send new readings to it](docs/nightscout.md). Uploads are off by default and require internet access on the watch.

The project has displayed readings from a Dexcom G7 on a Pixel Watch 3 in earlier tests. The current version still needs on-device checks for receiving readings while the watch is idle, notifications, and unpairing.

## Help, privacy, and source code

- **Found a problem?** Use GitHub **Issues** if enabled. Include the watch model, Wear OS version, and any message the app displayed. Keep your sensor code, readings, and credentials private.
- [What data the watch stores and when it sends it](docs/privacidad.md).

WearG7 documentation is available under the **GNU GPL version 3 or later**. [License](LICENSE)

---

# Español

> **Estado del proyecto.** Este repositorio contiene el código fuente y las guías de G7 Direct. La APK está pendiente de publicación.

Consulta la última lectura de tu sensor **Dexcom G7** en un reloj **Wear OS**. El reloj recibe la glucosa directamente del sensor por Bluetooth. Para ver la lectura en G7 Direct no hace falta instalar otra aplicación de este proyecto en el móvil ni tener Internet en el reloj.

> **Proyecto independiente y experimental.** Usa G7 Direct como pantalla adicional y mantén tu sistema habitual de monitorización y alertas. Para tomar decisiones de tratamiento, sigue las instrucciones de tu sistema habitual. Si la lectura del sensor no coincide con lo que sientes o con lo que esperabas, Dexcom indica que uses un glucómetro. [Información de seguridad de Dexcom G7](https://www.dexcom.com/es-ES/dexcom-g7?ipc=US)

## Antes de empezar

- **Un reloj Wear OS con Bluetooth.** El proyecto se ha probado con un **Google Pixel Watch 3 y un Dexcom G7**. El mínimo técnico es Wear OS basado en Android 11 (API 30). La compatibilidad con otros relojes queda por confirmar. El Apple Watch queda fuera del alcance de esta app.
- **Un Dexcom G7 en uso y su código de emparejamiento de cuatro cifras.** Lo encontrarás en el aplicador. La compatibilidad con otras variantes y modelos de Dexcom queda por confirmar. [Dónde encontrar el código](https://www.dexcom.com/es-ES/faqs/que-hay-de-novedad-en-dexcom-g7)
- **Un ordenador y la misma red Wi‑Fi que el reloj** para instalar la app con esta guía. El ordenador se usa para la instalación y las actualizaciones.

## Empieza aquí

1. **[Consulta la guía de instalación](docs/instalacion.md#español).** Puedes ver los requisitos y los pasos que seguirás cuando haya una APK disponible.
2. **[Cómo conectar el sensor y comprobar la primera lectura](docs/uso.md#conecta-tu-sensor).** Abre **G7 Direct** en el reloj, escribe el código del sensor y toca **Conectar sensor**.
3. **[Consulta qué hacer si se pierde la conexión](docs/uso.md#si-algo-falla).** La misma guía explica cómo pausar la conexión y cómo cambiar de sensor.

## Qué verás en el reloj

- La última glucosa recibida en **mg/dL**, el tiempo que ha pasado desde la lectura y el cambio respecto a la lectura anterior cuando se puede calcular.
- Un seguimiento que intenta obtener una lectura nueva aproximadamente cada cinco minutos, incluso con la pantalla apagada. Pueden perderse lecturas. El historial y la recuperación de lecturas perdidas quedan fuera de esta versión.
- Un aviso opcional si el reloj pierde una lectura prevista. Las alertas de glucosa alta y baja siguen a cargo de tu sistema habitual.
- Si ya tienes **Nightscout**, puedes [enviar allí las lecturas nuevas](docs/nightscout.md#español). El envío empieza desactivado y requiere Internet en el reloj.

El proyecto ha mostrado lecturas con un Pixel Watch 3 y un Dexcom G7 en pruebas previas. En la versión actual quedan comprobaciones físicas pendientes, entre ellas la recepción en reposo, los avisos y el desemparejamiento.

## Ayuda, privacidad y código

- **¿Has encontrado un problema?** Usa **Issues** en GitHub si está habilitado. Indica el modelo de reloj, la versión de Wear OS y el mensaje de la app. Mantén en privado tu código del sensor, tus lecturas y tus credenciales.
- [Qué datos se guardan y cuándo salen del reloj](docs/privacidad.md#español).

La documentación de WearG7 se ofrece bajo la **GNU GPL versión 3 o posterior**. [Licencia](LICENSE)
