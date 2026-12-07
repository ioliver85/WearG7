# Tareas: actualización de glucosa cada cinco minutos

**Entrada**: spec.md, plan.md, research.md, data-model.md, contracts/periodic-followup.md y quickstart.md de `specs/013-periodic-glucose-update/`.
**Fecha**: 2026-11-03. **Revisión**: 2026-11-11. **Estado**: seguimiento e instrumentación debug verificados con pruebas automatizadas. Pendiente la aceptación física, incluida la medición de latencia.
**Pruebas**: incluidas por FR-010 y criterios SC-001–SC-004. Escribir las nuevas pruebas antes del comportamiento correspondiente y comprobar fallo por la capacidad ausente, sin modificar expectativas de las pruebas iniciales existentes.

Formato: `- [ ] Tnnn [P opcional] [USn en historias] descripción con ruta`. Todas las rutas son relativas a la raíz `D:\src\WearG7`. [P] indica archivos diferentes y ejecución concurrente solo después de sus prerrequisitos; no ordena delegar agentes.

## Fase 1: Preparación

No reinicializar proyecto, añadir dependencias ni reimplementar capacidades existentes.

- [X] T001 Registrar referencia Git/estado local y hashes de archivos protegidos en specs/013-periodic-glucose-update/validation.md: G7StateMachine.kt, SessionAttempt.kt, FirstGlucoseReceiver.kt, G7PairingEngine.kt, GattSession.kt, parser, GlucoseAdmissionPolicy.kt, manifiesto y Gradle; identificar rutas reales antes de registrar, sin incluir datos personales.
- [X] T002 Ejecutar suite inicial con .\gradlew.bat :app:testDebugUnitTest y registrar resultado/base o bloqueo del entorno en specs/013-periodic-glucose-update/validation.md; preservar pruebas y cambios previos del usuario.

## Fase 2: Fundamentos compartidos

Bloquean todas las historias. No iniciar todavía ninguna adquisición periódica.

- [X] T003 Definir tipos de semilla, ack e identidad en app/src/main/java/com/example/wearg7/protocol/FollowupModels.kt según data-model.md: FollowupSeed «Solo del recorrido completado; endpoint capturado, sin identificadores en toString/logs» y PresentationAck «Coincide exactamente con primera lectura dibujada; idempotente; no inicia sin cleanup inicial»; incluir generación y todos los campos documentados.
- [X] T004 [P] Definir estado de seguimiento en app/src/main/java/com/example/wearg7/ui/PeriodicGlucosePresentation.kt con generation, phase, latestReading, nextDueElapsedMs y detail/recovery: «latestReading obligatorio; se cambia atómicamente solo por lectura admitida»; estados Inactivo/Esperando/Adquiriendo/Recuperando/Detenido sin cambiar FirstGlucosePresentation inicial.
- [X] T005 Definir puerto y resultados del runner en app/src/main/java/com/example/wearg7/protocol/FollowupSessionRunner.kt conforme contracts/periodic-followup.md: target, código efímero, prerequisites, generation y presupuesto; Candidate/NoProgress/Failed/StoragePending/Cancelled, con regla «Candidate pasa filtro externo antes de publicarse; no se imprime payload»; no crear sesiones aún.

## Fase 3: US2 — Preservar primera conexión y primera lectura (P1)

Se adelanta US2 respecto de US1 por ser ambas P1 y por la restricción expresa de preservar el recorrido inicial.
**Objetivo**: doble hito de arranque sin modificar motor, autenticación ni receptor.
**Prueba independiente**: usar runner espía sin adquisiciones; comparar recorrido inicial, fallos y cancelación, y verificar cero llamadas hasta dibujo y cleanup completados.

