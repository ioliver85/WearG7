# Tareas: trazas de las fases importantes

**Entrada**: `specs/008-logcat-diagnostics/`.
**Documentos**: spec.md, plan.md, research.md, data-model.md,
contracts/logcat-events.md y quickstart.md. Constitución 1.0.0.
**Organización**: preparación → base → US1 (P1) → US3 (P1) → US2 (P2) → transversal.
Se conservan los números de historia de la especificación aunque cambie su orden.

Todas las rutas son relativas a la raíz del repositorio. Archivos nuevos se indican
por su destino exacto. `[P]` permite ejecutar las tareas indicadas simultáneamente
solo después de sus prerrequisitos. Las casillas marcadas reflejan trabajo completado y evidencia registrada en quickstart.md.
Las trazas parciales existentes se reutilizan y normalizan, no se rehacen como funcionalidad nueva.

Las pruebas se incluyen por los escenarios de aceptación y SC-001 a SC-006 de la
especificación. Escribir primero las comprobaciones de la diferencia y constatar que
detectan su ausencia, sin añadir pruebas que solo repitan textos de implementación.

## Fase 1: preparación

**Objetivo**: confirmar la diferencia sobre la copia de trabajo actual, sin crear módulos o dependencias.

- [X] T001 Revisar código, pruebas y cambios locales previos; registrar en `specs/008-logcat-diagnostics/quickstart.md` la cobertura inicial por propietario, las trazas reutilizables y los comandos de verificación, distinguiendo evidencia previa de validación de este contrato.
- [X] T002 Concretar en `specs/008-logcat-diagnostics/contracts/logcat-events.md` los enums de fase/subfase, resultado y motivo técnico necesarios para los escenarios, incluidos prerrequisitos, servicios, rondas, bonding, publicación y rechazo de lectura; conservar v1, etiqueta WearG7, campos permitidos y semántica de terminales del diseño.

## Fase 2: base compartida obligatoria

**Objetivo**: disponer de correlación, eventos seguros y sink comprobable antes de instrumentar historias.

- [X] T003 Crear `app/src/main/java/com/example/wearg7/logging/TraceContext.kt` con contexto inmutable y generador efímero, respetando literalmente: process «Nuevo al arrancar; sin procedencia de sensor/usuario»; journey «Creado antes de validar admisión; único dentro de proceso»; attempt «Hijo de recorrido; nuevo para cada intento»; operation «Hijo de intento o proceso para recuperación inicial»; cycle «Une recuperación y sus intentos»; «Un evento de intento requiere journey; una operación de arranque puede carecer de ambos»; nunca persistir la jerarquía ni usar UUID de PublicationControl o secuencias del sensor.
- [X] T004 Crear `app/src/main/java/com/example/wearg7/logging/DiagnosticEvent.kt` con campos y enums de T002, respetando literalmente: version «1 para este contrato»; sequence «Secuencia atómica dentro del proceso»; elapsedMs «Reloj monotónico local, no tiempo de una lectura»; context «Parentesco conservado al cambiar hilos/scope»; event «Catálogo del contrato»; phase «Admisión, búsqueda, conexión, servicios, preparación, autenticación, bonding, almacenamiento, lectura, recuperación, limpieza»; outcome «Inicio, completado, rechazado, fallido, timeout, cancelado, pendiente, no resuelto, descartado, omitido»; severity «DEBUG, INFO, WARN o ERROR»; reason «Categoría técnica; nunca texto de excepción»; status «Código Android conocido, sin convertir payloads arbitrarios»; channel «AUTHENTICATION, CRYPTO_DATA o CONTROL_DATA»; durationMs/waitMs «No negativos»; count/retry «No negativos; retry respeta límites existentes»; «No campos String libres para detalles ni serialización de objetos. Valores ausentes se omiten».
- [X] T005 Implementar sink tipado, reloj inyectable y emisor seguro en `app/src/main/java/com/example/wearg7/logging/DiagnosticSink.kt` y `app/src/main/java/com/example/wearg7/logging/G7Logger.kt`: formato de una línea del contrato, salida Android debug y no-op release, barrera final BuildConfig.DEBUG, omisión de construcción de mensajes desactivados y aislamiento de excepciones ordinarias; no ejecutar sinks arbitrarios bajo cerrojos de negocio ni añadir I/O o trabajos persistentes.
- [X] T006 Añadir capturador de eventos y reloj falso en `app/src/test/java/com/example/wearg7/support/DiagnosticFixtures.kt` y pruebas de restricciones de T003/T004, secuencia concurrente y aislamiento de sink en `app/src/test/java/com/example/wearg7/logging/DiagnosticModelTest.kt`; comprobar parentesco, campos omitidos y ausencia de payloads libres, no solo igualdad de mensajes.
- [X] T007 Añadir sobrecargas de diagnóstico delegadas en `app/src/main/java/com/example/wearg7/bluetooth/ConnectionPorts.kt` y `app/src/main/java/com/example/wearg7/storage/CredentialWriter.kt`, con contexto opcional en ConfirmedPublication y compatibilidad de dobles actuales; conservar CredentialWriter como interfaz funcional, sin setters globales, cambios de selección o referencias personales en el contexto.

