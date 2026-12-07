# Tareas: Reconexión y recuperación automática

**Entrada**: [especificación](spec.md), [plan](plan.md), [investigación](research.md), [modelo](data-model.md), [sesiones](contracts/recovery-session.md), [interfaz](contracts/recovery-ui.md) y [guía](quickstart.md).
**Fecha**: 2026-11-02. Rama actual `main`; sin crear rama, commit ni publicación.
**Organización**: fases por historia; 31/33 tareas completadas, T018/T025 manuales pendientes (véase validation.md). Los paths son relativos a la raíz WearG7. [P] permite trabajo en archivos independientes una vez satisfechos los prerrequisitos indicados; no autoriza ejecutar agentes automáticamente.
**Pruebas**: incluidas por los criterios de aceptación y FR-016 de la especificación y la constitución. Escribir las pruebas de comportamiento antes de su implementación, comprobar que detectan la ausencia del comportamiento y ejecutarlas después. No presentar simulación como interoperabilidad.

## Fase 1 — Preparación

**Objetivo**: fijar la base existente sin reconstruir capacidades implementadas.

- [X] T001 Inspeccionar código, pruebas, Gradle y estado Git actuales; registrar base, cambios previos que preservar y diferencias respecto al plan en specs/006-auto-reconnection/validation.md, sin modificar versiones ni introducir datos reales.
- [X] T002 Confirmar la correspondencia de los contratos y escenarios AUTO-01..10/MAN-01..03 con el árbol actual y anotar prerrequisitos disponibles (JDK/SDK/reloj/superficies Wear) en specs/006-auto-reconnection/validation.md; identificar hardware ausente como pendiente, sin usarlo para omitir implementación local verificable.

## Fase 2 — Fundamentos que bloquean las historias

**Objetivo**: propietario único, política acotada y ejecución de sesión reutilizable. No habilitar el ciclo en producción hasta completar la integración de US1.

- [X] T003 Definir RecoveryTarget en app/src/main/java/com/example/wearg7/bluetooth/SensorCandidate.kt antes de los contextos y ciclos: endpointKey solo en memoria/redactado, createdInJourney, «Inmutable durante el recorrido», «No usa nombre, código ni RSSI» y «Dirección distinta nunca es actualización del objetivo»; representa continuidad de extremo BLE según FR-002, sin garantía de identidad física única.
- [X] T004 Crear pruebas de extracción sin cambio funcional en app/src/test/java/com/example/wearg7/protocol/SessionAttemptResultTest.kt: resultado tipado, causa/fase/momento del corte preservados, cierre de sesión antes de devolver, publicación pendiente prioritaria y cancelación del padre distinta del fallo del hijo.
- [X] T005 Definir app/src/main/java/com/example/wearg7/protocol/SessionAttemptResult.kt con ReadingReceived, Failed, Cancelled, StoragePending y AdmissionBlocked; incluir «diagnóstico cerrado de fase/categoría, sin texto remoto ni datos personales», objetivo conocido, estado de publicación y timestamp monotónico del corte, sin inferir éxito desde AuthenticationAccepted.
- [X] T006 Extraer la sesión interna y el contexto de recorrido en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt: journeyId único, target «fijado una sola vez al seleccionar Unique», pairingCode «no serializable, no incluido en toString/logs», prerequisites actualizables, reservationOwned y activeSessionGeneration que «cambia por intento y se invalida al cancelar»; un acquire/release por recorrido y cleanup por sesión, conservando inicialmente ejecución única.
- [X] T007 [P] Crear pruebas del presupuesto, terminal y tabla de elegibilidad en app/src/test/java/com/example/wearg7/protocol/RecoveryPolicyTest.kt: fronteras 4999/5000, 14999/15000, 29999/30000, 599999/600000 ms, todas las categorías/fases del contrato, cancelación y cero cuarto intento; en el intento 3 comprobar fallo recuperable -> Exhausted, rechazo -> InterventionRequired y guardado incierto -> StoragePending con bloqueo; no equiparar Recovery.Retry con recuperable.
- [X] T008 Implementar app/src/main/java/com/example/wearg7/protocol/RecoveryCycle.kt: cycleId/journeyId/target, disconnectedAtElapsedMs, «deadlineElapsedMs = corte + 600000», «attemptsStarted: entero 0..3; no incluye intento inicial del usuario», próximo intento corte+5000 o fin de cleanup previo+15000/+30000, fases Waiting/Attempting/WaitingReading y terminal «Recovered, Exhausted, Cancelled, InterventionRequired; inicialmente ausente»; «Un terminal se fija una vez» y «now >= deadline prohíbe iniciar o admitir éxito».
- [X] T009 Implementar app/src/main/java/com/example/wearg7/protocol/RecoveryPolicy.kt según la allowlist de contracts/recovery-session.md: solo Disconnected elegible crea ciclo; dentro de ciclo ausencia y vencimientos permitidos consumen intento; en el tercer fallo recuperable agotar, en fallo no recuperable requerir intervención y ante guardado incierto conservar StoragePending/bloqueo; resto detiene; InitialDeadline solo con última fase efectiva Scanning/Connecting, sin ocultar fallo conocido.
- [X] T010 Integrar control del padre/hijo y reloj inyectable en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt: cancelación manual/requisitos/agotamiento invalidan recorrido incluso sin sesión, cortes cancelan solo hijo, presupuestos locales truncados al global, reserva retenida en pausas y StoragePending respetado; ejecutar T004/T007 antes de habilitar integración automática.

