# Tareas: NEXT-03 — Primera lectura de glucosa real del G7

**Entrada**: documentos de specs/005-first-glucose/; petición «recibir y mostrar la primera lectura de glucosa real del G7».
**Prerequisitos**: spec.md, plan.md, research.md, data-model.md, contracts/first-glucose.md, contracts/session-and-ui.md y quickstart.md.
**Organización**: preparación, fundamentos, US1(P1), US2(P1), US3(P2) y cierre transversal. Todas las rutas son relativas a la raíz D:/src/WearG7.
**Pruebas**: requeridas por los escenarios de la especificación, el plan y el principio IV de la constitución. Escribir las regresiones antes del cambio correspondiente y registrar su fallo reproducido cuando sea aplicable; no afirmar TDD completo sin evidencia.

## Formato y ejecución

Cada tarea tiene checkbox, ID secuencial, etiqueta de historia cuando corresponde y rutas concretas. [P] indica trabajo en archivos independientes dentro del bloque, una vez satisfechos sus prerrequisitos. No autoriza escrituras concurrentes sobre archivos compartidos ni ejecuciones Gradle simultáneas. Las tareas no marcadas se ejecutan secuencialmente salvo las excepciones expresas de validación manual diferida.

No recrear proyecto, dependencias, cifrado ni autenticación existente. No hacer commit, configurar remoto o publicar. Usar solo datos sintéticos; ampliar el perfil del protocolo exige evidencia y revisión documental previa.

## Fase 1 — Preparación

**Objetivo**: fijar base y trazabilidad sin tratar lo existente como trabajo nuevo.

- [X] T001 Revisar estado Git, código/pruebas relevantes y versiones en app/build.gradle.kts y gradle/wrapper/gradle-wrapper.properties; crear specs/005-first-glucose/validation.md con base observada, diferencias solicitadas y secciones separadas JVM/visual/física, inicialmente no ejecutadas.
- [X] T002 Confirmar el perfil NEXT-03/1 y decisiones D1..D6 en specs/005-first-glucose/research.md y specs/005-first-glucose/contracts/first-glucose.md frente al código actual; registrar discrepancias en specs/005-first-glucose/validation.md sin inventar semántica de status, CRC ni variantes de longitud; conservar las restricciones locales aprobadas.

## Fase 2 — Fundamentos que bloquean las historias

**Objetivo**: disponer de entidades compartidas, tiempo, terminales y entrada continua sin alterar garantías NEXT-02.