**Punto de control**: T001–T007 completas. Los eventos son seguros y comprobables incluso antes de instrumentar fases reales.

## Fase 3: US1 — reconstruir el recorrido (P1, primer incremento funcional)

**Objetivo**: identificar inicio, fases realmente ejecutadas, espera y desenlace desde una captura.
**Prueba independiente**: recorridos sintéticos de éxito, fallo temprano y búsqueda de
90 segundos; reconstruir todas las fases alcanzadas y su resultado sin consultar UI.

### Pruebas de aceptación

- [X] T008 [P] [US1] Crear `app/src/test/java/com/example/wearg7/protocol/DiagnosticJourneyTest.kt` con recorridos controlados, rechazo por entrada/prerrequisitos/actividad/almacenamiento, dos recorridos consecutivos y terminal global único; usar los fixtures de T006 y exigir eventos en puntos efectivos, sin depender de la recolección de StateFlow.
- [X] T009 [P] [US1] Crear `app/src/test/java/com/example/wearg7/bluetooth/DiagnosticScanTest.kt` para 90 segundos de búsqueda con reloj falso, heartbeat de 30 segundos, anuncios repetidos, cota de 32 claves y cancelación al coincidir con un tick; pausar un heartbeat preparado antes de entrar al punto de emisión, cerrar el escaneo y reanudarlo; exigir su descarte, cero actividad tras SCAN_STOP, cierre único y misma entrega/selección con diagnóstico activo o inactivo.
- [X] T010 [P] [US1] Crear `app/src/test/java/com/example/wearg7/protocol/DiagnosticPhaseCoverageTest.kt` aprovechando fixtures de `app/src/test/java/com/example/wearg7/support/FirstGlucoseFixtures.kt` para servicios, preparación, rondas, aceptación remota, publicación y lectura; comprobar que derivación de clave no implica aceptación y publicación no implica lectura, sin eventos por fragmento.

### Implementación

