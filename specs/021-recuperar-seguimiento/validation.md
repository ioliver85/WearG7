# Validación de la funcionalidad 021

Fecha · 2026-11-15

## Línea base e implementación

- Línea base con la integración 020 presente en el árbol · `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug` completado correctamente.
- Compilación final con el Java de Android Studio · `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug` completado correctamente. 416 pruebas, sin fallos, errores ni omisiones.
- `git diff --check` sin errores. El manifiesto fusionado de debug contiene el permiso y el receptor de arranque.
- APK debug · `app/build/outputs/apk/debug/app-debug.apk`
- SHA-256 · `88E736DD803F4650AB85508D9519C8788A9C037FCC54A9A396419CBCCA909E11`

Las regresiones automatizadas cubren decodificación y escritura atómica de la intención con reversión ante fallo, referencia de credencial recuperada o sustituida, restauración exclusiva, pausa persistente durante espera de Bluetooth, fallo de primera activación, muestras antiguas o en el límite de frescura y controles sin lectura en recuperación y pausa. Las pruebas existentes comprueban la limpieza de intentos y los resultados tardíos.

## Pixel Watch 3 y Dexcom G7

ADB no enumeró dispositivos en las comprobaciones realizadas y mDNS tampoco descubrió servicios de depuración inalámbrica. La APK quedó preparada para conservar datos mediante instalación con `-r` cuando el reloj esté conectado.

| Criterio o escenario | Resultado físico |
|---|---|
| SC-001 · Reinicio real y pérdida involuntaria del proceso | Pendiente |
| SC-002 · Tres ventanas sin actividad en pausa y fallo de reanudación | Pendiente |
| SC-003 · Pérdida de proceso con sensor temporalmente fuera de alcance | Pendiente |
| SC-004 · Propietario único durante la reapertura y limpieza tras pausar | Pendiente |
| SC-005 · Restauración de Bluetooth con WearG7 cerrada, acción visible y control en Pausado | Pendiente |
| Detención forzada, revocación real durante promoción, legibilidad y tacto | Pendiente |

Continuar con [quickstart.md](quickstart.md) y registrar tiempos relativos, recuentos, versión y condiciones. Los resultados JVM verifican las transiciones y el código de admisión. La entrega real de `BOOT_COMPLETED`, la recreación sticky, el comportamiento del servicio ante la radio apagada y la cadencia del sensor requieren la prueba en el reloj.