- [X] T003 Crear fixtures sintéticos independientes del parser en app/src/test/java/com/example/wearg7/support/FirstGlucoseFixtures.kt y pruebas de constructor en app/src/test/java/com/example/wearg7/support/FirstGlucoseFixturesTest.kt; permitir fijar todos los campos por offsets del contrato, con defaults status0/state06 y reloj inyectable, sin usar el parser como oráculo.
- [X] T004 Escribir regresiones de presupuesto terminado, límite120000ms, terminal único y router por fases en app/src/test/java/com/example/wearg7/protocol/FirstGlucoseAttemptTest.kt y app/src/test/java/com/example/wearg7/protocol/SessionNotificationRouterTest.kt; incluir cero huecos de suscripción, orden04/05, mensajes durante publicación, payload excesivo y overflow con consumidor lento.
- [X] T005 Definir entidades en app/src/main/java/com/example/wearg7/glucose/RawEgv.kt, app/src/main/java/com/example/wearg7/glucose/GlucoseReading.kt y app/src/main/java/com/example/wearg7/ui/FirstGlucosePresentation.kt: RawEgv «Solo mensaje de control completo admitido; no confundir decodificación estructural con validez»; lectura con attemptId, valor/unidad, medición/recepción, receivedElapsedMs, ageAtReceptionMs, trendRate opcional y orden, «Solo creada por política de admisión; edad no negativa, procedencia de sesión actual, sin predicción; representación textual redactada»; presentación con phase, latestReading opcional, sensorAvailability, freshness y recovery, «Resultado y vigencia separados; éxito no vuelve a espera; error no implica dato cero». No persistir entidades; RawEgv temporal sin registros.
- [X] T006 Implementar reloj inyectable basado en elapsedRealtime y FirstGlucoseAttempt en app/src/main/java/com/example/wearg7/protocol/FirstGlucoseAttempt.kt: generation, sessionToken local opaco, startedElapsedMs, deadlineElapsedMs y terminal; respetar «No contiene nombre/MAC/PIN; deadline=start+120000; now>=deadline vence; terminal único» y terminales Received/TimedOut/Cancelled/Failed, con generación/terminal protegidos por la misma exclusión que decide éxito/cancelación.
- [X] T007 Implementar app/src/main/java/com/example/wearg7/protocol/SessionNotificationRouter.kt e integrar puerto lógico en app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt y app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt: «Una sesión -> un router -> una fase consumidora -> un intento de primera lectura -> como máximo un resultado final» y «Cola de sesión limitada a 32 notificaciones con límite de payload por canal; overflow es fallo terminal, sin cola secundaria ilimitada». Mantener un collect desde antes de prepareAuthentication hasta cierre y ventanas estrictas auth; descartar datos de publicación sin replay hacia lectura; preservar límites existentes por canal criptográfico y rechazar control distinto19 antes de retener payload; no reutilizar PacketAssembler para EGV.
- [X] T008 Ampliar app/src/main/java/com/example/wearg7/bluetooth/ConnectionPorts.kt y app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt para retirar explícitamente AuthenticationAttempt terminado e instalar presupuesto de primera lectura, capturar tiempo civil/monotónico y ordinal al ingresar callback y propagar etapas correctas; operaciones<=min(5000,restante), sin aplicar el timeout auth20s a glucosa. Ejecutar T004 y regresiones existentes de app/src/test/java/com/example/wearg7/bluetooth/GattSessionRaceTest.kt y registrar resultados en specs/005-first-glucose/validation.md.

**Punto de control**: fundamentos y regresiones auth pasan antes de integrar historias. Ninguna recepción real acreditada aún.

## Fase 3 — US1: Ver la primera glucosa real (P1)

**Objetivo**: recorrido completo tras aceptación/guardado, hasta resultado temporal o terminal básico.
**Prueba independiente**: guion sintético completo con la misma sesión y fixtures independientes; la afirmación de lectura real exige además MAN-02 con sensor/reloj y contraste del mensaje de origen.

### Pruebas previas

- [X] T009 [P] [US1] Ampliar app/src/test/java/com/example/wearg7/glucose/G7EgvParserTest.kt y crear app/src/test/java/com/example/wearg7/glucose/GlucoseAdmissionPolicyTest.kt usando T003: longitudes0..18/19/20/38, opcode, segundos, nibble alto frente a info, predicción10bits no expuesta, status0/no0, estados02/06/07/desconocido, glucosa38/39/501/502, trend127 y con signo, tiempo incoherente y sesión ajena; corregir expectativas históricas equivocadas sin eliminar cobertura de decodificación.
- [X] T010 [P] [US1] Añadir pruebas de WRITE|NOTIFY/CCCD y escritura control con respuesta en app/src/test/java/com/example/wearg7/bluetooth/G7ChannelPolicyTest.kt y app/src/test/java/com/example/wearg7/bluetooth/FirstGlucoseGattTest.kt; rechazar fallback a indicate y probar CCCD/escritura fallidos, respuesta durante write, antes de ventana y durante preparación; incluir respuesta en t=100ms con confirmación en t=4000ms: sin éxito previo, presentación<=t=5000ms y edad desde t=100ms; fallo o confirmación al deadline nunca da éxito.
- [X] T011 [P] [US1] Crear app/src/test/java/com/example/wearg7/protocol/FirstGlucoseFlowTest.kt con publicación confirmada -> una preparación/una solicitud, y publicación fallida/pendiente/cancelada/resuelta históricamente -> cero control; verificar mismo propietario, desconexión observada y cero éxito antes de callback de escritura confirmado.