- [X] T011 [US1] Instrumentar solicitudes y rechazos anteriores a sesión en `app/src/main/java/com/example/wearg7/MainViewModel.kt` y `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`: compartir contexto de solicitud al delegar, crear recorrido antes de validar, registrar admisión y un único JOURNEY_END desde el arbitraje real; reenviar contexto en scanner dirigido y writer reservado, sin duplicar solicitudes ni cambiar decisiones.
- [X] T012 [US1] Propagar contexto por intento y operación en `app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt`, incluidos scanner, connector, motor, receiver y ConfirmedPublication; sustituir las trazas locales previas por ATTEMPT_START/END y eventos del contrato, conservando cancelación, budgets, resultados y limpieza.
- [X] T013 [US1] Normalizar `app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt`: contexto por llamada, inicio/resultado/cierre, heartbeat hijo solo debug cada 30 segundos, deduplicación privada de máximo 32 claves y resumen al llegar a la cota; liberar claves al cerrar y no alterar trySend/selección; comprobar vigencia y emitir actividad en un único punto serializado con el cierre mediante sincronización diagnóstica independiente de cerrojos de negocio, descartando heartbeat preparado que llegue después del cierre; conservar eventos de limpieza y satisfacer T009.
- [X] T014 [US1] Propagar contexto antes de conectar e instrumentar conexión, descubrimiento, validación de servicios y suscripciones en `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt` y `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt`; crear operaciones lógicas y mapear UUID a canales permitidos sin serializar UUID, dispositivos, buffers o cada write físico.
- [X] T015 [US1] Completar pares PHASE_START/END para preparación, rondas, verificación, confirmación y aceptación en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`; agregar escrituras físicas dentro de intercambios lógicos, retirar eventos previos duplicados sin contexto y cerrar fases interrumpidas sin inventar éxito ni cambiar criptografía.
- [X] T016 [US1] Instrumentar estado previo, solicitud y resultado u omisión de bonding en `app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt` y `app/src/main/java/com/example/wearg7/bluetooth/AndroidBondPlatform.kt`, pasando contexto por instancia y conservando las decisiones vigentes de vinculación.
- [X] T017 [US1] Propagar contexto y observar admisión, preparación y publicación normal en `app/src/main/java/com/example/wearg7/storage/AuthenticationProcessProvider.kt`, `app/src/main/java/com/example/wearg7/storage/CredentialCandidateStager.kt` y `app/src/main/java/com/example/wearg7/storage/CredentialPublicationCoordinator.kt`; preservar reservas y publicación durable; identificar la recuperación inicial como operación de proceso sin inventar recorrido.
- [X] T018 [US1] Instrumentar preparación, ventana, espera, recepción validada, rechazo tipado y terminal en `app/src/main/java/com/example/wearg7/protocol/FirstGlucoseReceiver.kt`, `app/src/main/java/com/example/wearg7/protocol/SessionNotificationRouter.kt` y `app/src/main/java/com/example/wearg7/glucose/GlucoseAdmissionPolicy.kt`; usar observador opcional para motivos sin cambiar accept, resumir motivos repetidos y no serializar availability, lecturas o notificaciones.
- [X] T019 [US1] Ejecutar T008–T010 y regresiones pertinentes de búsqueda/primera lectura, corregir diferencias y registrar en `specs/008-logcat-diagnostics/quickstart.md` fases cubiertas, resultados y comparación con no-op; conservar explícita la falta de validación física.

**Punto de control**: US1 utilizable de forma independiente con la base segura.
No requiere completar recuperación detallada de US2 para demostrar las fases de su recorrido.

## Fase 4: US3 — consultar trazas seguras (P1)

**Objetivo**: verificar privacidad, filtro común y desactivación de distribución.
**Prueba independiente**: captura sintética, dos contextos consecutivos, sink debug/no-op
y revisión del wiring de variante; sin necesidad de provocar recuperación real.

### Pruebas de aceptación

- [X] T020 [P] [US3] Crear `app/src/test/java/com/example/wearg7/logging/DiagnosticPrivacyTest.kt` con sentinelas sintéticos de PIN, claves, certificados, desafíos/respuestas, paquetes, nombres/direcciones, hashes identificadores, valores/tendencias/fechas y textos de excepciones; comprobar todas las rutas serializadas disponibles y exigir campos permitidos únicamente, sin retener objetos sensibles.
- [X] T021 [P] [US3] Crear `app/src/test/java/com/example/wearg7/logging/DiagnosticVariantTest.kt` para selector debug/no-op y BuildConfig de la variante ejecutada; exigir cero eventos, formato y trabajo diagnóstico evitado en modo deshabilitado, sin interpretar el stub android.util.Log como prueba de captura real.

### Implementación y comprobación

- [X] T022 [US3] Revisar y cerrar rutas de texto libre/Throwable en `app/src/main/java/com/example/wearg7/logging/G7Logger.kt` y sus llamadas en `app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt`, `app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt` y `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`; buscar también otras llamadas Log/G7Logger de la cobertura, normalizarlas al contrato y verificar la barrera final release sin nuevas dependencias.
- [X] T023 [US3] Ejecutar T020/T021 en debug y release con `:app:testDebugUnitTest :app:testReleaseUnitTest`, comprobar el wiring real de BuildConfig y documentar evidencia en `specs/008-logcat-diagnostics/quickstart.md`; verificar que el no-op no crea heartbeat diagnóstico, mensajes ni archivo/red, y registrar por separado la captura release física si no existe APK firmada utilizable.
- [X] T024 [P] [US3] Actualizar `specs/008-logcat-diagnostics/contracts/logcat-events.md` y `specs/008-logcat-diagnostics/quickstart.md` con formato y filtro realmente implementados, severidad, ejemplos sintéticos, interpretación de correlación/reinicio y limitaciones de captura parcial; mantener las prohibiciones y retención local.
- [X] T025 [US3] Revisar la captura de dos recorridos sintéticos y la salida de T020–T023, dejando en `specs/008-logcat-diagnostics/quickstart.md` evidencia de SC-004/005 y límites de lo revisado; no publicar ni incorporar capturas personales al repositorio.

**Punto de control**: US3 verificable como contrato y filtro con fixtures independientes.
La revisión transversal posterior incluirá también los eventos que añada US2.

## Fase 5: US2 — entender fallos y recuperación (P2)

**Objetivo**: distinguir operaciones interrumpidas, cierres, espera y resoluciones tardías.
**Prueba independiente**: provocar fallos con dobles por fase, recuperación y publicación
tras cancelación; identificar causa, parentesco y desenlace sin cambiar resultados de negocio.

### Pruebas de aceptación

- [X] T026 [P] [US2] Ampliar la cobertura de carreras de GattSession creando `app/src/test/java/com/example/wearg7/bluetooth/DiagnosticPlatformTest.kt` para inicio rechazado, status negativo, timeout, desconexión, callback tardío y errores de liberación; terminar una operación, iniciar otra del mismo tipo/canal y entregar un callback tardío: atribuirlo al contexto original solo si hay evidencia suficiente, o emitir AMBIGUOUS_ORIGIN sin operation cuando no pueda distinguirse; exigir causa/código, cierre único, ausencia de falsa atribución y mismo tratamiento de negocio sin eventos por fragmento.
- [X] T027 [P] [US2] Crear `app/src/test/java/com/example/wearg7/protocol/DiagnosticRecoveryTest.kt` apoyándose en `app/src/test/java/com/example/wearg7/protocol/RecoveryIsolationTest.kt`: cubrir desencadenante, esperas, tres intentos/diez minutos, cancelación y agotamiento; exigir parentesco de ciclo/intentos, único terminal y ausencia de actividad del intento cerrado.
- [X] T028 [P] [US2] Ampliar `app/src/test/java/com/example/wearg7/storage/StoragePublicationGateTest.kt` con contexto y sink para retorno pendiente/cancelado, confirmación posterior y no resuelto; exigir resultado de operación original después de JOURNEY_END sin otro terminal global y recuperación de arranque sin journey.

### Implementación

- [X] T029 [US2] Completar status Android, rechazo de inicio y observación de callbacks tardíos en `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt` y `app/src/main/java/com/example/wearg7/bluetooth/GattPlatform.kt`, mediante observador técnico opcional; usar únicamente contexto de procedencia demostrada y emitir CALLBACK_DISCARDED con reason=AMBIGUOUS_ORIGIN sin operation si Android no permite distinguir solicitudes, sin reasignación diagnóstica a la nueva operación; conservar la semántica de GattEvents y registrar fallos absorbidos por GattHandleOwner sin impedir liberación ni emitir cada callback repetido.
- [X] T030 [US2] Completar interrupción de operaciones y RESOURCE_CLOSE solicitado/completado/fallido en `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt`, `app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt` y `app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt`; crear ID de intercambio lógico antes de su primera escritura y capturar contexto inmutable en cada operación física pendiente, nunca consultar un intercambio global actual; vincular código de T029 solo con procedencia demostrada, resumir descartes y distinguir timeout/desconexión/cancelación sin añadir terminales, esperas ni cambios de negocio.
- [X] T031 [US2] Instrumentar recuperación y causas de interrupción en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt` y `app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt`: RECOVERY_START/WAIT/END, cycle/retry/waitMs, motivo de cancelación/pérdida de requisitos y terminal global idempotente; mantener tres intentos/diez minutos y las esperas vigentes.
- [X] T032 [US2] Completar STORAGE_STATE pendiente/no resuelto y resolución tardía en `app/src/main/java/com/example/wearg7/storage/AuthenticationProcessProvider.kt`, `app/src/main/java/com/example/wearg7/storage/CredentialCandidateStager.kt` y `app/src/main/java/com/example/wearg7/storage/CredentialPublicationCoordinator.kt`; capturar contexto antes de scope.launch y mantener viva solo su operación diagnóstica sin reabrir el recorrido, cancelar el trabajador o exponer IDs durables.
- [X] T033 [US2] Completar terminales técnicos de timeout/interrupción y resumen de rechazos en `app/src/main/java/com/example/wearg7/protocol/FirstGlucoseReceiver.kt` y `app/src/main/java/com/example/wearg7/protocol/SessionNotificationRouter.kt`; comprobar que una lectura validada, publicación confirmada y fallo posterior no se confunden ni modifican admisión o frescura existentes.
- [X] T034 [US2] Ejecutar T026–T028, reejecutar comprobaciones de privacidad/correlación sobre los nuevos eventos y registrar en `specs/008-logcat-diagnostics/quickstart.md` evidencia SC-002/004/006, incluyendo sink que falla y comparación de fixtures activo/no-op para selección, plazos configurados, resultados y recursos.

