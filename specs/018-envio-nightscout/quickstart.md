# Guía de validación — Envío a Nightscout

## Preparación

- Usar una instancia Nightscout de pruebas con HTTPS válido, seguridad v3 activa y las capacidades del [contrato](contracts/nightscout.md).
- Preparar un token con permiso para crear entradas, otro de solo lectura y un valor inválido. Habilitar lectura pública en la instancia de pruebas para comprobar que esta no genera un falso éxito.
- Usar fixtures sintéticos para lecturas normales, «BAJO», repetidas y rechazadas. Para la comprobación física usar un reloj con acceso a la instancia y un sensor de pruebas. Guardar evidencias sin credenciales, identificadores ni glucosa personal.

Desde la raíz del repositorio, una vez implementada la funcionalidad:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Comprobación

| Escenario | Pasos | Resultado esperado |
| --- | --- | --- |
| Prueba de conexión | Desde «Nightscout», probar los tres tokens sin guardar. Comparar el historial antes y después. | Éxito, permiso insuficiente y token rechazado, respectivamente. Cada prueba termina en 15 s y añade cero entradas. |
| Envío inicial y periódico | Guardar y activar. Recibir una lectura inicial y dos periódicas, al menos una con la pantalla apagada. Comparar valor y hora con los de admisión. | Una entrada por lectura dentro de 15 s con red disponible. Registrar versiones de reloj, app e instancia, y estado de pantalla y red. |
| Duplicados y «BAJO» | En pruebas automatizadas, repetir la lectura en la transición inicial a periódica, volver a presentar un estado y simular una lectura rechazada y una «BAJO». | Cero publicaciones por repetición o rechazo. La lectura «BAJO» conserva el valor original en el envío. |
| Persistencia | Reabrir WearG7, desactivar y recibir dos lecturas. Borrar la configuración y reabrir. | Se conservan los ajustes guardados y el token aparece oculto. Desactivar impide nuevos envíos y borrar elimina los ajustes. |
| Red caída | Bloquear acceso al servidor durante dos lecturas y restaurarlo antes de la siguiente. Simular también expiración, respuesta ambigua y redirección. | La adquisición continúa. Se envía la siguiente lectura nueva, sin recuperar las anteriores. No se reenvía el POST tras un fallo ambiguo. |
| Cambios concurrentes | Retrasar la respuesta HTTP mientras se cambia URL, se borra la configuración o se edita el formulario. | El trabajo anterior queda invalidado. Se cierran llamadas y se liberan recursos. El resultado de prueba obsoleto se descarta. |
| Pantalla apagada y Doze | Verificar una recepción real con pantalla apagada y repetir en condiciones de reposo, anotando si hay red disponible. | Con red disponible se cumple el plazo. Si el sistema bloquea la red, el intento termina en plazo y la adquisición sigue. |

Verificar legibilidad, navegación y controles táctiles en el reloj. Registrar por separado el resultado automatizado, el comportamiento observado en reposo y la interoperabilidad real con Nightscout.

## Resultado de la verificación — 2026-11-13

- `.\gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug` completado con el JBR de Android Studio. Pasaron 395 pruebas unitarias, incluidas 8 nuevas de Nightscout. Se generó `app/build/outputs/apk/debug/app-debug.apk`.
- Las pruebas de contrato usan un servidor local simulado. Verifican la publicación SGV, las respuestas de Nightscout, la comprobación mediante GET y la ausencia de reenvío del POST. Las pruebas de flujo cubren admisión inicial y periódica, ajustes, cambios de borrador y plazo de envío.
- Pendiente T021. ADB no detectó un reloj. Quedan por verificar una instancia real, la UI física, tres lecturas consecutivas y el comportamiento con pantalla apagada y Doze.