### Implementación e integración

- [X] T012 [US1] Corregir app/src/main/java/com/example/wearg7/glucose/G7EgvParser.kt para RawEgv con longitud exacta19, little endian y campos del contrato: ageSeconds offset10, glucosa12bits/nibble alto offset12, estado/trend con signo, sentinel127 y máscara predicción03FF sin exposición. No decodificar mensajes concatenados, truncar variantes20+ ni inventar CRC.
- [X] T013 [US1] Implementar app/src/main/java/com/example/wearg7/glucose/GlucoseAdmissionPolicy.kt con orden procedencia/ventana -> estructura -> status/state -> flags/valor/tiempo -> edad/orden -> terminal; admitir solo status0/state06/nibble0/glucosa39..501 y sensorSeconds>=ageSeconds>=0, conservar opacos info/campo8 y clasificar02 como calentamiento. Mantener la distinción entre restricción local y validación normativa; obtener ValidatedReading solo por esta política.
- [X] T014 [US1] Ampliar app/src/main/java/com/example/wearg7/bluetooth/G7ChannelPolicy.kt, app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt, app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt y app/src/main/java/com/example/wearg7/protocol/G7Commands.kt: comprobar control WRITE0x08|NOTIFY0x10 y CCCD al preparar, confirmar notify0100 y emitir una solicitud4E con respuesta sin alterar requisitos de auth/backfill.
- [X] T015 [US1] Implementar app/src/main/java/com/example/wearg7/protocol/FirstGlucoseReceiver.kt: deadline común preparación/solicitud/espera, ventana abierta justo antes de write con ordinal, máximo un candidato antes de callback, rechazo si write falla o deadline/cancelación gana y Received solo con edad<600s al decidir; ambos callbacks y admisión antes del deadline, presentación<=1s desde max(callback de lectura, callback exitoso de solicitud), sin renovar edad ni espera. Datos durante preparación/publicación nunca acreditan lectura; cerrar recepción tras primer éxito, timeout o error.
- [X] T016 [US1] Integrar receiver/router en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt y estados/errores en app/src/main/java/com/example/wearg7/protocol/G7ConnectionState.kt y app/src/main/java/com/example/wearg7/protocol/ConnectionFailure.kt: verificar Succeeded/generación/job activo, retirar watchdog auth, mantener disconnectWatcher y reserva hasta cerrar GATT; dar precedencia al terminal de lectura en catches; incluir cancelación básica funcional sin esperar US3 y no convertir error/cancelación de lectura en Authenticated.
- [X] T017 [US1] Integrar resultado básico y espera/cancelación en app/src/main/java/com/example/wearg7/ui/GlucoseScreen.kt, app/src/main/java/com/example/wearg7/ui/G7App.kt, app/src/main/java/com/example/wearg7/ui/G7UiState.kt y app/src/main/java/com/example/wearg7/MainViewModel.kt; mostrar mg/dL, edad desde medición, tendencia opcional o ausencia y «Recepción finalizada», sin predicciones. Respetar retención temporal y salida, sin ocultar Cancelar por StorageStatus.Active; ejecutar T009..T011 y registrar cobertura local en specs/005-first-glucose/validation.md.
- [ ] T018 [US1] Ejecutar MAN-02 de specs/005-first-glucose/quickstart.md con reloj/sensor y medio de contraste temporal sin registros personales; registrar coincidencia, tiempos y condiciones en specs/005-first-glucose/validation.md. Realizar después de T036 para ensayar artefacto integrado; sin hardware/medio de contraste o si NEXT-02 no autentica, dejar pendiente/bloqueada, nunca aprobar SC-001 con fixtures.

**Punto de control**: T009..T017 entregan el recorrido básico local; T018 acredita la parte real por separado y no bloquea trabajo independiente en las otras historias.

## Fase 4 — US2: Entender la vigencia (P1)

**Objetivo**: envejecimiento correcto, candidato antiguo y avisos de disponibilidad sin número inventado.
**Prueba independiente**: lecturas/estados sintéticos y reloj controlado, sin autenticación real. Integración sobre la base de US1.