**Punto de control**: US2 puede evaluarse mediante fallos simulados sin depender de
reproducir errores destructivos o carreras en un sensor real.

## Fase 6: revisión transversal y validación

- [X] T035 Revisar trazabilidad FR-001–FR-014/SC-001–SC-006 y los cinco principios constitucionales, llamadas Log/G7Logger y eventos tardíos/duplicados; documentar resultado y desviaciones si existen en `specs/008-logcat-diagnostics/quickstart.md` y ajustar `specs/008-logcat-diagnostics/contracts/logcat-events.md` si el contrato ha evolucionado.
- [X] T036 Ejecutar desde `D:\src\WearG7` `:app:testDebugUnitTest :app:testReleaseUnitTest :app:assembleDebug :app:assembleRelease` con `gradlew.bat` y el argumento `'-Pandroid.onlyEnableUnitTestForTheTestedBuildType=false'`; registrar resultados, recuento real de pruebas, artefactos y bloqueos del entorno en `specs/008-logcat-diagnostics/quickstart.md`, sin atribuir interoperabilidad al ensamblado.
- [ ] T037 Ejecutar la matriz física de `specs/008-logcat-diagnostics/quickstart.md` en reloj autorizado: búsqueda de 90 s, cancelación, rechazo previo, segundo recorrido y fases de sensor realmente alcanzables; comprobar heartbeat 30 s ±5 s, filtro y ausencia de datos sensibles, y registrar evidencia anonimizada por escenario; mantener abierta esta tarea si faltan reloj, sensor o fases y no instalar release sin firma ni corromper almacenamiento.
- [X] T038 Actualizar `specs/008-logcat-diagnostics/tasks.md` y `specs/008-logcat-diagnostics/quickstart.md` con tareas realmente completadas, validación automatizada/física diferenciada, pendientes de captura release si corresponde y limitaciones; revisar `git diff --check` sin crear remoto, publicar o marcar validaciones no realizadas.

