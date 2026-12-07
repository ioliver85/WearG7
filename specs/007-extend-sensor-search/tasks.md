# Tasks: Búsqueda inicial del sensor hasta diez minutos

**Input**: `specs/007-extend-sensor-search/` — spec.md, plan.md, research.md, data-model.md, contracts/search-contract.md y quickstart.md.
**Prerequisites**: Diseño revisado frente a constitución 1.0.0. No nuevas dependencias ni cambios Gradle.
**Tests**: Incluidos porque la especificación solicita pruebas de tiempos, coincidencias, limpieza y aislamiento de reconexión, y la constitución exige regresión del comportamiento modificado. Escribir primero los casos afectados y comprobar que detectan el comportamiento anterior; una falta de compilación por el puerto nuevo no cuenta como fallo de regresión.
**Organization**: US1 y US2 son P1; US3 es P2. Las casillas [X] representan tareas implementadas y verificadas; las abiertas conservan el trabajo pendiente. La validación física no se deduce de las pruebas JVM.

## Formato y rutas

`- [ ] Tnnn [P opcional] [USn en historias] Descripción con ruta`

Las rutas son relativas a la raíz `D:/src/WearG7`. [P] permite trabajo en archivos distintos después de completar los prerrequisitos indicados; no autoriza ejecución concurrente sobre el mismo archivo. No crear otro proyecto, clonar módulos ni rehacer funcionalidades existentes.

## Phase 1: Setup — preparación del cambio

- [X] T001 Contrastar estado actual, puertos y pruebas con el plan; registrar cualquier desviación real y el alcance de edición en specs/007-extend-sensor-search/research.md tras inspeccionar app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt, app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt y app/build.gradle.kts, sin alterar requisitos ajenos.

## Phase 2: Foundational — políticas y contrato compartido

**Objetivo**: Disponer de política explícita y un origen temporal compartido sin afectar todavía los selectores de recuperación. Bloquea las historias.

- [X] T002 Añadir política efímera ManualInitial/Recovery y presupuesto manual monotónico compartible en app/src/main/java/com/example/wearg7/protocol/ConnectionTimeouts.kt, respetando literalmente «manualScanMs: 600000 ms; scanMs: 12000 ms; initialMs: 60000 ms. Duraciones positivas e inyectables para pruebas, sin modificación de los demás límites» y «No almacenar el modo ni los plazos en disco»; exponer origen/vencimiento o restante para que las capas no reinicien la ventana.
- [X] T003 Declarar findInitialSensor con el presupuesto compartido necesario, sin fallback al selector antiguo, en app/src/main/java/com/example/wearg7/bluetooth/ConnectionPorts.kt; adaptar en la misma unidad compilable G7Scanner.kt, el wrapper de app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt y todos los CandidateScanner de app/src/test/java/com/example/wearg7/ localizados con rg, conservando findSensor libre y dirigido; cualquier implementación transitoria explícita debe quedar sustituida por T007 antes de validar US1.
- [X] T004 Preparar fakes de scanner y connector controlados por tiempo virtual en app/src/test/java/com/example/wearg7/support/ManualSearchFakes.kt, con reloj TestCoroutineScheduler, contadores de llamadas/cierre y errores configurables, candidatos sintéticos y sin credenciales reales ni dependencia de esperas de pared.

**Checkpoint**: Puerto y dobles compilables, presupuesto compartible y política explícita disponibles; aún no declarar el cambio operativo.

## Phase 3: User Story 1 — Esperar hasta encontrar el sensor (P1)

**Objetivo**: Búsqueda inicial sin cortes a 12/60 s, salida inmediata al candidato y presupuesto posterior completo.
**Prueba independiente**: Presentar candidato a 480 s y a 599 s; comprobar transición inmediata y conexión/preparación que cruzan el segundo 600 con sus cotas propias.

### Pruebas

- [X] T005 [P] [US1] Añadir regresiones del selector manual en app/src/test/java/com/example/wearg7/bluetooth/InitialCandidateSelectionTest.kt: retorno en 5000/480000/599000 ms, cierre antes de devolver candidato, ausencia de espera deliberada para candidatos futuros, repeticiones admisibles que no invalidan al candidato ni reinician el plazo ni generan otra conexión, y fuente con error que conserva su causa; preservar las pruebas de selectores antiguos.
- [X] T006 [P] [US1] Añadir regresiones de integración en app/src/test/java/com/example/wearg7/protocol/ManualSearchAttemptTest.kt: sigue buscando a 12/60/599 s, hallazgo a 599 s cruza 600 s, candidato aceptado a 599,9 s cuya limpieza termina después de 600 s continúa hacia conexión salvo cancelación o error, watchdog de initialMs comienza tras hallazgo y autenticación conserva 120 s; verificar elección manual aunque automaticRecovery esté habilitado o deshabilitado y ausencia de fallback al puerto antiguo.