- [X] T006 [P] [US2] Añadir pruebas de transparencia del scanner en app/src/test/java/com/example/wearg7/protocol/FollowupTargetTrackerTest.kt: cada sobrecarga delega una vez con argumentos, trace, resultado y excepciones intactos; capturar Unique inicial y recuperación del mismo endpoint; ignorar generación antigua sin alterar resultado delegado.
- [X] T007 [P] [US2] Añadir pruebas del doble hito en app/src/test/java/com/example/wearg7/FirstReadingBoundaryTest.kt con runner espía: ack antes/después de fin del job, ack repetido/antiguo, intercalación fin de A → inicio manual B aceptado → ack tardío de A (cero seguimiento de A y B intacto), inicio rechazado sin invalidar recorrido vigente, host oculto, autenticación lenta, fallo, StoragePending y cancelación; conservar secuencia/tiempos iniciales, primera lectura y cierre/reserva actuales.
- [X] T008 [US2] Implementar decorador pasivo por recorrido en app/src/main/java/com/example/wearg7/protocol/FollowupTargetTracker.kt con mismo despacho diagnóstico de ConnectionPorts, captura efímera de endpoint y generación; no añadir búsquedas, modificar resultados ni exportar identificadores a logs.
- [X] T009 [US2] Incorporar tracker y doble hito idempotente en app/src/main/java/com/example/wearg7/MainViewModel.kt: conservar salida inicial exacta, esperar retorno normal de startDiscovery y fin de cleanup, validar Received/ack/hostVisible y crear semilla una vez; cada nuevo inicio manual aceptado invalida atómicamente generación, semilla y ack pendientes anteriores, manteniendo las reglas actuales de admisión y sin invalidar por inicios rechazados; si falta endpoint conservar lectura y exponer imposibilidad de seguir, sin búsqueda libre. Mantener inyección del motor para pruebas sin modificar su implementación.
- [X] T010 [US2] Conectar ack de producción tras dibujo de primera lectura Received en app/src/main/java/com/example/wearg7/ui/GlucoseScreen.kt, app/src/main/java/com/example/wearg7/ui/G7App.kt y app/src/main/java/com/example/wearg7/MainActivity.kt; encolar señal de identidad sin bloquear dibujo ni depender de GlucoseEvidence; mantener contenido, acciones y recorrido iniciales.
- [X] T011 [US2] Ejecutar pruebas T006/T007 y regresiones existentes FirstGlucoseFlowTest, FirstGlucoseLifecycleTest, AutoReconnectionTest, RecoveryIsolationTest y autenticación/almacenamiento; comparar hashes protegidos y registrar evidencia en specs/013-periodic-glucose-update/validation.md sin cambiar expectativas iniciales para hacerlas pasar.

**Checkpoint**: no avanzar a integración periódica si el recorrido inicial cambia. US2 se valida con runner espía sin depender de US1.

## Fase 4: US1 — Mediciones posteriores automáticas (P1)

**Objetivo**: tres ventanas posteriores sin intervención, siempre del mismo sensor.
**Prueba independiente**: semilla y ack válidos, reloj virtual, runner sintético y tres mediciones posteriores; demostrar actualización atómica y continuidad.

