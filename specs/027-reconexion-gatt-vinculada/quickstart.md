# Validación

Ejecutar `.gradlew.bat :app:testDebugUnitTest :app:assembleDebug`.

En el reloj y con un sensor vinculado, observar al menos tres ventanas con pantalla apagada. Registrar hora nominal, origen del intento, modo de enlace y si se admite una lectura nueva. Alejar temporalmente el sensor y devolverlo al alcance. Pausar y cambiar de sensor durante intentos distintos. Verificar el cierre al vencer el plazo o cancelar y que el intento siguiente use un solo enlace.

En Logcat, el evento `AUTO_CONNECT` del diagnóstico BLE identifica la espera y su plazo en `waitMs`. Correlacionarlo con el fin de la operación de conexión y la admisión de lectura en la misma ventana.

## Resultado del 20 de noviembre de 2026

- `testDebugUnitTest` y `assembleDebug` completados. 422 pruebas, cero fallos y cero omitidas.
- Las pruebas cubren la selección de una sola ruta, la autenticación tras conectar, el plazo vencido, la cancelación y el cierre iniciado por un callback.
- Validación física pendiente. ADB no detectó un reloj conectado.