### Implementación

- [X] T007 [US1] Implementar selector manual separado en app/src/main/java/com/example/wearg7/bluetooth/SensorCandidate.kt e integrarlo en findInitialSensor de app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt: primer candidato admisible, reloj monotónico inyectable, presupuesto compartido, filtro de servicio vigente y cancelación de callbackFlow con finally/stopScan; conservar selectCandidates y selectTargetCandidates y «Candidato: SensorCandidate existente, clave y handle temporales; sin PIN, RSSI ni nombre como prueba de identidad. No registrar ni persistir sus atributos».
- [X] T008 [US1] Propagar modo ManualInitial/Recovery en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt según cycle == null y a app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt; enrutar solo el primer intento a findInitialSensor y mantener recuperación dirigida al target fijado, sin inferir modo por duración ni automaticRecovery.
- [X] T009 [US1] Separar presupuesto de búsqueda y watchdog inicial en app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt: origen manual tras requisitos/reserva, cota cancelable con restante compartido, InitialDeadline de 60 s armado tras hallazgo manual antes de conectar; conservar origen previo a búsqueda en Recovery, arbitraje authenticate/expire y límites GATT/autenticación/guardado/glucosa. Mantener InitialOutcome.Failed/Cancelled antes de armar el deadline y cancelar/unir watchdogs al salir de su fase.
- [X] T010 [US1] Ejecutar regresiones T005/T006 y ConnectionAttemptTest mediante gradlew.bat y registrar resultados en specs/007-extend-sensor-search/quickstart.md; adaptar en app/src/test/java/com/example/wearg7/protocol/ConnectionAttemptTest.kt solo las expectativas temporales manuales que cambian, conservando las garantías de autenticación y las expectativas de recuperación.

**Checkpoint**: US1 verificable por sí sola con fakes. No entregar la funcionalidad completa hasta validar agotamiento y terminación en US2/US3.

## Phase 4: User Story 2 — Terminar sin resultados y reintentar (P1)

**Objetivo**: Vencer exactamente a 600 s sin resultados tardíos, ofrecer reintento y conceder un plazo nuevo sin paralelismo.
**Prueba independiente**: Mantener el sensor ausente 600 s, comprobar NotFound y nuevo recorrido con otros 600 s.

### Pruebas

- [X] T011 [P] [US2] Extender app/src/test/java/com/example/wearg7/bluetooth/InitialCandidateSelectionTest.kt con fuente viva sin candidatos hasta 600000 ms, anuncios a límite exacto y posteriores, cambios de hora civil sin efecto y cierre una sola vez; probar ambas ordenaciones de llegada/vencimiento con reloj explícito, no solo orden del scheduler.
- [X] T012 [P] [US2] Añadir app/src/test/java/com/example/wearg7/protocol/ManualSearchRetryTest.kt para agotamiento Scanning/NotFound, InitialOutcome.Failed, cero recuperación automática por ausencia inicial, callbacks tardíos ignorados, doble pulsación sin nuevo scanner, reintento tras liberar reserva y plazo nuevo completo.

### Implementación y validación

- [X] T013 [US2] Completar arbitraje temporal en app/src/main/java/com/example/wearg7/bluetooth/SensorCandidate.kt y app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt respetando «Antes de aceptar: comprobar vigencia del recorrido, cancelación y tiempo estrictamente anterior al vencimiento» y «Resultado: pendiente, candidato aceptado, no encontrado, cancelado o error. Solo una resolución terminal»; convertir agotamiento manual en NotFound sin ocultar errores y sin rescatar callbacks tardíos. Cerrar el plazo y desarmar su timeout al aceptar, antes de limpiar la fuente; preservar el hallazgo de 599,9 s si la limpieza cruza 600 s y comprobar solo cancelación/vigencia del recorrido antes de conectar, sin reevaluar el plazo cerrado. Cubrir este caso en la regresión de T006.
- [X] T014 [US2] Verificar y corregir únicamente si falla T012 la liberación anterior a reintento y exclusión de recorridos en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt y app/src/main/java/com/example/wearg7/MainViewModel.kt; no añadir reinicio automático ni reiniciar plazo por pulsaciones o anuncios, conservar bloqueo de almacenamiento pendiente.
- [X] T015 [US2] Verificar mensajes y acciones en app/src/test/java/com/example/wearg7/ui/G7UiStateTest.kt: NotFound en español con Reintentar, Scanning con Cancelar y hallazgo separado de autenticación/glucosa; conservar app/src/main/java/com/example/wearg7/ui/G7UiState.kt salvo incumplimiento demostrado y ejecutar T011/T012 más las pruebas UI afectadas, registrando resultado en specs/007-extend-sensor-search/quickstart.md.