### Pruebas previas

- [X] T019 [P] [US2] Crear app/src/test/java/com/example/wearg7/glucose/ReadingFreshnessTest.kt para «ageAtReceptionMs=ageSeconds*1000; estimatedMeasurement=receivedAt-ageSeconds. ageNow=ageAtReceptionMs+(elapsedNow-receivedElapsedMs)» y «Vigencia: ageNow<600000 actual; igualdad desactualizada»; probar599/600/601s, envejecimiento en cola, salto civil, regresión monotónica y edad no fiable sin éxito.
- [X] T020 [P] [US2] Crear app/src/test/java/com/example/wearg7/ui/FirstGlucosePresentationTest.kt con lectura actual/antigua, tick sin notificación, tendencia desconocida, calentamiento y estado no interpretable; no suponer estabilidad ni presentar candidato anterior como valor del aviso nuevo.

### Implementación e integración

- [X] T021 [US2] Implementar app/src/main/java/com/example/wearg7/glucose/ReadingFreshness.kt con reglas de T019 y reloj inyectado, usando timestamp de callback y minutos completos; no recalcular la edad desde hora civil ni desde consumo de cola. Regresión monotónica/imposibilidad de estimar edad produce vigencia desconocida y no éxito.
- [X] T022 [US2] Completar política de orden en app/src/main/java/com/example/wearg7/glucose/GlucoseAdmissionPolicy.kt y ampliar app/src/test/java/com/example/wearg7/glucose/GlucoseAdmissionPolicyTest.kt: «Solo m mayor Y sequence mayor avanzan; igualdad de ambos es duplicado; ambos no mayores con alguno menor son antiguos; signos opuestos o solo un componente mayor con el otro igual son contradicción no interpretable», con m=sensorSeconds-ageSeconds, según la tabla exhaustiva de contracts/first-glucose.md; probar las nueve combinaciones menor/igual/mayor, primera referencia, wrap65535->0 y reset, sin actualizar referencia tras descartar y «Retener solo el candidato válido más reciente durante espera; nunca sustituir por uno anterior ni resetear su receivedElapsedMs por duplicado»; conflictos temporales y tiempo fuera de dominio no interpretables.
- [X] T023 [US2] Completar candidatos antiguos/avisos sin lectura en app/src/main/java/com/example/wearg7/protocol/FirstGlucoseReceiver.kt y app/src/main/java/com/example/wearg7/ui/FirstGlucosePresentation.kt; mantener espera sin renovar plazo, no declarar éxito por dato antiguo y separar medición previa de estado recién recibido.
- [X] T024 [US2] Añadir tick<=1s limitado a pantalla visible en app/src/main/java/com/example/wearg7/MainViewModel.kt y presentar edad/«Lectura desactualizada»/vigencia desconocida en app/src/main/java/com/example/wearg7/ui/GlucoseScreen.kt y app/src/main/java/com/example/wearg7/ui/G7UiState.kt; el resultado envejece con GATT cerrado, sin reabrir recepción; detener tick al abandonar y descartar lectura.
- [X] T025 [US2] Ejecutar T019/T020/T022 y el escenario de candidato antiguo seguido de actual en app/src/test/java/com/example/wearg7/protocol/FirstGlucoseFlowTest.kt; registrar en specs/005-first-glucose/validation.md fronteras, cero rejuvenecimiento y latencia lógica, distinguiéndola de medición física de SC-003.

## Fase 5 — US3: Terminar una espera sin lectura (P2)

**Objetivo**: comprobar y completar recuperaciones, cancelación/reintento y limpieza bajo carreras reales del ciclo de vida.
**Prueba independiente**: silencio, pérdida de conexión/permisos, stop y cancelación con plataforma simulada y contadores de recursos, sin sensor real.

### Pruebas previas