- [X] T012 [P] [US1] Añadir pruebas de agenda y continuidad en app/src/test/java/com/example/wearg7/glucose/PeriodicReadingPolicyTest.kt: nextDue = receivedElapsedMs + 300000 - ageAtReceptionMs, llegada tardía, ventana vencida sin bucle, reloj civil cambiado, mismo valor con tiempo nuevo, duplicados y retrocesos; exigir «Igualdad/retroceso rechaza; ambos contadores estrictamente crecientes según política actual».
- [X] T013 [P] [US1] Añadir pruebas del runner en app/src/test/java/com/example/wearg7/protocol/FollowupSessionRunnerTest.kt: únicamente búsqueda dirigida, rechazo de endpoint distinto, acquire/release y cierre una vez, negativa de acquire sin release, límite exterior 120 s, cancelación y prioridad StoragePending sobre timeout; sin recuperación interna.
- [X] T014 [P] [US1] Añadir prueba de tres ciclos consecutivos en app/src/test/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinatorTest.kt, incluyendo misma glucosa con nueva identidad, tendencia ausente y no solapamiento; el tercer éxito debe seguir programando otra ventana. Añadir confirmación retrasada y verificar que los cinco segundos de presentación se cuentan desde validación y admisión de la nueva medición por el seguimiento, después de completar las confirmaciones del receptor existente; no modificar recepción ni tiempos de la primera medición.
- [X] T015 [US1] Implementar filtro externo y agenda en app/src/main/java/com/example/wearg7/glucose/PeriodicReadingPolicy.kt según T012: mismo endpoint/generación, Freshness.Current, avance estricto de sensorMeasurementSeconds y sequence, sin renovar por rechazo ni inventar rollover; no editar admisión o parser iniciales.
- [X] T016 [US1] Implementar runner en app/src/main/java/com/example/wearg7/protocol/FollowupSessionRunner.kt: adquirir reserva por intento, writer reservado, SessionAttempt existente en DiscoveryMode.Recovery, scanner dirigido sin fallback libre y presupuesto exterior 120 s; esperar limpieza antes de devolver/liberar y preservar publicación incierta sin reiniciarla.
- [X] T017 [US1] Implementar ciclo normal del coordinador en app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt: semilla, reloj monotónico inyectado, StateFlow separado, una espera y un intento por vez; candidato admitido reemplaza lectura completa y recalcula ventana; ante incidencia detener provisionalmente con causa, sin reintento ilimitado hasta US3.
- [X] T018 [US1] Integrar coordinador después del doble hito en app/src/main/java/com/example/wearg7/MainViewModel.kt: rechazar inicio manual/doble arranque/edición durante seguimiento incluso sin reserva entre ventanas; salida inicial intacta; conservar exclusión hasta fin de cleanup y referencias al código solo durante seguimiento, sin persistencia ni logs.
- [X] T019 [US1] Renderizar salida posterior en app/src/main/java/com/example/wearg7/ui/G7App.kt y app/src/main/java/com/example/wearg7/ui/PeriodicGlucoseScreen.kt: estado Esperando/Actualizando, glucosa mg/dL, tendencia mg/dL/min o no disponible y antigüedad, actualización conjunta dentro de 5 s desde validación y admisión como nueva medición del seguimiento, tras las confirmaciones del receptor existente; conservar primera lectura durante estados intermedios y no mostrar Recepción finalizada con seguimiento activo.

**Checkpoint**: probar T012–T014 con tres ventanas. US1 usa semillas sintéticas para prueba independiente, pero integrar la app exige US2. Todavía no aceptar entrega física sin US3.

## Fase 5: US3 — Falta de datos, recuperación y detención (P2)

**Objetivo**: conservar antigüedad, recuperar con límites y detener con limpieza.
**Prueba independiente**: semilla válida y runner guionizado con duplicados, silencio, desconexión y cancelación.

- [X] T020 [P] [US3] Añadir pruebas de recuperación en app/src/test/java/com/example/wearg7/protocol/PeriodicRecoveryTest.kt: intento regular y hasta tres adicionales, pausas 5/15/30 s, cada intento <= min(120 s, restante), diez minutos desde incidencia, igualdad de deadline rechaza éxito, no avance no renueva presupuesto, éxito posterior cierra incidencia y fallo no recuperable detiene.
- [X] T021 [P] [US3] Añadir pruebas de cancelación/lifecycle en app/src/test/java/com/example/wearg7/PeriodicLifecycleTest.kt: detener durante espera/acquire/conexión/publicación/resultado, ocultar/recrear/onCleared, permisos y Bluetooth, nueva generación y ack tardío; cero adquisiciones durante diez minutos simulados, cleanup una vez y sin reanudar al volver.
- [X] T022 [P] [US3] Añadir pruebas de presentación en app/src/test/java/com/example/wearg7/ui/PeriodicGlucosePresentationTest.kt: última lectura inmutable en incidencia, tendencia ausente, vigencia desconocida y umbral 599999/600000 ms; estado detenido con causa y acción disponible, sin datos inventados.
- [X] T023 [US3] Implementar incidencia y recuperación en app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt reutilizando RecoveryCycle/RecoveryPolicy sin editar: «deadline = inicio + 600000; máximo 3 intentos adicionales; mensajes no renuevan»; falta de avance como causa propia, comprobación de generación/deadline antes de aceptar y StoragePending/Unresolved como terminal prioritario.
- [X] T024 [US3] Implementar invalidación de generación y cancelación estructurada en app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt: no admitir callback tardío, esperar cierre/liberación antes de otro intento y limpiar referencias efímeras al código; conservar última lectura al detener seguimiento.
- [X] T025 [US3] Conectar detenerSeguimiento y prerequisites/lifecycle en app/src/main/java/com/example/wearg7/MainViewModel.kt: cancelar también coordinador al ocultar/finalizar, conservar comportamiento inicial y excepción del diálogo de emparejamiento; onHostStarted no reanuda; no reutilizar stop que descarta lectura para la nueva acción detener y no permitir nuevo inicio hasta cleanup.
- [X] T026 [US3] Completar estados Recuperando/Detenido, causa, acciones actuales de ajustes/reintento y botón Detener en app/src/main/java/com/example/wearg7/ui/PeriodicGlucoseScreen.kt y app/src/main/java/com/example/wearg7/ui/G7App.kt; mantener antigüedad mediante ReadingFreshness existente, sin modificar pantalla de código ni acciones anteriores a primera medición.
- [X] T027 [US3] Ejecutar T020–T022 y pruebas conjuntas de duplicado entre sesiones, respuestas inválidas/calentamiento, permisos, bloqueo de almacenamiento y regreso tras ocultar; documentar resultado en specs/013-periodic-glucose-update/validation.md y confirmar que no aparece otro sensor ni actividad de fondo.