**Checkpoint**: US2 verifica su recorrido sin sensor de principio a fin y reintento aislado.

## Phase 5: User Story 3 — Conservar cancelación y errores (P2)

**Objetivo**: Mantener control del usuario y limpieza a lo largo de diez minutos.
**Prueba independiente**: Cancelar, retirar permisos, apagar Bluetooth y salir del primer plano en recorridos separados; ningún anuncio posterior conecta.

### Pruebas

- [X] T016 [P] [US3] Añadir app/src/test/java/com/example/wearg7/protocol/ManualSearchTerminationTest.kt para cancelar frente a hallazgo y timeout en ambas ordenaciones, error de fuente, pérdida de permisos/Bluetooth y limpieza de scanner/reserva antes de otro intento; comprobar cero conexión tardía y resultado único.
- [X] T017 [P] [US3] Añadir app/src/test/java/com/example/wearg7/ManualSearchLifecycleTest.kt para stop y destrucción del ViewModel durante búsqueda prolongada, estado terminal y ausencia de trabajos/callbacks que modifiquen otra generación; utilizar el contrato existente de MainViewModel.stop/onCleared sin afirmar validación de Activity Android mediante un fake JVM.

### Implementación y validación

- [X] T018 [US3] Asegurar en app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt y app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt la comprobación de cancelación/generación justo antes de conectar y la resolución única frente a anuncios; preservar cierre de sesión/router, reserva y estado StoragePending sin esperar hasta 600 s al cancelar.
- [X] T019 [US3] Verificar y corregir solo si T016/T017 detectan regresión la propagación de refresh/cancel/stop en app/src/main/java/com/example/wearg7/MainViewModel.kt y app/src/main/java/com/example/wearg7/MainActivity.kt, además de finally/stopScan en app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt; conservar errores con su recuperación, sin nueva actividad de fondo.
- [X] T020 [US3] Ejecutar T016/T017 y regresiones de permisos y ciclo de vida en app/src/test/java/com/example/wearg7/ui/PermissionRecoveryTest.kt y app/src/test/java/com/example/wearg7/FirstGlucoseLifecycleTest.kt; registrar comprobaciones y límites de evidencia en specs/007-extend-sensor-search/quickstart.md.

**Checkpoint**: Cancelación y errores verificables independientemente con fuente controlada; validación real del ciclo de vida queda en T024.

## Phase 6: Polish — aislamiento y verificación transversal

- [X] T021 Añadir regresiones explícitas del enrutamiento y tiempos automáticos en app/src/test/java/com/example/wearg7/protocol/RecoveryIsolationTest.kt y app/src/test/java/com/example/wearg7/protocol/RecoveryTerminationTest.kt, conservando CandidateSelectionTest.kt y RecoveryTargetSelectionTest.kt: ventana 12 s, watchdog previo a búsqueda 60 s, objetivo dirigido, tres intentos, pausas 5/15/30 s y diez minutos desde desconexión; corregir solo regresiones causadas por 007 en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt.
- [X] T022 Revisar los cambios de app/src/main/java/com/example/wearg7/ y app/src/test/java/com/example/wearg7/ contra FR-001 a FR-010 y los cinco principios constitucionales; registrar en specs/007-extend-sensor-search/quickstart.md que no se añade persistencia/transmisión/logs personales, protocolo ni dependencias y que autenticación y guardado mantienen su contrato.
- [X] T023 Ejecutar desde D:/src/WearG7 el comando .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug y git diff --check; registrar comandos, resultados y bloqueos en specs/007-extend-sensor-search/quickstart.md sin contar checks no ejecutados como aprobados.
- [ ] T024 Validar en reloj según specs/007-extend-sensor-search/quickstart.md espera real de diez minutos, transición al detectar sensor, cancelación, Bluetooth, salida de primer plano, legibilidad y acciones en tamaños afectados; registrar modelo/versiones y latencia visible máxima de un segundo con pantalla activa sin datos personales. Si falta hardware, dejar esta tarea abierta con bloqueo documentado; no sustituirla por JVM ni afirmar interoperabilidad.