**Checkpoint**: extracción y fundamentos probados; una sesión sigue teniendo sus garantías existentes. T007 puede escribirse en paralelo a T005/T006 tras T004; T008/T009 dependen de T007 y se ejecutan secuencialmente. T010 depende de T006/T008/T009.

## Fase 3 — US1: Recuperar un corte transitorio (P1)

**Objetivo**: recuperar el mismo extremo observado y obtener lectura sin nueva acción.
**Prueba independiente**: corte tras Unique, objetivo vuelve disponible, nueva autenticación y publicación, lectura válida; otro candidato nunca conecta. Simulación verifica lógica; MAN-01 acredita el recorrido real.

### Pruebas

- [X] T011 [P] [US1] Crear pruebas del contrato de búsqueda dirigida en app/src/test/java/com/example/wearg7/bluetooth/RecoveryTargetSelectionTest.kt: objetivo exacto, candidatos ajenos ignorados, dirección distinta no inferida, observación nueva obligatoria, handles incompatibles ambiguos, cancelación sin scan activo y callbacks tardíos ignorados.
- [X] T012 [P] [US1] Crear pruebas de integración AUTO-01/05/07 en app/src/test/java/com/example/wearg7/protocol/AutoReconnectionTest.kt con fixtures sintéticos: corte antes/después de autenticación, reautenticación/publicación por sesión, solo lectura actual declara recuperación, descarte de datos de sesión anterior y agotamiento acotado.

### Implementación e integración

- [X] T013 [US1] Definir puerto y selección dirigida en app/src/main/java/com/example/wearg7/bluetooth/ConnectionPorts.kt usando RecoveryTarget ya creado en T003; exigir objetivo explícito sin fallback a búsqueda libre y preservar el puerto de selección inicial. No redefinir el modelo ni retrasar su creación a esta historia.
- [X] T014 [US1] Implementar búsqueda dirigida en app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt reutilizando flujo/filtro existentes, nueva observación y comprobación de coherencia del handle con key, timeout y finally de cierre; preservar selección inicial sin objetivo y pasar T011.
- [X] T015 [US1] Conectar RecoveryCycle a startDiscovery en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt: primer corte observado con objetivo fija plazo, cleanup precede pausa, intentos secuenciales consumidos al buscar, ningún corte renueva contadores y ningún cierre normal crea ciclo; pasar T012 y regresiones de sesión.
- [X] T016 [US1] Reutilizar en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt el código temporal para ejecutar authenticate completo y publicación nueva por sesión, con AuthenticationAttempt/FirstGlucoseAttempt/router nuevos; no leer CredentialStore legado ni añadir ruta abreviada; descartar candidatos del intento cortado y conservar GlucoseScreen tras éxito sin reiniciar recepción.
- [X] T017 [US1] Añadir estado compuesto básico de recuperación en app/src/main/java/com/example/wearg7/protocol/G7ConnectionState.kt y su mapeo/ruta en app/src/main/java/com/example/wearg7/ui/G7UiState.kt y app/src/main/java/com/example/wearg7/ui/G7App.kt: «Reconectando», fase y Cancelar accesible desde primer incremento; integrar callbacks existentes sin ocultarlos por reserva propia Active.
- [ ] T018 [US1] Ejecutar MAN-01 de specs/006-auto-reconnection/quickstart.md y registrar resultado en specs/006-auto-reconnection/validation.md: tres ensayos físicos consecutivos, mismo objetivo, aceptación y guardado nuevos, lectura contrastada independientemente antes de 600 s y pausas medidas; si no hay hardware, dejar esta tarea pendiente; rechazo de J-PAKE/rotación sin soporte bloquean aceptación física, sin fallback.