## Fase 6: Validación transversal y cierre

- [X] T028 Ejecutar .\gradlew.bat :app:testDebugUnitTest y .\gradlew.bat :app:assembleDebug sobre implementación final; registrar resultados, recuento real, APK y bloqueos en specs/013-periodic-glucose-update/validation.md sin acreditar interoperabilidad por JVM.
- [X] T029 Revisar diff contra hashes de T001, cumplimiento de FR-001–FR-010 y cinco principios constitucionales, privacidad de diagnósticos y ausencia de servicios/dependencias nuevas; registrar revisión en specs/013-periodic-glucose-update/validation.md. Cualquier necesidad de tocar recorrido protegido exige exponer conflicto antes de implementarlo.
- [ ] T030 Validar en el reloj la primera conexión y lectura, y observar tres mediciones nuevas en tres ventanas consecutivas de cinco minutos con la app visible y sin intervención, según specs/013-periodic-glucose-update/quickstart.md. Confirmar por la antigüedad si se repite el valor. Registrar versión, condiciones y resultado por ciclo sin datos personales en specs/013-periodic-glucose-update/validation.md. Si falta hardware, dejar pendiente. La latencia de SC-001 se verifica en T034.
- [ ] T031 Validar en reloj redondo legibilidad/tacto de estados y Detener, conservación de antigüedad, interrupción controlada y recuperación/detención, ocultación sin reanudación; registrar PASS/FAIL/NO EJECUTADO en specs/013-periodic-glucose-update/validation.md sin afirmar segundo plano.
- [X] T032 Actualizar evidencia y límites en specs/013-periodic-glucose-update/quickstart.md y specs/013-periodic-glucose-update/validation.md; diferenciar implementación, JVM, compilación y prueba física. Mantener sin marcar tareas físicas no ejecutadas; no crear remoto, publicar ni cambiar autenticación por un fallo del seguimiento.
- [X] T033 Preparar medición de latencia para la compilación debug. Marcar con el mismo reloj monotónico la admisión al publicar la lectura en app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt y su primera presentación en app/src/main/java/com/example/wearg7/ui/PeriodicGlucoseScreen.kt. Correlacionar ambos hitos en memoria para la misma lectura, ignorar recomposiciones y descartar hitos pendientes al terminar el seguimiento. Emitir solo la duración relativa por ciclo en debug, sin glucosa, código ni identificadores, y mantener la compilación de producción sin esta salida. Comprobar la correlación con datos sintéticos y ejecutar :app:testDebugUnitTest y :app:assembleDebug antes de probar en el reloj.
- [ ] T034 Medir en el reloj el intervalo de admisión a presentación de las tres mediciones posteriores de T030 con la APK debug de T033, según specs/013-periodic-glucose-update/quickstart.md. Registrar duración y PASS/FAIL/NO EJECUTADO por ciclo en specs/013-periodic-glucose-update/validation.md. SC-001 se cumple cuando las tres ventanas pasan T030 y cada duración es de 5 s o menos. Para verificar la latencia de cada medición, deben constar los dos hitos de la misma lectura: su admisión por el coordinador y su primera presentación en pantalla. Si falta cualquiera de los dos o no se pueden correlacionar, registrar la latencia de ese ciclo como NO EJECUTADA y conservar por separado el resultado de cadencia de T030.