- [X] T026 [P] [US3] Crear app/src/test/java/com/example/wearg7/protocol/FirstGlucoseRecoveryTest.kt para deadline119999/120000ms desde antes de CCCD, preparación lenta, mensajes inválidos/antiguos sin renovación, cancelación simultánea y desconexión/permisos después de auth Succeeded; exigir terminal de lectura sin reemplazo por Authenticated.
- [X] T027 [P] [US3] Crear app/src/test/java/com/example/wearg7/FirstGlucoseLifecycleTest.kt usando plataforma sintética y propietarios reales del código: stop/onCleared/recreación, dos ViewModels, diez ciclos de éxito/cancelación/timeout, reserva hasta cierre, cero receptor/pendiente residual y datos descartados entre intentos.
- [X] T028 [P] [US3] Crear app/src/test/java/com/example/wearg7/ui/FirstGlucoseRecoveryUiTest.kt para mensajes/acciones de timeout, desconexión, permisos, cancelación y reintento manual; preservar recuperación de almacenamiento incierto e impedir que confirmación histórica abra lectura.

### Implementación e integración

- [X] T029 [US3] Completar errores/terminales de recepción y limpieza en app/src/main/java/com/example/wearg7/protocol/FirstGlucoseReceiver.kt, app/src/main/java/com/example/wearg7/protocol/FirstGlucoseAttempt.kt y app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt con evidencia de T026: cancelar preparación/espera sin esperar sensor, cerrar sesión/router/watchdogs una vez antes de release, terminal inmutable y sin pérdida del hecho de recepción tras cierre local.
- [X] T030 [US3] Completar stop/cancel/onCleared y reinicio manual en app/src/main/java/com/example/wearg7/MainViewModel.kt y app/src/main/java/com/example/wearg7/MainActivity.kt: «Al iniciar otro intento se limpia presentación previa. Al abandonar pantalla o destruir proceso se descarta lectura. onStop cancela un intento activo; al volver no se reanuda automáticamente»; no SavedStateHandle ni Job de recepción de proceso, preservar worker de publicación NEXT-02.
- [X] T031 [US3] Completar acciones «Reintentar»/«Volver», explicaciones y estados sin lectura en app/src/main/java/com/example/wearg7/ui/GlucoseScreen.kt y app/src/main/java/com/example/wearg7/ui/G7UiState.kt; reintento usa el recorrido previo de conexión/auth, sin bucle ni reutilizar dato anterior como nuevo, salida reflejada<=1s y recuperación por permisos según causa.
- [X] T032 [US3] Extender app/src/test/java/com/example/wearg7/AuthenticationLifecycleTest.kt y app/src/test/java/com/example/wearg7/protocol/ConnectionAdmissionTest.kt para guardado incierto con resolución tardía -> cero comandos control y exclusión de segunda máquina durante recepción antes de buscar/GATT; conservar cobertura previa y ejecutar tras T029..T031.
- [X] T033 [US3] Ejecutar T026..T028/T032 y diez ciclos de SC-006 en app/src/test/java/com/example/wearg7/FirstGlucoseLifecycleTest.kt; registrar contadores de sesión, recepción, pendientes y reserva en specs/005-first-glucose/validation.md, sin presentar integración JVM como BLE físico.
- [ ] T034 [US3] Ejecutar MAN-03 de specs/005-first-glucose/quickstart.md después de T036 en rutas físicamente alcanzables; registrar tiempos/resultado en specs/005-first-glucose/validation.md sin alterar sensor ni forzar estados. Dejar pendientes los ensayos no ejecutables y mantener cobertura sintética diferenciada.

## Fase 6 — Revisión transversal y cierre

