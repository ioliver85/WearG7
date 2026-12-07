# G7 Direct (WearG7)

> **Estado del proyecto.** Aquí puedes consultar las guías de G7 Direct. El código de la app y el instalador están pendientes de publicación.

Consulta la última lectura de tu sensor **Dexcom G7** en un reloj **Wear OS**. El reloj recibe la glucosa directamente del sensor por Bluetooth. Para ver la lectura en G7 Direct no hace falta instalar otra aplicación de este proyecto en el móvil ni tener Internet en el reloj.

> **Proyecto independiente y experimental.** Usa G7 Direct como pantalla adicional y mantén tu sistema habitual de monitorización y alertas. Para tomar decisiones de tratamiento, sigue las instrucciones de tu sistema habitual. Si la lectura del sensor no coincide con lo que sientes o con lo que esperabas, Dexcom indica que uses un glucómetro. [Información de seguridad de Dexcom G7](https://www.dexcom.com/es-ES/dexcom-g7?ipc=US)

## Antes de empezar

- **Un reloj Wear OS con Bluetooth.** El proyecto se ha probado con un **Google Pixel Watch 3 y un Dexcom G7**. El mínimo técnico es Wear OS basado en Android 11 (API 30). La compatibilidad con otros relojes queda por confirmar. El Apple Watch queda fuera del alcance de esta app.
- **Un Dexcom G7 en uso y su código de emparejamiento de cuatro cifras.** Lo encontrarás en el aplicador. La compatibilidad con otras variantes y modelos de Dexcom queda por confirmar. [Dónde encontrar el código](https://www.dexcom.com/es-ES/faqs/que-hay-de-novedad-en-dexcom-g7)
- **Un ordenador y la misma red Wi‑Fi que el reloj** para instalar la app con esta guía. El ordenador se usa para la instalación y las actualizaciones.

## Empieza aquí

1. **[Consulta la guía de instalación](docs/instalacion.md).** Puedes ver los requisitos y los pasos que seguirás cuando haya una APK disponible.
2. **[Cómo conectar el sensor y comprobar la primera lectura](docs/uso.md#conecta-tu-sensor).** Abre **G7 Direct** en el reloj, escribe el código del sensor y toca **Conectar sensor**.
3. **[Consulta qué hacer si se pierde la conexión](docs/uso.md#si-algo-falla).** La misma guía explica cómo pausar la conexión y cómo cambiar de sensor.

## Qué verás en el reloj

- La última glucosa recibida en **mg/dL**, el tiempo que ha pasado desde la lectura y el cambio respecto a la lectura anterior cuando se puede calcular.
- Un seguimiento que intenta obtener una lectura nueva aproximadamente cada cinco minutos, incluso con la pantalla apagada. Pueden perderse lecturas. El historial y la recuperación de lecturas perdidas quedan fuera de esta versión.
- Un aviso opcional si el reloj pierde una lectura prevista. Las alertas de glucosa alta y baja siguen a cargo de tu sistema habitual.
- Si ya tienes **Nightscout**, puedes [enviar allí las lecturas nuevas](docs/nightscout.md). El envío empieza desactivado y requiere Internet en el reloj.

El proyecto ha mostrado lecturas con un Pixel Watch 3 y un Dexcom G7 en pruebas previas. En la versión actual quedan comprobaciones físicas pendientes, entre ellas la recepción en reposo, los avisos y el desemparejamiento.

## Ayuda, privacidad y código

- **¿Has encontrado un problema?** Usa **Issues** en GitHub si está habilitado. Indica el modelo de reloj, la versión de Wear OS y el mensaje de la app. Mantén en privado tu código del sensor, tus lecturas y tus credenciales.
- [Qué datos se guardan y cuándo salen del reloj](docs/privacidad.md).

La documentación de WearG7 se ofrece bajo la **GNU GPL versión 3 o posterior**. [Licencia](LICENSE)
