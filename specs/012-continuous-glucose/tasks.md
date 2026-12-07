# Tareas: actualización periódica

## Preparación y base

- [x] T001 Revisar código/pruebas/Gradle y documentar diseño en specs/012-continuous-glucose/plan.md.
- [x] T002 Añadir regresión multicíclo y duplicados en app/src/test/java/com/example/wearg7/protocol/ContinuousGlucoseTest.kt.

## US1: nuevas mediciones

- [x] T003 [US1] Sembrar filtro de lectura anterior en app/src/main/java/com/example/wearg7/glucose/GlucoseAdmissionPolicy.kt y propagar por protocol/FirstGlucoseReceiver.kt y SessionAttempt.kt.
- [x] T004 [US1] Coordinar solicitudes periódicas dirigidas y tiempos monótonos en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt.

## US2: pantalla apagada

- [x] T005 [US2] Probar ocultación/retorno/detención en app/src/test/java/com/example/wearg7/ContinuousGlucoseLifecycleTest.kt.
- [x] T006 [US2] Incorporar running, modo background y propietario de proceso en app/src/main/java/com/example/wearg7/MainViewModel.kt y service/G7ReceptionOwner.kt.
- [x] T007 [US2] Implementar servicio y notificación detener en app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt; permisos en app/src/main/AndroidManifest.xml; integrar MainActivity.kt.

## US3: recuperación y lectura anterior

- [x] T008 [US3] Probar fallo/recuperación tras éxito y detener durante conexión en app/src/test/java/com/example/wearg7/protocol/ContinuousGlucoseTest.kt.
- [x] T009 [US3] Conservar lectura en estados intermedios/terminales y reiniciar presupuesto tras éxito en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt; textos en ui/GlucoseScreen.kt.

## Verificación

- [x] T010 Ejecutar testDebugUnitTest y assembleDebug; registrar evidencia en specs/012-continuous-glucose/validation.md.
- [ ] T011 Validar dos ciclos con pantalla apagada, salida, notificación, recuperación y legibilidad en reloj/sensor según specs/012-continuous-glucose/quickstart.md.

## Dependencias y estrategia

T001 → T002 → T003 → T004 (MVP US1) → T005 → T006 → T007 (US2) → T008 → T009 (US3) → T010. T011 necesita reloj/sensor. Historias comparten máquina y propietario; ejecución secuencial. Se podrían preparar pruebas US2 y servicio en archivos independientes tras definir contrato, pero se integran secuencialmente. Cada historia tiene la prueba independiente descrita en spec.md. FR001/002: T002–004; FR003/006: T005–007; FR004/005: T008–009; SC001–003: T002/T005/T008/T010/T011.

- [x] T012 [US2] Despertar solicitudes sin mantener CPU durante espera mediante app/src/main/java/com/example/wearg7/service/NextReadingWakeup.kt; liberar alarma al cancelar y wake lock al terminar sesión. Depende de T004/T006 y precede T010; probar limpieza con reloj virtual en ContinuousGlucoseTest.kt.

## Regresión inicial (FR-007/008)

- [x] T013 [US1] Probar ausencia de FGS durante autenticación y arranque solo tras preparación de glucosa en app/src/test/java/com/example/wearg7/ContinuousGlucoseLifecycleTest.kt; motor real J-PAKE/AES con oráculo sintético en ContinuousAuthenticationIntegrationTest.kt.
- [x] T014 [US2] Corregir orden de arranque/permiso y ligar servicio a ejecución en app/src/main/java/com/example/wearg7/MainViewModel.kt, MainActivity.kt y service/G7ConnectionService.kt.
- [x] T015 Comprobar testDebugUnitTest/assembleDebug y documentar límites físicos en specs/012-continuous-glucose/validation.md.

Dependencias: T013 → T014 → T015; validación física sigue pendiente en T011. Mantener FR-001 a FR-006 y sus ocho regresiones.

- [x] T016 [US1] Corregir separación entre último fragmento y siguiente orden en app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt con regresión en app/src/test/java/com/example/wearg7/protocol/G7RoundPacingTest.kt. FR-009.
- [x] T017 [US1] Validar en reloj y sensor la temporización de T016 con la APK compilada y registrar el resultado.