- [X] T035 Revisar cambios de app/src/main/java/com/example/wearg7/glucose/GlucoseReading.kt, app/src/main/java/com/example/wearg7/glucose/RawEgv.kt, app/src/main/java/com/example/wearg7/ui/FirstGlucosePresentation.kt y app/src/main/java/com/example/wearg7/logging/G7Logger.kt: toString redactado y ausencia de glucosa/payload en logs, persistencia/exportación o predicción; registrar revisión FR-013 en specs/005-first-glucose/validation.md sin refactorizar logging ajeno al alcance.
- [X] T036 Ejecutar .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain y git diff --check desde raíz, comprobar XML de app/build/test-results/testDebugUnitTest y registrar resultados/recuento real/artefacto en specs/005-first-glucose/validation.md; no reutilizar el recuento178 como ejecución actual. Si hay fallo corregir la tarea correspondiente y repetir solo checks afectados antes de cierre.
- [X] T037 Preparar presentación sintética aislada para MAN-01 de specs/005-first-glucose/quickstart.md en app/src/debug/java/com/example/wearg7/FirstGlucosePreviewActivity.kt y app/src/debug/AndroidManifest.xml, sin escaneo ni código de muestra en producción; incluir estados de ambas historias y aislamiento verificable del artefacto release. No usar datos reales en capturas.
- [ ] T038 Ejecutar MAN-01 sobre el artefacto de T037 en reloj/emulador Wear OS redondo192/227dp; comprobar espera/error/actual/antigua/estado sin lectura, controles>=48dp y fuentes predeterminada/aumentada; registrar en specs/005-first-glucose/validation.md y dejar pendiente SC-005 si falta entorno. Tras correcciones visuales repetir compilación/pruebas afectadas y ensayar el artefacto final.
- [X] T039 Completar o verificar observador exclusivamente debug sin persistencia en app/src/debug/java/com/example/wearg7/FirstGlucoseEvidenceObserver.kt para el contraste en memoria de MAN-02 en specs/005-first-glucose/quickstart.md y conforme a specs/005-first-glucose/contracts/evidence.md; añadir app/src/test/java/com/example/wearg7/FirstGlucoseEvidenceObserverTest.kt con oráculo de bytes independiente y mutaciones deliberadas de glucosa, unidad, segundos/minutos, nibble, vigencia y latencia que deben producir FAIL: solo coincidencia PASS/FAIL y tiempos, sin valor/trama/identificadores en salida; no alterar decisiones de producción ni retener lecturas. Ejecutar las nuevas pruebas con .\gradlew.bat :app:testDebugUnitTest --tests com.example.wearg7.FirstGlucoseEvidenceObserverTest y registrar resultado antes del ensayo; comprobar exclusión release con .\gradlew.bat :app:processReleaseMainManifest :app:compileReleaseKotlin y manifiesto/clases; si cambió el APK debug volver a construirlo antes de T018/T034.
- [X] T040 Revisar trazabilidad FR-001..015/SC-001..006 y constitución I..V en specs/005-first-glucose/validation.md y actualizar specs/005-first-glucose/quickstart.md con comandos/resultados reales; separar implementación terminada de validación visual/física pendiente, verificar links/diff y mantener sin marcar T018/T034/T038 cuando falte evidencia. No cerrar el recorrido real por aprobar pruebas locales.

## Dependencias y orden de ejecución

Preparación T001->T002; fundamentos T003->T004->T005->T006->T007->T008. Estos bloquean implementación de historias. Las pruebas se escriben antes del cambio que verifican; si requieren modelos futuros, introducir únicamente el contrato mínimo compilable y demostrar la regresión antes del comportamiento final.

- US1 local: T008 -> (T009 || T010 || T011) -> T012 -> T013 -> T014 -> T015 -> T016 -> T017.
- US2: tras T017, (T019 || T020) -> T021 -> T022 -> T023 -> T024 -> T025. Se prueba independientemente con datos/tiempo sintéticos, pero comparte archivos y no se integra en paralelo con US1.
- US3: tras T025, (T026 || T027 || T028) -> T029 -> T030 -> T031 -> T032 -> T033. Las garantías básicas de timeout/cancelación ya existen en fundamentos/US1; US3 las completa y verifica bajo lifecycle/recuperación.
- Cierre local: T033 -> T035 -> T036 -> T037 -> T038 cuando haya entorno; T039 tras T037 y compilación debug actualizada. La indisponibilidad de T038 no bloquea T039.
- T018 se difiere hasta T036 y T039, con artefacto debug actualizado; T034 después de T018 cuando el recorrido real sea alcanzable. Un bloqueo físico no impide T040 ni trabajo documental independiente, pero esas tareas no se marcan completadas.
- T040 tras revisión de todos los resultados disponibles y registro explícito de pendientes. Los puntos de control no autorizan detener el encargo de implementación si queda trabajo independiente ejecutable.