## Dependencies & Execution Order

```text
T001 -> T002 -> T003 -> T004
                    -> US1 (T005..T010)
                    -> US2 (T011..T015, integra tras US1)
                    -> US3 (T016..T020, integra tras US1)
US1 + US2 + US3 -> T021 -> T022 -> T023 -> T024
```

Las pruebas de cada historia pueden prepararse tras T004 y deben demostrar regresión antes de su implementación. T005/T006 preceden T007; T007 -> T008 -> T009 -> T010. T011/T012 preceden T013 -> T014 -> T015, integrando con T009. T016/T017 preceden T018 -> T019 -> T020, integrando con T009. US2 y US3 comparten archivos de sesión/máquina: serializar sus cambios (recomendado US2 antes de US3), aunque sus escenarios de prueba son independientes. T021 verifica todo integrado. No se requiere publicar, configurar remoto ni hacer commit para validar.

## Parallel Examples

- US1: tras T004, T005 (selector) y T006 (sesión/máquina) pueden redactarse en paralelo; luego implementar secuencialmente T007-T009.
- US2: tras T004, T011 (selector) y T012 (reintento) pueden prepararse en paralelo; no ejecutar T011 simultáneamente con T005 porque editan el mismo archivo, esperar a su cierre.
- US3: tras T004, T016 (terminación) y T017 (ciclo de vida) pueden prepararse en paralelo en archivos distintos; T018/T019 se serializan con las modificaciones de US2.

[P] describe oportunidades de trabajo, no exige agentes ni trabajo simultáneo.

## Implementation Strategy

MVP demostrable: fases 1 y 2 más US1, con hallazgo tardío y continuidad posterior comprobados. La entrega completa solicitada incluye US2 (agotamiento/reintento), US3 (terminación) y regresión automática transversal. Validar cada historia al terminarla; completar pruebas y compilación antes de la comprobación física. No reconstruir UI, almacenamiento ni selección de recuperación que ya cumplen.

## Traceability & Generation Review

| Requisito | Tareas |
| --- | --- |
| FR-001/002 | T002, T004-T009, T011, T013 |
| FR-003/007 | T005-T010, T013, T018 |
| FR-004/006 | T011-T015 |
| FR-005 | T016-T020, T024 |
| FR-008 | T015, T020, T024 |
| FR-009 | T003, T008-T010, T021, T023 |
| FR-010 | T004, T007, T022, T024 |

SC-001: T006/T011/T012/T024. SC-002: T005/T006/T024. SC-003: T016-T020/T024. SC-004: T012/T014/T015/T024.

24 tareas: preparación 1, base 3, US1 6, US2 5, US3 5, transversal 4. Formato revisado: IDs únicos y consecutivos, casillas abiertas, etiquetas de historia solo en sus fases y rutas concretas. Ninguna tarea se marca completada al generar este archivo. No hay hooks before_tasks/after_tasks porque .specify/extensions.yml no existe al generar.

## Estado de ejecución — 2026-11-03

23 de 24 tareas completadas (T001-T023). T024 sigue abierta: `adb devices` no detecta dispositivos y no hay reloj/sensor autorizado para ejecutar la validación física. No se ha validado interoperabilidad ni latencia visible real.

Suite completa: 258 pruebas en 70 suites, cero fallos, errores u omisiones. `:app:assembleDebug` completado; APK en `app/build/outputs/apk/debug/app-debug.apk`. Evidencia y revisión constitucional en quickstart.md. Cambios preparados para commit local solicitado por el propietario; sin publicación remota.

## Revisión del 2026-11-11

- [X] T025 Eliminar el plazo de la búsqueda manual en app/src/main/java/com/example/wearg7/protocol/ConnectionTimeouts.kt y conservarla al ocultar la pantalla en app/src/main/java/com/example/wearg7/MainViewModel.kt. Verificar detección tardía, cancelación, cierre de recursos, suite y APK debug.

Resultado de T025: 368 pruebas unitarias sin fallos y APK debug compilada. Con reloj virtual, un candidato encontrado a los 12 minutos inicia la conexión. Otra prueba confirma que la búsqueda sigue activa tras 12 minutos con la actividad oculta y que Cancelar al volver libera escáner y reserva. Validación con reloj y sensor físicos pendiente.