**Checkpoint**: US1 verificable localmente con pruebas de extremo a extremo sintéticas y salida básica. T018 es aceptación física separada; no bloquea continuar US2/US3 locales si falta hardware, pero impide declarar interoperabilidad completa.

## Fase 4 — US2: Entender y detener recuperación (P1)

**Objetivo**: progreso completo, cancelación, agotamiento e intervención comprensibles.
**Prueba independiente**: sensor ausente, cancelación en pausa/fases, permisos/Bluetooth perdidos y guardado incierto; cero reanudaciones al volver y acciones visibles.

### Pruebas

- [X] T019 [P] [US2] Crear pruebas AUTO-02/03/04/06 en app/src/test/java/com/example/wearg7/protocol/RecoveryTerminationTest.kt: cortes repetidos, vencimiento en cada fase/pausa, límites absolutos sin adelanto, cancelación del padre y cero actividad tras terminal; cubrir matriz de fallos con precedencia de publicación incierta, incluido intento 3 con rechazo frente a fallo recuperable y guardado incierto al agotar/vencer.
- [X] T020 [P] [US2] Crear pruebas de presentación/acciones AUTO-09 en app/src/test/java/com/example/wearg7/ui/RecoveryPresentationTest.kt: contador próximo/actual, cuenta atrás por techo, todos los estados españoles, Active propio mantiene Cancelar y tick no programa conexiones.

### Implementación e integración

- [X] T021 [US2] Definir app/src/main/java/com/example/wearg7/ui/RecoveryPresentation.kt con fase, «índice siguiente/actual 1..3, máximo 3», próximo instante, causa y acción; «Durante una pausa se muestra el índice del próximo intento, no un intento ya consumido» y «No contiene dirección ni claves»; usar presentación existente de glucosa solo para lectura exitosa.
- [X] T022 [US2] Implementar app/src/main/java/com/example/wearg7/ui/RecoveryScreen.kt y completar app/src/main/java/com/example/wearg7/ui/G7UiState.kt y app/src/main/java/com/example/wearg7/ui/G7App.kt con estados del contrato, pausa por techo(max(0,restante)/1000), tick <=1 s solo visible, scroll y objetivos >=48 dp, agotamiento con motivo y acciones sin autoabrir ajustes/permisos.
- [X] T023 [US2] Integrar snapshot actualizado de requisitos antes de cada intento y parada también durante pausa en app/src/main/java/com/example/wearg7/MainViewModel.kt; revisar app/src/main/java/com/example/wearg7/MainActivity.kt para preservar onStop y cero reinicio en onResume; cancelación/stop/onCleared deben invalidar padre y generación, sin depender de un GATT activo.
- [X] T024 [US2] Completar arbitraje de terminación y estados de intervención en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt: resultado visible <=1 s, causa original conservada, ningún intento posterior a cancelación/deadline, limpieza propia y guardado pendiente con resolución solo histórica; pasar T019/T020 y regresiones previas.
- [ ] T025 [US2] Ejecutar MAN-02 y MAN-03 de specs/006-auto-reconnection/quickstart.md, registrando por separado tiempos físicos y revisión visual/táctil 192/227 dp en specs/006-auto-reconnection/validation.md; comprobar cancelación, vuelta de ajustes, ausencia prolongada, acciones >=48 dp y textos largos; dejar pendiente lo no ejecutado por falta de entorno.

