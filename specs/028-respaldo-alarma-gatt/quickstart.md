# Verificación

Ejecutar `.gradlew.bat :app:testDebugUnitTest :app:assembleDebug`.

Con el sensor vinculado y el reloj con pantalla apagada, contrastar una ventana que reciba un anuncio conectable y otra en la que venza el respaldo. Comprobar el inicio a partir del segundo diez, un solo intento por ventana y la ausencia de un escaneo adicional al usar el vínculo. Comprobar también el descarte de anuncios no conectables y la pausa con la escucha activa.

En Logcat, `DIRECT_BONDED_CONNECT` identifica el respaldo al sensor vinculado y registra el plazo en `waitMs`. Correlacionarlo con `alarm_delay_ms` y el resultado de la ventana.

## Resultado del 20 de noviembre de 2026

- `testDebugUnitTest` y `assembleDebug` completados. 423 pruebas, cero fallos y cero omitidas.
- Las pruebas cubren un anuncio posterior a la hora nominal, el respaldo al segundo diez, la escucha no disponible, la alarma tardía, la pausa y la selección de la conexión directa.
- Pendiente de comprobar la entrega BLE y la conexión directa con reloj y sensor. ADB no detectó el reloj.