## Dependencias y orden de ejecución

```text
T001 → T002 → T003 → T004 → T005 → T006 → T007
                         base compartida completa
                                   ↓
US1: T008/T009/T010 → T011 → T012 → T013 → T014 → T015 → T016 → T017 → T018 → T019
                                   ↓
US3: T020/T021 → T022 y T024 → T023 → T025
                                   ↓
US2: T026/T027/T028 → T029 → T030 → T031 → T032 → T033 → T034
                                   ↓
                         T035 → T036 → T037 → T038
```

Las pruebas de cada historia se redactan antes de su instrumentación correspondiente.
Dentro de cada fase, seguir orden de IDs salvo los grupos `[P]` y prerrequisitos
indicados. El diagrama ordena trabajo de implementación, no exige ejecutar tests
fallidos de aceptación durante toda la fase sin completar su API mínima.

US1, US3 y US2 son verificables por separado con fixtures después de la base.
El orden elegido evita cambios simultáneos de los mismos propietarios. US3 puede
probar privacidad/gating con fixtures antes de US1, pero su auditoría de llamadas
reales se ejecuta tras US1 y se amplía tras US2. US2 amplía eventos de US1 en archivos
compartidos; no se propone implementarlas simultáneamente. T037 puede quedar pendiente
por hardware sin impedir documentar el estado real mediante T038; no cerrar la
funcionalidad como físicamente validada en ese caso.

