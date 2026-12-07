# Validación del desemparejamiento

## Ejecutada el 23 de noviembre de 2026

- `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug` completado. 445 pruebas, cero fallos, errores u omisiones.
- Las regresiones ejercitan una sesión activa y otra pausada, exclusión de solicitudes duplicadas, persistencia fallida y reintento, descarte del selector y de la caché, publicación de credenciales ya iniciada, y cancelación de Nightscout con sus ajustes conservados.
- `git diff --check` sin errores.
- Generado `app/build/outputs/apk/debug/app-debug.apk`.

## Pendiente en reloj y sensor físicos

ADB no detectó un dispositivo conectado. Queda comprobar el flujo táctil en pantalla redonda, el cierre efectivo del enlace y la persistencia en Wear OS, la retirada del vínculo desde los ajustes Bluetooth y el alta posterior. Los pasos están en [quickstart.md](quickstart.md).

La cobertura de almacenamiento usa un puerto simulado. El selector borrado impide recuperar una credencial. La retirada de archivos cifrados huérfanos usa el catálogo acotado existente y puede completarse en su mantenimiento posterior.