Grafo compacto: Preparación -> Fundamentos -> US1 local -> US2 -> US3 local -> Revisión/compilación -> pruebas visuales y físicas disponibles -> informe con límites. Las tareas manuales diferidas no son prerrequisito para implementar historias posteriores.

## Ejemplos de paralelismo por historia

- US1, tras T008: T009(parser/admisión), T010(GATT) y T011(flujo) escriben archivos distintos; integrarlos antes de T012. No ejecutar sus builds al mismo tiempo.
- US2, tras T017: T019(reloj) y T020(presentación) pueden redactarse simultáneamente; T021..T024 son secuenciales por dependencias y archivos compartidos.
- US3, tras T025: T026(recovery del protocolo), T027(lifecycle) y T028(UI) pueden redactarse en paralelo; T029..T032 se integran secuencialmente.

[P] es una oportunidad de organización, no una instrucción para crear agentes. No paralelizar escrituras de validation.md, G7StateMachine, GattSession, GlucoseScreen ni suites Gradle.

## Estrategia incremental y MVP

1. Completar fundamentos preservando NEXT-01/02 y sin anunciar nueva interoperabilidad.
2. MVP de demostración: US1 local T009..T017 más bases de vigencia/cancelación ya exigidas; acredita flujo sintético, no primera lectura real. Primera lectura real requiere T018 con su evidencia.
3. Completar US2 y US3 antes de entregar toda la feature: ambas tienen pruebas independientes y añaden vigencia y recuperación sin ampliar a monitorización continua.
4. Ejecutar cierre y ensayos disponibles. Entregar estado preciso aunque falte hardware; no declarar la funcionalidad real cerrada si SC-001 no está acreditado.

## Cobertura de requisitos

| Requisitos | Tareas principales |
| --- | --- |
| FR-001/002 | T007/T008/T011/T014..T018/T032 |
| FR-003/005 | T009/T012/T013/T017/T020/T023/T024/T031 |
| FR-004/006/009 | T003/T009/T012/T013/T019/T021/T022/T025 |
| FR-007/008 | T006/T015/T019..T025/T026/T029 |
| FR-010/011/012 | T006/T016/T017/T024/T026..T034 |
| FR-013 | T005/T030/T035/T037/T039 |
| FR-014 | T017/T024/T031/T037/T038 |
| FR-015 | T001/T018/T025/T033/T034/T036/T038..T040 |
| SC-001 | T018/T039 |
| SC-002 | T009..T016/T022/T025 |
| SC-003 | T010/T015/T019..T025/T039 y medición física T018 |
| SC-004 | T026..T034 |
| SC-005 | T037/T038 |
| SC-006 | T027/T033 |

## Resumen de generación

40 tareas: preparación2, fundamentos6, US1 diez, US2 siete, US3 nueve y cierre6. Ocho tareas [P] en tres grupos de pruebas independientes. Estado de ejecución 2026-11-02: 37/40 tareas completadas. T018/T034/T038 permanecen pendientes por ausencia de reloj/sensor y AVD redondo. Ver resultados y límites en validation.md. El análisis documental previo fue ejecutado; no sustituye los ensayos físicos.

## Presentación de BAJO

- [X] T041 Validar la clasificación y las transiciones con datos sintéticos en app/src/test/java/com/example/wearg7/glucose/GlucoseAdmissionPolicyTest.kt y app/src/test/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinatorTest.kt. Verificar con la suite JVM y compilar la APK debug.

Resultado: 372 pruebas unitarias sin fallos y APK debug compilada. La coincidencia con LOW en un reloj con sensor físico sigue pendiente.