## Ejemplos de paralelismo por historia

- US1: T008, T009 y T010 usan archivos de prueba distintos tras T007 y comparten
  únicamente fixtures ya terminados. Instrumentación T011–T018 secuencial.
- US3: T020 y T021 pueden redactarse simultáneamente tras T019. T024 puede avanzar
  junto a T022 porque escribe contrato/guía y T022 código. Completar ambas antes
  de T023, que también escribe quickstart.md; después ejecutar T025.
- US2: T026, T027 y T028 usan pruebas de transporte, recuperación y almacenamiento
  distintas tras T025. Instrumentación T029–T033 secuencial por propietarios compartidos.

No se ejecutarán concurrentemente comandos Gradle que compartan salidas ni varias
tareas que escriban quickstart.md. `[P]` no autoriza omitir prerrequisitos o duplicar fixtures.

## Estrategia de implementación

Primer incremento: base y US1, con privacidad y barrera release incluidas en la base.
Demuestra fases reales y espera sin requerir recuperación detallada. Antes de darlo
por revisado para uso, completar la aceptación US3. Segundo incremento: US2 y revisión
transversal. No incluye despliegue automático, publicación remota o nuevas funciones BLE.

Pruebas de regresión preservan la implementación vigente; no reimplementar búsqueda,
J-PAKE, almacenamiento o parser para adaptarlos al diagnóstico. Fases aún inexistentes
del protocolo no generan tareas de nueva funcionalidad en esta lista.

## Trazabilidad y resumen

| Requisito | Tareas principales |
| --- | --- |
| FR-001 | T005, T024, T037 |
| FR-002 | T003–T012, T014, T017, T027/T028 |
| FR-003 | T008, T011, T017 |
| FR-004 | T009, T013, T037 |
| FR-005 | T010, T014, T026, T029/T030 |
| FR-006 | T010, T015/T016 |
| FR-007 | T017, T028, T032 |
| FR-008 | T010, T018, T033 |
| FR-009 | T027, T031 |
| FR-010 | T008, T011/T012, T026/T027, T029–T034 |
| FR-011 | T009, T013, T026, T029/T030 |
| FR-012/013 | T003–T007, T020–T025, T034/T035 |
| FR-014 | T006, T009, T019, T026–T028, T034/T036 |

SC-001: T008/T010/T019/T037; SC-002: T008/T026–T034/T037;
SC-003: T009/T013/T037; SC-004: T008/T025/T027/T028/T034;
SC-005: T020–T025/T034–T037; SC-006: T006/T009/T019/T026–T028/T034/T036.

38 tareas: preparación 2, base 5, US1 12, US3 6, US2 9, transversal 4.
Formato: casillas abiertas, IDs únicos y consecutivos, rutas concretas y etiquetas
de historia solo en fases de historia. Hooks before_tasks/after_tasks ausentes porque
`.specify/extensions.yml` no existe al generar. Ninguna implementación o validación
física se marca completada durante esta generación documental.

## Estado de ejecución — 2026-11-03

37/38 tareas completadas. T037 queda abierta: ADB no detecta dispositivos autorizados.
Última verificación: 281 pruebas debug y 276 release, sin fallos/errores; ambos
ensamblados y lintVitalRelease correctos. Evidencia y comandos en quickstart.md.
No se modificaron las checklists de calidad ni se publicaron cambios remotos.

## Ampliación autorizada: evidencia de autenticación

- [X] T039 Precisar el contrato evidence/expectedChannel/receivedChannel en `specs/008-logcat-diagnostics/auth-failure-evidence.md` y `specs/008-logcat-diagnostics/contracts/logcat-events.md`.
- [X] T040 Añadir pruebas de rechazos y privacidad en `app/src/test/java/com/example/wearg7/protocol/AuthenticationFailureDiagnosticTest.kt` y ampliar la allowlist en `app/src/test/java/com/example/wearg7/logging/DiagnosticPrivacyTest.kt`.
- [X] T041 Implementar campos tipados y snapshot del primer rechazo en `app/src/main/java/com/example/wearg7/logging/DiagnosticEvent.kt`, `app/src/main/java/com/example/wearg7/logging/TraceContext.kt`, `app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt` y `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`; emitir fuera de cerrojos, sin paquetes, UUID o cambios de protocolo.
- [X] T042 Ejecutar pruebas y ensamblados debug/release y registrar evidencia y límites en `specs/008-logcat-diagnostics/quickstart.md`.