**Checkpoint**: US2 cubre estados y control completo. Su prueba sintética es independiente del éxito físico de US1; comparte la infraestructura y requiere integración local US1, no T018.

## Fase 5 — US3: Reintentar sin mezclar recorridos (P2)

**Objetivo**: nuevo recorrido manual tras terminal, con exclusión y aislamiento de datos.
**Prueba independiente**: cerrar un ciclo, iniciar otro, introducir mensajes y publicaciones tardías; una sola reserva y cero éxitos de otra sesión.

### Pruebas

- [X] T026 [P] [US3] Crear pruebas AUTO-07/08 en app/src/test/java/com/example/wearg7/protocol/RecoveryIsolationTest.kt: diez ciclos éxito/agotamiento/cancelación, nuevos recorridos y generaciones, callbacks tardíos, carrera lectura/corte/deadline, una reserva total y cero actividad propia al terminar.
- [X] T027 [P] [US3] Añadir regresiones en app/src/test/java/com/example/wearg7/AuthenticationLifecycleTest.kt y app/src/test/java/com/example/wearg7/FirstGlucoseLifecycleTest.kt: propietario ajeno no entra entre pausas, pendiente bloquea reintento y recreación no restaura ciclo, confirmación histórica no inicia glucosa, cierre normal tras éxito produce cero recuperación.

### Implementación e integración

- [X] T028 [US3] Completar en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt guards de journeyId/sesión al publicar cada callback y resultado, release único tras cleanup y terminal irrevocable; descartar colas/confirmaciones previas, no transferir referencias de orden entre sesiones ni rejuvenecer edad; pasar T026.
- [X] T029 [US3] Completar reintento manual en app/src/main/java/com/example/wearg7/MainViewModel.kt y acciones en app/src/main/java/com/example/wearg7/ui/G7UiState.kt: exigir recorrido previo liberado y nueva admisión válida, preservar bloqueo del coordinador y descartar contexto/lectura al salir; no restaurar código/ciclo mediante estado serializado; pasar T027 y suite de lifecycle.
- [X] T030 [US3] Registrar ejecución sintética de diez ciclos y trazabilidad de exclusión/cierre normal en specs/006-auto-reconnection/validation.md, con resultados y límites, sin almacenar código, dirección, valores personales ni tramas.

**Checkpoint**: US3 validable por fixtures incluso con MAN-01 pendiente; depende de la integración local US1/US2 para verificar el recorrido completo.

## Fase 6 — Verificación transversal y cierre

- [X] T031 Revisar privacidad del nuevo contexto/modelos/UI en app/src/main/java/com/example/wearg7/protocol/RecoveryCycle.kt y app/src/main/java/com/example/wearg7/MainViewModel.kt; añadir prueba de representaciones redactadas en app/src/test/java/com/example/wearg7/protocol/RecoveryPrivacyTest.kt y registrar ausencia de nueva persistencia/exportación/logs personales en specs/006-auto-reconnection/validation.md (AUTO-10).
- [X] T032 Ejecutar .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain; revisar resultados XML en app/build/test-results/testDebugUnitTest y registrar comandos, entorno, totales y fallos resueltos en specs/006-auto-reconnection/validation.md; no reutilizar conteos históricos ni suavizar pruebas de autenticación/parser para aprobar.
- [X] T033 Revisar trazabilidad FR-001..016/SC-001..006, cinco principios constitucionales, enlaces y git diff --check; actualizar estado de entrega en specs/006-auto-reconnection/validation.md y specs/006-auto-reconnection/quickstart.md distinguiendo pruebas locales, visuales y físicas pendientes; no declarar completadas T018/T025 sin ejecución ni introducir cambios fuera del alcance.