- [X] T035 Ajustar el tercer reintento a la siguiente ventana estimada en app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt y verificar agenda, recuperación y detención con tiempo virtual en app/src/test/java/com/example/wearg7/protocol/PeriodicRecoveryTest.kt. Ejecutar la suite y compilar la APK debug antes de repetir T030, T031 y T034.

- [X] T036 Cambiar la reconexión inicial y periódica a búsqueda dirigida sin plazo ni máximo de intentos en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt y app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt. Verificar recuperación tardía, cancelación y liberación de recursos y compilar la APK.

## Dependencias y orden de ejecución

```text
T001 → T002 → (T003 || T004) → T005
  → US2: (T006 || T007) → T008 → T009 → T010 → T011
  → US1: (T012 || T013 || T014) → T015 → T016 → T017 → T018 → T019
  → US3: (T020 || T021 || T022) → T023 → T024 → T025 → T026 → T027
  → T028 → T029 → T032 (registro inicial ya completado)
  → T033 → T035 → T036 → T030 → (T034 con evidencia de la misma sesión) → T031
```

US2 y US1 son P1; US2 precede a la integración de US1 por la condición de preservar la primera lectura. US3 P2 añade tolerancia y control al seguimiento de US1. No prometer historias independientes en ejecución de app cuando comparten integración: cada una tiene prueba independiente con dobles/semillas, pero las dependencias reales de entrega son las anteriores. Las tareas físicas T030/T031 dependen de hardware y no se convierten en PASS por pruebas simuladas.

T030 puede ejecutarse antes de T033 para comprobar la cadencia visual. Para cerrar T034 se necesita una sesión de tres ventanas con la APK instrumentada. En una sesión compartida, completar las tres ventanas antes de interrumpir el seguimiento para T031.

Dentro de cada grupo de pruebas se pueden crear archivos en paralelo, una vez terminadas las fases anteriores y definidos sus contratos. Deben fallar por la conducta ausente, no por sintaxis/fixtures incompletos. T003/T004 son independientes; T005 espera ambos. Las ediciones compartidas de MainViewModel, coordinador, G7App y pantalla periódica son secuenciales.

## Ejemplos de paralelismo por historia

- US2: T006 prueba el decorador y T007 la frontera mediante runner espía, en archivos distintos tras fundamentos.
- US1: T012 prueba la política, T013 el runner y T014 el coordinador con dobles, tras US2.
- US3: T020 comprueba recuperación, T021 lifecycle y T022 presentación, tras US1.

No ejecutar dos tareas que modifiquen validation.md simultáneamente. Las marcas [P] no eliminan sus dependencias de fase.

## Estrategia de implementación y MVP

Primero fundamentos y US2; después US1 con tres ciclos virtuales. Ese es el MVP técnico de cadencia en condiciones normales, protegido por US2, sin aceptación física todavía. Completar US3 antes de entregar para uso: proporciona detención, falta de datos y recuperación acotada exigidas en spec. Ejecutar luego suite/build, revisión del diff y prueba física. Un fallo de conexión inicial bloquea entrega y se investiga sin reescribir el protocolo protegido.

## Cobertura y revisión documental

| Requisitos | Tareas principales |
| --- | --- |
| FR-001, SC-002 | T001, T006–T011, T029, T030 |
| FR-002, FR-003, SC-001 | T012–T019, T028, T030, T033–T034 |
| FR-004, SC-003 | T012, T015, T020, T022, T027 |
| FR-005 | T004, T019, T022, T026 |
| FR-006 | T013, T016, T020, T023, T027, T035 |
| FR-007, SC-004 | T021, T024–T027, T031 |
| FR-008 | T006, T008, T013, T016–T018, T021 |
| FR-009 | T021, T025, T029, T031 |
| FR-010 | T011, T028, T030–T034 |

36 tareas: preparación 2, fundamentos 3, US2 6, US1 8, US3 8, cierre 9. Estado actual: 33 completadas y 3 pendientes (T030, T031 y T034). Las 9 tareas [P] corresponden a trabajo ya completado. La evidencia consta en validation.md.