Ampliación completada: 284 pruebas debug y 279 release, sin fallos ni errores;
ambos APK y lintVitalRelease correctos. Total actualizado: 41/42 tareas; T037
continúa pendiente y no se atribuye causa al rechazo real hasta obtener nueva captura.

## Corrección autorizada: controles durante las rondas

- [X] T043 Definir alcance, plan y evidencia pública en `specs/008-logcat-diagnostics/round-control.md`.
- [X] T044 Crear regresiones del codec, inbox y motor en `app/src/test/java/com/example/wearg7/protocol/RoundControlTest.kt`.
- [X] T045 Implementar `app/src/main/java/com/example/wearg7/protocol/RoundControl.kt` e integrarlo en `app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt` y `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt` sin cambiar confianza, ventanas o plazos.
- [X] T046 Ampliar eventos tipados de control en `app/src/main/java/com/example/wearg7/logging/DiagnosticEvent.kt`, `app/src/main/java/com/example/wearg7/logging/TraceContext.kt` y contrato/modelo/prueba de privacidad correspondientes bajo `specs/008-logcat-diagnostics/` y `app/src/test/java/com/example/wearg7/logging/DiagnosticPrivacyTest.kt`.
- [X] T047 Ejecutar suites y ensamblados de ambas variantes; registrar resultados y limitación física en `specs/008-logcat-diagnostics/quickstart.md`.

Corrección completada: 289 pruebas debug y 284 release sin fallos/errores, APK de
ambas variantes comprobados. Total 46/47; T037 continúa pendiente. No se afirma
que el mensaje de la captura real sea ROUND_INFO sin una nueva traza AUTH_CONTROL.

## Corrección autorizada: control corto desconocido

- [X] T048 Documentar referencia pública, reutilización, alcance y plan en `specs/008-logcat-diagnostics/unknown-round-control.md`.
- [X] T049 Añadir regresiones de diferido limitado, timeout, privacidad y motor en `app/src/test/java/com/example/wearg7/protocol/RoundControlTest.kt`.
- [X] T050 Implementar deferred/opcode corto y enrutamiento pendiente en `app/src/main/java/com/example/wearg7/protocol/RoundControl.kt` y `app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt`.
- [X] T051 Actualizar contrato, modelo y límites en `specs/008-logcat-diagnostics/contracts/logcat-events.md`, `specs/008-logcat-diagnostics/data-model.md` y `specs/008-logcat-diagnostics/plan.md`.
- [X] T052 Ejecutar suites y ensamblados debug/release y registrar resultados en `specs/008-logcat-diagnostics/quickstart.md`.


Estado actualizado: 51/52 tareas completadas; T037 sigue pendiente para el recorrido físico completo. 293 pruebas debug y 288 release sin fallos/errores; ambos APK y lintVitalRelease correctos. Respuesta concreta pendiente de identificar con el nuevo opcode.

- [X] T053 Distinguir las cuatro causas de lectura inválida en app/src/main/java/com/example/wearg7/glucose/GlucoseAdmissionPolicy.kt y comprobar categoría y deduplicación en app/src/test/java/com/example/wearg7/glucose/GlucoseAdmissionPolicyTest.kt.

T053 verificada con la suite JVM y la compilación debug. Pendiente reproducir el rechazo con la nueva APK en el reloj.

- [X] T054 Clasificar la ausencia de glucosa actual en app/src/main/java/com/example/wearg7/glucose/GlucoseAdmissionPolicy.kt y verificar el evento de diagnóstico con datos sintéticos en app/src/test/java/com/example/wearg7/glucose/GlucoseAdmissionPolicyTest.kt.

T054 verificada con 370 pruebas unitarias, repetición de la prueba de formato y compilación debug. Pendiente observar el nuevo motivo en un reloj con sensor real.
