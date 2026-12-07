# Tareas

## US1 · Aviso de lectura perdida

- [x] T001 [US1] Cubrir ventanas fallidas, saltadas, correctas y canceladas en `PeriodicGlucoseCoordinatorTest.kt`.
- [x] T002 [US1] Comunicar pérdidas en `PeriodicGlucoseCoordinator.kt` y emitir el aviso desde `G7ConnectionService.kt` mediante `MissedReadingNotification.kt`.
- [x] T003 [US1] Integrar el acceso al permiso y al canal desde `MainActivity.kt` y `PeriodicGlucoseScreen.kt`.

## US2 · Confirmación de Nightscout

- [x] T004 [US2] Cubrir confirmación, fallo, plazo, aislamiento entre lecturas y cambio de configuración en `NightscoutPublisherTest.kt`.
- [x] T005 [US2] Exponer el estado de la publicación en `NightscoutPublisher.kt` y mostrarlo en el contenido común de `GlucoseScreen.kt`.

## Verificación

- [x] T006 Ejecutar pruebas unitarias, lint y compilación de depuración, y registrar los resultados aquí.
- [ ] T007 Comprobar en Wear OS el aviso con la app en segundo plano, el permiso y la legibilidad del indicador con un servidor de prueba.

### Validación en reloj

1. Con un sensor de pruebas en seguimiento y la app en segundo plano, comprobar una ventana normal, una pérdida y la recuperación. Repetir dos pérdidas consecutivas.
2. Probar «Activar avisos», denegar y conceder el permiso, y comprobar el aviso con sonido, vibración y silencio del reloj.
3. Con Nightscout de prueba activo, comprobar la legibilidad con una recepción confirmada y una sin confirmar. Desactivar Nightscout y comprobar que el estado desaparece.

### Resultados

- `testDebugUnitTest` completó 438 pruebas sin fallos en la comprobación final. Una ejecución anterior agotó el plazo de una prueba de certificados ajena al cambio.
- `assembleDebug` generó `app/build/outputs/apk/debug/app-debug.apk`.
- `lintDebug` sigue detectando seis errores de permisos Bluetooth en `AndroidBondPlatform.kt` y `G7BondManager.kt`, ambos fuera del cambio.
- La comprobación física queda pendiente. El Pixel Watch 3 conectado seguía monitorizando su sensor.
