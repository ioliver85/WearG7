# Tareas: conservar lectura al minimizar
## Preparación y base
- [x] T001 Revisar ciclo de vida, presentación y Gradle; documentar spec.md y plan.md en specs/010-preserve-minimized-state.
## US1: retorno tras lectura
- [x] T002 [US1] Añadir regresión de tres ciclos y antigüedad en app/src/test/java/com/example/wearg7/FirstGlucoseLifecycleTest.kt y comprobar fallo previo.
- [x] T003 [US1] Separar suspensión y descarte en app/src/main/java/com/example/wearg7/MainViewModel.kt (FR-001, FR-002).
## US2: cierre y cancelación
- [x] T004 [US2] Verificar descarte explícito y cierre durante espera en app/src/test/java/com/example/wearg7/FirstGlucoseLifecycleTest.kt; conservar SystemPairingLifecycleTest (FR-003, FR-004).
## Verificación
- [x] T005 Ejecutar testDebugUnitTest/assembleDebug y registrar evidencia en specs/010-preserve-minimized-state/validation.md.
- [ ] T006 Validar tres ciclos, edad y salida en reloj según specs/010-preserve-minimized-state/quickstart.md.

Dependencias: T001 -> T002 -> T003 -> T004 -> T005; T006 requiere reloj. Estrategia incremental: regresión, corrección mínima, suite y revisión física. No se paralelizan ediciones del mismo archivo; revisión documental y lectura de fixtures podrían hacerse en paralelo sin agentes.

