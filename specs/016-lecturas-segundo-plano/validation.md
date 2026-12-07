# Validación 016

## Línea base

- HEAD 726c6ed en main. Árbol con cambios locales previos en el seguimiento y las especificaciones.
- `gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug` con Java de Android Studio: PASS, suite previa al día.
- La base cancela el seguimiento ordinario al ocultar y permite recuperación periódica sin plazo. La lista de requisitos tiene 16/16 comprobaciones.
- `adb devices` no detectó reloj.

## Implementación y verificación local

- APK de US1, ensamblada después de T012 y antes de integrar T015: out/016/wearg7-us1-debug.apk. SHA-256: C55A6FA9E64A0C8E8612EA3B5710FFFFC60F594AF7210ABAEBEDA441A38F25AE. Reservada para el primer ensayo de continuidad T013.
- APK debug de la implementación: app/build/outputs/apk/debug/app-debug.apk. SHA-256: EE02C23770B734DF3968EB0EE5EB8B40A23D7512FA28CB5DB55FCC314250B16F.
- gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug: PASS. 377 pruebas, 0 fallos, 0 errores y 0 omitidas.
- Las regresiones JVM cubren entrega de un solo uso, ocultación y recreación, demora de la alarma sin ráfaga, fallo de activación, reintentos acotados, limpieza simulada al vencer, lectura tardía, detención repetida y rechazo de órdenes de una sesión anterior.
- Se conserva el filtro BLE y se reutilizan la autenticación, la reserva de credenciales y la política de admisión. El servicio promueve el seguimiento desde un inicio solicitado por la actividad visible. Si la promoción falla, se libera la entrega y queda la primera lectura con opción de reintento.
- git diff --check: PASS. No existen hooks de implementación.

## Revisión constitucional

- I. La conexión inicial y la recuperación manual conservan sus rutas. Cambia la propiedad del seguimiento periódico.
- II. Se mantiene la validación temporal de las lecturas y se distinguen activación, espera, adquisición, recuperación, detención y lectura desactualizada.
- III. La notificación y los diagnósticos nuevos se limitan al estado, tiempos y recuentos. El contexto de autenticación de la entrega se conserva en memoria durante la sesión. Sin nueva persistencia ni exportación.
- IV. La suite JVM y el ensamblado verifican el código local. La interoperabilidad y el consumo quedan pendientes de validación física.
- V. La espera usa una alarma puntual y el bloqueo parcial se limita al intento BLE. La acción Detener invalida resultados y cancela el trabajo. La legibilidad y el control externo requieren comprobación en reloj redondo.

## Validaciones pendientes

ADB no detectó reloj. No se instaló ninguna APK ni se ejecutaron pruebas físicas.

| Tarea | Criterio | Estado |
| --- | --- | --- |
| T013 | SC-001, tres ventanas oculto y con pantalla apagada, incluido reposo | NO EJECUTADA. APK de US1 conservada. |
| T017 | SC-002, recuperación y liberación efectiva dentro del plazo con pantalla apagada | NO EJECUTADA. El reloj virtual verifica el plazo y la limpieza simulada. |
| T021 | SC-003 y SC-004, control, promoción, permisos y presentación | NO EJECUTADA. La guía incluye el fallo de promoción inyectable en debug. |
| T022 | SC-005, ocho horas, al menos 95 % de ventanas y hasta diez puntos porcentuales de consumo adicional | NO EJECUTADA. |

El reposo profundo puede retrasar la ejecución del temporizador. Se mantiene pendiente la aceptación física de la cadencia y de la liberación a tiempo durante la suspensión.

## Convergencia de 016 — 2026-11-12

- T025 aplica una alarma monotónica de vencimiento al intento BLE de recuperación en curso. La vigilancia se cancela al terminar el intento o detener la sesión. La regresión desacopla el reloj monotónico y el temporizador de corrutinas y comprueba la limpieza simulada antes de que expire este último.
- T026 vincula la acción al impedimento vigente y al estado del guardado. La regresión verifica el bloqueo durante un guardado incierto, el reintento cuando se resuelve y la acción según la causa.
- gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug: PASS. 379 pruebas, 0 fallos, 0 errores y 0 omitidas. APK debug SHA-256: 6E77EF872B2576C71324FAA9650725C2CA963B79E328D939A90B1B9825EB9A75.
- ADB no detectó reloj. T013, T017, T021 y T022 siguen pendientes. T017 comprobará la entrega de la alarma y la liberación real de escaneo y GATT al vencer durante la suspensión.


## Seguimiento automático e indicador informativo

- T027 y T028 implementadas. WearG7 inicia tras la primera lectura sin exigir permiso de notificaciones. Se retiró Detener de la pantalla y la notificación.
- Compilación debug y suite JVM correctas (384 pruebas). git diff --check correcto.
- Pendiente comprobar en reloj el seguimiento con avisos denegados, el indicador informativo y la limpieza al perder Bluetooth.