## Dependencias y orden de ejecución

    T001 -> T002 -> T003 -> T004 -> T005 -> T006
                      -> T007 -> T008 -> T009
    T006 + T008 + T009 -> T010
    T010 -> US1 local (T011..T017)
    US1 local -> T018 (MAN-01, aceptación física)
    US1 local -> US2 (T019..T025)
    US1 local + US2 local -> US3 (T026..T030)
    US1/US2/US3 locales -> T031 -> T032 -> T033

- US1: T011/T012 se escriben independientemente tras fundamentos; T013 -> T014; T015 requiere T014/T012; T016 requiere T015; T017 integra ambos. T018 requiere recorrido local US1 y dependencias físicas 004/005 disponibles.
- US2: T019/T020 independientes tras US1 local; T021 -> T022; T023 integra control; T024 requiere T019/T020/T022/T023. T025 requiere interfaz/recorrido US2 y entorno físico/visual.
- US3: T026/T027 independientes tras US2 local; T028 -> T029 -> T030, con T026/T027 como pruebas previas.
- T018 y T025 pueden seguir pendientes por hardware mientras se completan trabajo local y informe T033. El informe debe expresar aceptación parcial, no funcionalidad real validada.
- Los archivos compartidos G7StateMachine/MainViewModel/G7UiState no se modifican en paralelo entre historias. No hay independencia arquitectónica ficticia: las pruebas de cada historia sí tienen criterios propios.

## Ejemplos de paralelismo

- Fundamentos: T007 (pruebas de política) con T005/T006 (resultado y extracción), después de fijar contrato con T004; integrar antes de T010.
- US1: T011 (selector BLE) y T012 (sesiones) en archivos separados, tras T010.
- US2: T019 (terminación) y T020 (presentación) tras US1 local.
- US3: T026 (aislamiento de máquina) y T027 (lifecycle) tras US2 local.

Los marcadores [P] indican ausencia de conflictos entre esos pares concretos, no ejecución anticipada sobre sus prerrequisitos. No se ejecutan agentes en esta generación de tareas.

## Estrategia incremental y MVP

1. Preparación y fundamentos, conservando comportamiento existente y prueba de regresión de extracción.
2. MVP local US1, incluyendo límites y cancelación básica ya obligatorios: recuperar un corte, mismo extremo, autenticación/publicación nuevas y lectura válida. No entregar actividad automática sin estos controles.
3. US2 completa progreso/acciones y ensayos de parada/visualización; US3 completa aislamiento entre recorridos y reintento manual. Verificar cada historia antes de la siguiente.
4. Aceptación real requiere T018 y parte física de T025; fallo de identidad o J-PAKE repetido exige revisión del diseño, sin fallback. Los fixtures no satisfacen SC-001.
5. Ejecutar suite/build y cerrar informe con estado explícito por criterio. Sin crear servicio, reanudación persistente, nuevos protocolos o actualizaciones de herramientas.

## Trazabilidad de cobertura

| Requisitos / resultados | Tareas principales |
| --- | --- |
| FR-001/002, AUTO-01 | T003, T011..T015, T018 |
| FR-003/004, SC-002, AUTO-02/03 | T007..T010, T015, T019, T024/T025 |
| FR-005/006, AUTO-04 | T007/T009, T019, T023/T024 |
| FR-007, AUTO-05 | T004..T006, T016, T019, T027 |
| FR-008/015, SC-006, AUTO-09 | T017, T020..T025 |
| FR-009/013, SC-003, AUTO-06 | T010, T019, T023..T025, T027 |
| FR-010/011, SC-005, AUTO-07 | T012/T016, T026..T029 |
| FR-012, SC-004, AUTO-08 | T006/T010, T026..T030 |
| FR-014, AUTO-10 | T005/T006/T013/T021, T031 |
| FR-016, SC-001, MAN-01..03 | T018/T025, T030/T032/T033 |

**Resumen**: 33 tareas: preparación 2, fundamentos 8, US1 8, US2 7, US3 5 y cierre transversal 3. Seis tareas [P] en historias y una en fundamentos. Sin hooks: .specify/extensions.yml no existe al generar esta lista.
