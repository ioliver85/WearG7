# Tasks: NEXT-01 — Conexión inicial utilizable y con terminación garantizada

**Input**: Documentos de `specs/003-initial-connection/`.
**Prerequisites**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md), [contrato](contracts/initial-connection.md) y [quickstart.md](quickstart.md). Constitución 1.0.0.
**Tests**: Incluidas porque spec.md exige escenarios sintéticos de fallos/limpieza y validación física (SC-004 a SC-007); las regresiones reproducibles son obligatorias según constitución IV. Escribir primero las pruebas de cada historia y comprobar fallo por comportamiento pendiente; no contar errores de compilación como regresión reproducida.
**Organization**: Cuatro historias P1; solo diferencias frente al código actual. Todas las tareas comienzan pendientes. Este documento no acredita implementación ni pruebas ejecutadas.

## Format: `[ID] [P?] [Story] Description`

`[P]` señala tareas en archivos distintos que pueden realizarse juntas después de completar sus prerrequisitos. No autoriza trabajo simultáneo sobre el mismo archivo ni implica lanzar agentes. `[US1]` a `[US4]` corresponden a las historias de spec.md.

## Path Conventions

Rutas relativas a `D:/src/WearG7`. Producción en `app/src/main/java/com/example/wearg7/`; pruebas en `app/src/test/java/com/example/wearg7/`. Archivos nuevos propuestos se indican como «crear»; no crear de nuevo clases existentes ni actualizar dependencias, UUID o arquitectura.

## Phase 1: Setup — Preparación sobre el proyecto existente

**Purpose**: Preparar evidencia sin scaffolding ni reinicialización del proyecto; los dobles se crean después de los tipos y puertos en fundamentos.

- [X] T001 Revisar diff y comportamiento de `app/src/main/java/com/example/wearg7/MainViewModel.kt`, `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt` y `app/build.gradle.kts`; crear `specs/003-initial-connection/validation.md` con base observada, versiones y matriz AUTO-01 a AUTO-10/MAN-01 a MAN-06 de quickstart.md, inicialmente PENDIENTE, sin datos personales ni afirmar pruebas superadas.

## Phase 2: Foundational — Prerrequisitos comunes

**Purpose**: Fijar contratos internos y propiedad de recursos antes de integrar historias.

- [X] T002 Ampliar `app/src/main/java/com/example/wearg7/protocol/G7ConnectionState.kt` y crear `app/src/main/java/com/example/wearg7/protocol/ConnectionFailure.kt` con etapas, categorías, recuperación, InitialOutcome y AttemptCompletion del modelo; respetar «Mensaje se deriva de tipos, nunca se analiza texto ni se muestra excepción cruda», «Se fija una sola vez por intento. AuthenticationStarted es hito; el Job y la sesión pueden seguir vivos» y «Resultado final del Job, separado del hito inicial; LocalKeyReady no afirma aceptación remota»; mantener estados criptográficos existentes y compatibilidad de compilación de sus consumidores.
- [X] T003 Crear `app/src/main/java/com/example/wearg7/bluetooth/SensorCandidate.kt` con ScanOutcome del modelo: «Servicio anunciado esperado, deduplicación por clave solo durante ventana; ni nombre ni RSSI ni PIN prueban identidad. Borrar al terminar» y «Ventana máxima 12 s; dos claves distintas bastan para Ambiguous»; mantener handle Android tras frontera interna sin exponer dirección a UI/logs.
- [X] T004 Crear puertos internos mínimos en `app/src/main/java/com/example/wearg7/bluetooth/ConnectionPorts.kt` y un puerto de escritura en `app/src/main/java/com/example/wearg7/storage/CredentialWriter.kt`; adaptar constructores/fábrica de `app/src/main/java/com/example/wearg7/MainViewModel.kt`, scanner, cliente y `app/src/main/java/com/example/wearg7/storage/CredentialStore.kt` para inyectar búsqueda, sesión, dispatcher y escritura manteniendo transporte, cifrado y comportamiento; fijar las firmas antes de crear `app/src/test/java/com/example/wearg7/support/ConnectionFakes.kt`, sin framework DI ni capa genérica.
- [X] T005 Crear núcleo Kotlin de sesión en `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt` y fachada estrecha en `app/src/main/java/com/example/wearg7/bluetooth/GattPlatform.kt`: «Connecting/Discovering/Ready/Closed. Closed irreversible. Poseer GATT desde adquisición y cerrar incluso antes de Ready»; implementar transición terminal atómica, extracción única de pendientes, retirada de timers, señal terminal y disconnect best effort con close en finally fuera del bloqueo, sin esperar callback remoto.
- [X] T006 Crear política inyectable y presupuesto monotónico en `app/src/main/java/com/example/wearg7/protocol/ConnectionTimeouts.kt`: producción 12 s búsqueda, 15 s enlace, 10 s servicios, 5 s escritura/CCCD, 20 s recepción y 60 s inicial; cada espera usa mínimo entre límite y remanente, no reinicia plazo y traduce su propio timeout con etapa; mantener cancelación externa diferenciada.
- [X] T007 Crear dobles sintéticos reutilizables y reloj/dispatcher de prueba en `app/src/test/java/com/example/wearg7/support/ConnectionFakes.kt`: anuncios individuales/lotes, callbacks inyectables, rechazo inmediato y contadores de scan, GATT, pendientes, temporizadores y guardados; usar JUnit/coroutines-test ya instalados, sin biblioteca nueva ni valores vacíos del SDK como evidencia de cierre.

**Checkpoint**: Puertos, tipos y propiedad de sesión definidos y compilables; dobles pueden observar recursos reales de la fachada simulada. T005 no se considera validado hasta pruebas de US3/US4.

## Phase 3: User Story 1 — Introducir y corregir el código (P1)

**Goal**: Entrada táctil utilizable, validación y una única acción de conexión.
**Independent Test**: Código sintético con cero inicial, edición/borrado y cierre de teclado en reloj; política y admisión de intentos sin sensor mediante dobles. Cubre FR-001/002/013 y AUTO-01/08.

### Tests for User Story 1

- [X] T008 [P] [US1] Crear `app/src/test/java/com/example/wearg7/ui/PairingCodeTest.kt` con vacío, 3/4/5 caracteres, letras, cifras no ASCII, ceros iniciales y borrado; verificar que solo cuatro cifras ASCII habilitan búsqueda y que editar no convierte el código a entero.
- [X] T009 [P] [US1] Crear `app/src/test/java/com/example/wearg7/protocol/ConnectionAdmissionTest.kt` con inicio por pulsación repetida, Job todavía en limpieza, captura inmutable del código y reintento explícito; afirmar un solo scanner/Job y ninguna cola usando ConnectionFakes.

### Implementation for User Story 1

- [X] T010 [US1] Crear validación compartida en `app/src/main/java/com/example/wearg7/ui/PairingCode.kt` y aplicarla en `app/src/main/java/com/example/wearg7/MainViewModel.kt` y `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`: «Edición admite vacío a cuatro cifras ASCII; conectar exige cuatro. Conservar ceros; no persistir ni registrar. Capturar copia por intento»; no iniciar búsqueda con entrada inválida.
- [X] T011 [US1] Sustituir admisión encolada por Job único/generación en `app/src/main/java/com/example/wearg7/MainViewModel.kt` y eliminar la cola del Mutex de `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`; representar ConnectionAttempt con id, etapa, reloj, plazo e hito conforme a «Solo uno; plazo inicial 60 s; id no identifica sensor. No sobreviven proceso ni se serializan»; registrar Job antes de ejecutar y rechazar pulsaciones hasta finalizar limpieza.
- [X] T012 [US1] Corregir `app/src/main/java/com/example/wearg7/ui/PairingScreen.kt`: sustituir editor transparente de 1 dp por BasicTextField visible con etiqueta accesible, teclado numérico, área táctil mínima de 48 dp, selección/borrado y cierre de teclado; hacer contenido desplazable en reloj redondo y mostrar «Conectar sensor» sin bloquear el acceso a resolución de permisos.
- [X] T013 [US1] Añadir ruta «Editar código» tras error y reintento con entrada capturada vigente en `app/src/main/java/com/example/wearg7/ui/G7App.kt`, `app/src/main/java/com/example/wearg7/ui/ConnectionScreen.kt` y `app/src/main/java/com/example/wearg7/ui/G7UiState.kt`; conectar callbacks al ViewModel, sin reintento automático ni borrar credenciales existentes.

**Checkpoint**: T008/T009 pasan; MAN-01 se puede ejecutar sin sensor. US1 demuestra entrada y admisión, no la finalización de NEXT-01.

## Phase 4: User Story 2 — Resolver permisos y Bluetooth (P1)

**Goal**: Prerrequisitos recuperables con acciones correctas y retorno seguro.
**Independent Test**: Matriz de permisos API30/API31+, disponibilidad y regreso desde ajustes sin sensor; sin llamadas BLE cuando falta un prerrequisito. Cubre FR-003/004/008 y AUTO-02.

### Tests for User Story 2

- [X] T014 [P] [US2] Crear `app/src/test/java/com/example/wearg7/protocol/ConnectionPrerequisitesTest.kt` para concesión parcial, primera petición frente a denegación permanente, rationale, adaptador ausente, BLE ausente, apagado y ubicación API30 desactivada; verificar recuperación y reevaluación sin solicitudes repetidas.
- [X] T015 [P] [US2] Crear `app/src/test/java/com/example/wearg7/ui/PermissionRecoveryTest.kt` para intención pendiente de un uso, denegación/abandono, concesión, código que dejó de ser válido y retorno desde ajustes; comprobar espera humana sin spinner ni Job BLE y ninguna conexión automática al volver de ajustes.

### Implementation for User Story 2

- [X] T016 [US2] Crear política de prerrequisitos en `app/src/main/java/com/example/wearg7/protocol/ConnectionPrerequisites.kt` con estado por permiso, solicitudPrevia/rationale y disponibilidad: «Granted/Requestable/SettingsRequired; adapter ausente distinto de apagado. Reevaluar antes de operaciones y al volver»; conservar ubicación en API30 y SCAN/CONNECT en API31+, sin cambios de manifiesto innecesarios.
- [X] T017 [US2] Reemplazar solicitud automática inicial en `app/src/main/java/com/example/wearg7/MainActivity.kt` por ActivityResult contextual, checkSelfPermission del conjunto completo e historial de solicitud/rationale; reevaluar onResume, abrir ajustes de aplicación/Bluetooth/ubicación solo por acción y manejar destinos inexistentes con explicación y salida; no solicitar desde recomposición.
- [X] T018 [US2] Incorporar observación de cambios Bluetooth mientras pantalla activa en `app/src/main/java/com/example/wearg7/MainActivity.kt` y comprobaciones protegidas de disponibilidad/ubicación en `app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt`; retirar observer al salir, manejar SecurityException antes/durante operaciones y terminar por error tipado si desaparece prerrequisito, reutilizando cierre de sesión.
- [X] T019 [US2] Mapear bloqueos a acciones tipadas en `app/src/main/java/com/example/wearg7/ui/G7UiState.kt`, `app/src/main/java/com/example/wearg7/ui/G7App.kt` y `app/src/main/java/com/example/wearg7/ui/ConnectionScreen.kt`; quitar inferencia por message.contains, diferenciar apagado/no disponible y mostrar espera humana con abandono en lugar de carga.
- [X] T020 [US2] Integrar intención pendiente de una sola concesión y validación previa a cada intento en `app/src/main/java/com/example/wearg7/MainViewModel.kt`; denegar/abandonar elimina intención, volver de ajustes solo actualiza estado, y presupuesto/recursos arrancan después de resolver prerrequisitos; no revivir intentos ni sobrescribir error de sesión por una reevaluación tardía.

**Checkpoint**: T014/T015 pasan y MAN-02 es ejecutable; permisos y Bluetooth se prueban independientemente del sensor.

## Phase 5: User Story 3 — Llegar a autenticación o error acotado (P1)

**Goal**: Selección conservadora, progreso real y límites de toda comunicación.
**Independent Test**: Dobles de anuncios/callbacks prueban candidato, etapas y plazos; reloj/sensor aporta evidencia separada hasta hito o error. Cubre FR-005/006/007/009/010/014/015 y AUTO-03/04/05/09.

### Tests for User Story 3

- [X] T021 [P] [US3] Crear `app/src/test/java/com/example/wearg7/bluetooth/CandidateSelectionTest.kt` con cero/un candidato, duplicados, dos distintos, anuncios ajenos y lotes; avanzar ventana de 12 s, verificar ambigüedad temprana y stopScan en fallo/cancelación sin inferir identidad por PIN/nombre/RSSI.
- [X] T022 [P] [US3] Crear `app/src/test/java/com/example/wearg7/bluetooth/GattSessionTest.kt` usando fachada simulada y contadores para enlace 15 s, discovery 10 s, escrituras/CCCD 5 s, inicio rechazado/excepción, GATT nulo y capacidades ausentes; comprobar cierre/pendientes/timers, no solo resultado de conector.
- [X] T023 [P] [US3] Crear `app/src/test/java/com/example/wearg7/protocol/ConnectionAttemptTest.kt` con tiempo virtual para remanente global de 60 s, etapas reales y adquisición cancelada; simular retrasos de conectores para agotar presupuesto aun con límites individuales; afirmar hito solo al entrar al motor preparado; probar retraso después de ambas suscripciones pero antes de StartingJPake, vencimiento/cancelación simultáneos al hito y plazo ya agotado al procesarlo. Comprobar un solo resultado inicial, cierre si vence antes y continuidad de rondas con escrituras de 5 s y recepción de 20 s tras aceptar el hito.

### Implementation for User Story 3

- [X] T024 [US3] Cambiar findSensor/scanResults en `app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt` para ventana completa de 12 s, agrupación por clave efímera, callback individual/lote y salida NotFound/Unique/Ambiguous; conservar filtro UUID y asegurar limpieza incluso en startScan/stopScan fallido o excepción de permisos, sin alterar causa original.
- [X] T025 [US3] Integrar sesión/fachada en `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt` con adquisición desde connectGatt, callback adelantado, entrega cancelable con limpieza del recurso, progreso real Connecting/Discovering y límites 15/10 s; cerrar al vencimiento que actualmente solo devuelve error y mantener validación del conjunto UUID existente.
- [X] T026 [US3] Serializar escrituras/CCCD en `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt` y `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt` conforme a «Un solo pendiente entre escritura y CCCD. Retirar atómicamente antes de completar; no conservar tras cierre»; comprobar GATT/tipo/UUID/descriptor, propiedades escribibles/notificables y CCCD, timeout 5 s e invalidación completa tras fallo; mantener tipo de escritura y preferencia indicación actuales, sin redefinir tramas.
- [X] T027 [US3] Acotar preparación completa en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt` con supervisor global monotónico de 60 s que sigue activo hasta aceptar StartingJPake desde el motor preparado, y recursos propiedad del ámbito exterior; cubrir errores previos a autenticación, preservar etapa al traducir plazos y cerrar en toda salida; preparar ambas suscripciones antes de llamar al motor, sin reiniciar presupuesto ni prolongarlo por publicar un estado.
- [X] T028 [US3] Integrar frontera real de autenticación en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt` y `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`: mantener supervisor de 60 s hasta recibir StartingJPake desde el motor preparado; comprobar plazo y fijar AuthenticationStarted una sola vez bajo la misma exclusión que el vencimiento, priorizando InitialDeadline si el plazo ya venció. Desarmar solo el temporizador inicial tras aceptar el hito, sin cancelar rondas; si vence antes, cancelar intento y liberar recursos. Ejecutar preparación criptográfica previa fuera del hilo de interfaz, comprobar cancelación al integrar resultados y no esperar un cálculo no cooperativo para cerrar sesión; conservar tres rondas, fragmentación, escrituras de 5 s y recepción de 20 s; no completar confirmación remota ni cambiar matemáticas/protocolo.
- [X] T029 [US3] Actualizar `app/src/main/java/com/example/wearg7/ui/G7UiState.kt` y `app/src/test/java/com/example/wearg7/ui/G7UiStateTest.kt` con etapa/causa/recuperación en español, servicios listos como intermedio ocupado y «Clave local guardada; autenticación del sensor no confirmada» sin nombre/dirección ni éxito remoto; comprobar todos los errores tipados y adaptar regresiones previas sin eliminar su cobertura.
- [X] T030 [US3] Sanear eventos afectados en `app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt`, `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt` y `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`, revisando `app/src/main/java/com/example/wearg7/logging/G7Logger.kt`: registrar solo etapa/categoría/estado técnico seguro, sin nombres, direcciones, PIN, claves, paquetes, lecturas ni excepciones crudas potencialmente identificativas; no añadir exportación ni persistencia.

**Checkpoint**: T021/T022/T023 y regresiones de mapeo pasan; hito inicial y error acotado son distinguibles. La limpieza básica ya funciona; US4 verifica carreras y añade control explícito del usuario/lifecycle.

## Phase 6: User Story 4 — Cancelar y recuperar (P1)

**Goal**: Cancelación explícita, desconexión propagada y aislamiento entre intentos.
**Independent Test**: Cancelar cada etapa, desconectar con pendientes y entregar callbacks antiguos; diez ciclos sin recursos residuales ni modificación del siguiente intento. Cubre FR-011/012/013 y AUTO-06/07/08/10.

### Tests for User Story 4

- [X] T031 [P] [US4] Crear `app/src/test/java/com/example/wearg7/bluetooth/GattSessionRaceTest.kt` con callback/cancelación/timeout concurrentes, doble callback/cierre, objetivo distinto, fallo de disconnect y respuesta posterior a timeout; verificar extracción/reanudación única, close aun con fallo y cero pendientes/timers, incluyendo carrera de entrega de recurso antes de reanudación del consumidor.
- [X] T032 [P] [US4] Ampliar `app/src/test/java/com/example/wearg7/protocol/ConnectionAttemptTest.kt` con cancelación en scan/enlace/servicios/preparación/rondas, onStop/destrucción/recreación, eventos de id anterior y diez ciclos consecutivos; comprobar recuperación en máximo 2 s desde señal detectada, sin cola ni guardado por intento cancelado.
- [X] T033 [P] [US4] Ampliar `app/src/test/java/com/example/wearg7/protocol/G7PairingEngineTest.kt` con desconexión durante escritura/recepción y cancelación de rondas; comprobar terminación del consumidor sin esperar timeout de 20 s, distinguir cancelación de error y conservar la regresión sintética válida de tres rondas.

### Implementation for User Story 4

- [X] T034 [US4] Completar señal terminal y protección de carreras en `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt` y `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt`; desconectar tras discovery termina pendientes/receptor y cierre idempotente, cancelar/timeout invalida toda sesión y descarta eventos antiguos, sin depender de isActive seguido de resume ni reutilizar GATT fallido; documentar límite de correlación Android para duplicados arbitrarios del mismo UUID.
- [X] T035 [US4] Añadir cancelación por Job y causa explícita en `app/src/main/java/com/example/wearg7/MainViewModel.kt` y `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`; propagar CancellationException tras finally, resolver error de desconexión separadamente, cancelar motor al recibir señal terminal de sesión y no habilitar otro intento hasta terminar limpieza; proteger cada publicación con id vigente.
- [X] T036 [US4] Conectar onStop y destrucción del propietario a cancelación en `app/src/main/java/com/example/wearg7/MainActivity.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt`; limpiar observadores, no tratar diálogo sin Job BLE como error ni recreación/retorno como orden de reiniciar; mantener operación autónoma y servicio fuera del alcance.
- [X] T037 [US4] Añadir «Cancelar» durante todas las etapas activas en `app/src/main/java/com/example/wearg7/ui/ConnectionScreen.kt`, `app/src/main/java/com/example/wearg7/ui/G7App.kt` y `app/src/main/java/com/example/wearg7/ui/G7UiState.kt`; tras limpieza volver a código editable sin error genérico ni reintento, mantener acciones alcanzables en contenedor desplazable.
- [X] T038 [US4] Proteger guardado final y resultado en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`: verificar cancelación/id vigente antes de escribir por CredentialWriter, separar hito inicial de AttemptCompletion y conservar finalidad/formato de `app/src/main/java/com/example/wearg7/storage/CredentialStore.kt`; no persistir PIN/candidatos ni borrar credenciales previas por fallo inicial.

**Checkpoint**: T031/T032/T033 pasan, todas las esperas terminan y los diez ciclos no dejan actividad acumulada; MAN-06 sigue siendo evidencia física independiente.

## Phase 7: Polish & Cross-Cutting Concerns — Verificación y cierre

**Purpose**: Acreditar el conjunto, sin ampliar NEXT-01.

- [X] T039 Ejecutar `:app:testDebugUnitTest` mediante `D:/src/WearG7/gradlew.bat` según `specs/003-initial-connection/quickstart.md`, incluyendo nuevas pruebas y regresiones existentes de UUID/motor/cripto/parsers; registrar recuento real, fallos y resultado de AUTO-01 a AUTO-10 en `specs/003-initial-connection/validation.md`, sin equiparar éxito JVM a interoperabilidad.
- [X] T040 Ejecutar `:app:assembleDebug` mediante `D:/src/WearG7/gradlew.bat` y registrar resultado/ruta del APK o bloqueo de entorno en `specs/003-initial-connection/validation.md`; comprobar en diff que `app/build.gradle.kts` y `app/src/main/java/com/example/wearg7/bluetooth/G7GattUuids.kt` conservan versiones, conjunto de UUID y arquitectura, sin cambios ajenos.
- [ ] T041 Ejecutar MAN-01/MAN-02 de `specs/003-initial-connection/quickstart.md` en matriz visual de 192/227 dp y permisos API30/API31+ disponibles; registrar en `specs/003-initial-connection/validation.md` edición/ceros, tacto/teclado, legibilidad, concesión/denegación/ajustes y Bluetooth/ubicación, con versiones y condiciones sin datos privados; marcar PENDIENTE/BLOQUEADO lo no ejecutable, no dar tarea por completada sin su evidencia requerida.
- [ ] T042 Ejecutar MAN-03 a MAN-06 de `specs/003-initial-connection/quickstart.md` con reloj y sensor disponibles; registrar en `specs/003-initial-connection/validation.md` candidato, tiempo hasta autenticación o error, revisión de mensajes/logs, cancelación/desconexión y diez ciclos; distinguir error acotado de vía positiva observada, dejar explícita toda validación física pendiente y no afirmar aceptación remota ni glucosa.
- [X] T043 Revisar FR-001 a FR-015, SC-001 a SC-007 y los cinco principios constitucionales contra diff/evidencia; completar trazabilidad, limitaciones y estado real en `specs/003-initial-connection/validation.md`, actualizar solo lo observado de `specs/003-initial-connection/quickstart.md` y checkboxes de `specs/003-initial-connection/tasks.md`; ejecutar git diff --check, no declarar NEXT-01 totalmente validada si falta evidencia física y no crear remoto/publicación.

## Dependencies & Execution Order

### Phase Dependencies

```text
Setup T001
  → Fundamentos T002–T007
  → US1 T008–T013
  → US2 T014–T020
  → US3 T021–T030
  → US4 T031–T038
  → Verificación T039–T043
```

La secuencia de integración es deliberada por los archivos compartidos. Cada historia tiene prueba independiente con dobles; no se afirma independencia física del recorrido positivo respecto de permisos/código. Todos los P1 son necesarios para completar NEXT-01.

- Setup: T001 registra la base. Fundamentos: T002 fija estados y errores; T003 define SensorCandidate/ScanOutcome; T004 fija puertos sobre esos tipos; T005 define sesión/fachada; T006 define política temporal; T007 crea los dobles sobre firmas ya definidas. El checkpoint exige compilación conjunta. No marcar fundamentos como verificados solo por compilar.
- US1: T008/T009 se escriben conjuntamente tras fundamentos; T010 → T011 → T012 → T013. Ejecutar sus regresiones antes del checkpoint.
- US2: T014/T015 pueden escribirse juntas; T016 → T017 → T018 → T019 → T020. T020 usa admisión de T011. Probar cancelación del bloqueo sin requerir sensor.
- US3: T021/T022/T023 son independientes entre sí tras fundamentos y se escriben antes del comportamiento; T024 → T025 → T026 → T027 → T028 → T029 → T030. T025 usa cierre de T005; no aplazar la limpieza básica a US4. T027 depende de prerrequisitos y admisión integrados.
- US4: T031/T032/T033 pueden escribirse juntas después de US3; T034 → T035 → T036 → T037 → T038. El Job/guardias básicos ya existen; esta fase conecta salida explícita y lifecycle y cubre carreras, sin reimplementar el motor.
- Cierre: T039/T040 antes de prueba física con el APK validado; T041/T042 antes de conclusión T043. Falta de hardware mantiene tarea/evidencia pendientes y se informa; no sustituirla por más pruebas JVM.

### Parallel Opportunities / Examples per Story

Solo las diez tareas marcadas `[P]` se consideran paralelizables en los grupos siguientes. El resto se integra en secuencia para evitar colisiones en MainActivity, ViewModel, máquina y UI.

| Historia | Ejemplo de ejecución en paralelo | Prerrequisitos |
| --- | --- | --- |
| US1 | T008 PairingCodeTest.kt y T009 ConnectionAdmissionTest.kt | Fundamentos completos; usan firmas acordadas |
| US2 | T014 ConnectionPrerequisitesTest.kt y T015 PermissionRecoveryTest.kt | Fundamentos y checkpoint US1 |
| US3 | T021 CandidateSelectionTest.kt, T022 GattSessionTest.kt y T023 ConnectionAttemptTest.kt | Checkpoint US2; adaptador y política disponibles |
| US4 | T031 GattSessionRaceTest.kt, T032 ConnectionAttemptTest.kt y T033 G7PairingEngineTest.kt | Checkpoint US3; T023 ya terminado antes de ampliar mismo archivo |

Estos ejemplos describen organización posible, sin exigir agentes ni ejecución concurrente de Gradle sobre el mismo checkout.

## Implementation Strategy

### MVP First

Completar Setup, fundamentos y US1 ofrece una demostración mínima de entrada editable y admisión con dobles; no es entrega completa de conexión utilizable. El MVP de NEXT-01 con terminación garantizada requiere US1+US2+US3+US4 y verificaciones aplicables, preservando el alcance. No detenerse en US1 al ejecutar la feature completa.

### Incremental Delivery

Validar cada checkpoint, conservar resultados reproducibles y ampliar con la siguiente historia P1. No generar trabajo para reimplementar clases, UUID, almacenamiento o rondas ya presentes; solo adaptar sus diferencias y cubrir carencias de verificación. No introducir cambios de protocolo, confirmación remota, bonding, glucosa o servicio autónomo.

## Cobertura y resultado de generación

| Requisito | Tareas principales |
| --- | --- |
| FR-001 | T008/T010/T012/T041 |
| FR-002 | T009/T011/T012/T020 |
| FR-003 | T014–T020/T041 |
| FR-004 | T016–T020/T035/T042 |
| FR-005 | T003/T021/T024–T026/T042 |
| FR-006 | T021/T003/T024/T042 |
| FR-007 | T006/T022/T023/T025–T028/T039/T042 |
| FR-008 | T015/T017/T019/T020/T023 |
| FR-009 | T023/T025/T027–T029/T042 |
| FR-010 | T002/T019/T029/T030/T042 |
| FR-011 | T031–T037/T042 |
| FR-012 | T005/T022/T025/T026/T031–T036/T042 |
| FR-013 | T009/T011/T013/T035/T037 |
| FR-014 | T002/T028/T029/T042 |
| FR-015 | T010/T003/T024/T029/T030/T038/T042 |

SC-001 → T041; SC-002 → T023/T027/T028/T042; SC-003 → T014/T015/T041; SC-004 → T031/T032/T034–T037/T042; SC-005 → T032/T039/T042; SC-006 → T021/T022/T042; SC-007 → T041/T042. Los límites y condiciones de comprobación son los de quickstart.md y el contrato, no mediciones realizadas ahora.

43 tareas: 1 Setup, 6 fundamentos, US1 6, US2 7, US3 10, US4 8 y 5 de cierre. Formato previsto: checkbox, identificador único secuencial, etiqueta de historia solo en sus fases y rutas explícitas. No hooks configurados al generar; no implementación ni ejecución de pruebas de aplicación en este paso documental. Siguiente fase: `$speckit-analyze` antes de implementar.



## Estado de ejecución — 2026-10-29

41/43 tareas completadas. T041/T042 permanecen pendientes por ausencia de dispositivo autorizado conectado y de evidencia física. Pruebas: 53 sin fallos; APK generado. Detalle y límites en [validation.md](validation.md). No se declara finalización física de NEXT-01.


## Phase 8: Convergence

Evaluación del 2026-10-29 contra spec.md, plan.md, todas las tareas existentes y constitución 1.0.0. Resultado: tasks_appended. Revisión del estado presente, sin comparación Git ni modificación de código. Las marcas previas se conservan; no constituyen evidencia por sí solas.

Inventario revisado: 15 FR, 7 SC, 19 escenarios de aceptación, 43 tareas, 12 decisiones de diseño (entrada, permisos, disponibilidad/ciclo de vida, admisión, candidatos, validación de capacidades, presupuesto/hito, propiedad de sesión, operaciones, desconexión/cancelación, presentación y privacidad), y 5 principios constitucionales. Hallazgos: missing 0 / partial 3 / contradicts 1 / unrequested 0; CRITICAL 1 / HIGH 3. No se han ejecutado pruebas nuevas en esta revisión.

- [X] T044 CRITICAL [F1] Corregir el despacho de «Conectar sensor» y recuperación en `app/src/main/java/com/example/wearg7/MainActivity.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt`: con código válido y Bluetooth ausente/no compatible, publicar el error comprensible en vez de ejecutar edit() silenciosamente por Recovery.None; con Bluetooth/ubicación apagados o denegación permanente, mostrar primero la causa y ofrecer la acción de ajustes correspondiente, ejecutándola solo cuando se activa esa recuperación visible. Revalidar al volver sin conectar automáticamente y no ofrecer activación cuando es imposible. Añadir regresiones de la decisión realmente usada por la pantalla en `app/src/test/java/com/example/wearg7/ui/PermissionRecoveryTest.kt`, con cero llamadas BLE en bloqueo; no limitarse a probar ConnectionPrerequisites.failure() aislada. Origen: FR-004, FR-010, US2/AC3, US2/AC5, T017/T019 (contradicts).
- [X] T045 HIGH [F2] Completar la terminación del recorrido durante preparación criptográfica en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`, `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt`: hoy createSession() se ejecuta dentro de withContext(Default), pero cancelar el padre espera al bloque no cooperativo antes del catch/finally que elimina el estado ocupado y libera la admisión. Garantizar recuperación/cancelación en máximo 2 s desde la orden o desconexión detectada y error inicial dentro de 60 s activos, sin esperar ese cálculo para terminar el recorrido, guardar credenciales ni publicar resultados antiguos; mantener la limpieza y evitar trabajo indefinido o alterar matemáticas, tramas o límites acordados. Añadir un punto de prueba controlable y regresión que retenga la preparación antes de StartingJPake más allá del límite, compruebe recuperación/recursos y descarte su resultado tardío en `app/src/test/java/com/example/wearg7/protocol/ConnectionAttemptTest.kt`. Origen: FR-007, FR-011/012, SC-002/004, plan: presupuesto y frontera de autenticación, T028/T035 (partial).
- [X] T046 HIGH [F3] Completar las regresiones pendientes de T023/T032 en `app/src/test/java/com/example/wearg7/protocol/ConnectionAttemptTest.kt`, `app/src/test/java/com/example/wearg7/protocol/ConnectionAdmissionTest.kt` y `app/src/test/java/com/example/wearg7/ui/PermissionRecoveryTest.kt`: probar vencimiento y cancelación simultáneos a StartingJPake con resultado inicial único y prioridad de plazo ya vencido; cancelar en búsqueda, enlace, servicios, preparación y rondas, verificando cero recursos; simular onStop/destrucción/recreación y retorno sin reinicio; capturar callbacks del intento anterior y entregarlos mientras el nuevo está ACTIVO, no únicamente tras terminar y antes de reintentar, comprobando que no cambian estado ni guardados. Usar tiempo virtual y/o barreras deterministas, no sleeps largos; verificar que las pruebas detectan una guardia de generación ausente o una reactivación indebida. Origen: FR-011/012, SC-004/005, US4/AC1-4, plan: validación de carreras, T023/T032 (partial).
- [ ] T047 HIGH [F4] Completar la evidencia física ya pendiente en T041 y T042 siguiendo `specs/003-initial-connection/quickstart.md`, después de T044-T046 y de repetir `:app:testDebugUnitTest` y `:app:assembleDebug`; registrar resultados y límites en `specs/003-initial-connection/validation.md` para entrada/tacto/teclado en 192/227 dp, permisos API30/API31+, Bluetooth, candidatos, etapas, límites reales, cancelación y diez ciclos. Reutilizar MAN-01 a MAN-06 sin duplicar su implementación; anotar versiones/condiciones sin códigos ni identificadores personales, distinguir vía positiva de error acotado y dejar pendiente cualquier caso sin hardware/evidencia. Reconciliar después las afirmaciones de cierre con resultados reales sin marcar interoperabilidad por pruebas JVM. Origen: SC-001/003/007, US1/AC1, US2, US3, US4, T041/T042 y T043 (partial).

Orden: T044 → T045 → T046 → T047. Cada corrección incorpora su regresión antes de la implementación; T046 amplía los casos de integración que aún faltan. T047 reutiliza la validación física previamente pendiente y no la sustituye. No reescribir ni renumerar tareas anteriores al ejecutar esta fase. Siguiente paso: `$speckit-implement`; después repetir `$speckit-converge`.

## Ejecución de convergencia — 2026-10-29

T044, T045 y T046 completadas con regresiones. Estado actual: 44/47 tareas completadas; T041, T042 y T047 siguen pendientes de evidencia física, con 0 dispositivos autorizados detectados por ADB. Última suite: 62 pruebas, 0 fallos, 0 errores; assembleDebug correcto. La prueba de sensibilidad retiró temporalmente las guardias de generación, detectó el fallo esperado y restauró el archivo en finally antes de la verificación final. Evidencia y límites en [validation.md](validation.md).

## Phase 9: Convergence

Revisión del estado actual tras ejecutar T044-T046. Resultado: tasks_appended. Inventario: 15 FR, 7 SC, 19 escenarios de aceptación, 47 tareas, 12 decisiones del plan y 5 principios constitucionales. No se detectan nuevas carencias de software en el alcance inspeccionado; las correcciones de despacho de prerrequisitos, espera cancelable del cálculo y regresiones de carreras están presentes. El informe JVM existente contiene 62 pruebas sin fallos; no se han ejecutado pruebas nuevas ni comparaciones Git en esta revisión.

Hallazgo restante F4: partial / HIGH, evidencia física ausente conforme a SC-001/003/007 y T041/T042/T047. Sin nuevos hallazgos missing, contradicts o unrequested; sin nuevas incidencias CRITICAL. Las comprobaciones físicas pendientes no se consideran superadas por las pruebas sintéticas.

- [ ] T048 HIGH [F4] Cerrar la validación física pendiente en T041/T042/T047 con reloj y sensor disponibles, reutilizando MAN-01 a MAN-06 de `specs/003-initial-connection/quickstart.md` sin crear escenarios duplicados: comprobar entrada y teclado en la matriz de pantallas, permisos y ajustes reales, Bluetooth, candidato, avance a autenticación o error acotado, límites y cancelación con diez ciclos. Registrar evidencia, versiones, condiciones y limitaciones sin datos personales en `specs/003-initial-connection/validation.md`; completar las marcas de T041/T042/T047 y esta tarea únicamente cuando exista su evidencia, y mantenerlas pendientes si no hay hardware o falta algún caso. Origen: SC-001/003/007, US1-US4, plan: verificación física, T041/T042/T047 (partial).

No se requiere otra implementación de software por esta revisión. T048 es seguimiento del mismo trabajo físico pendiente, no una funcionalidad adicional ni una sustitución de sus tareas anteriores. Continuar con `$speckit-implement` cuando sea posible ejecutar la matriz física; no declarar convergencia completa ni interoperabilidad mientras falte esa evidencia. No hay hooks configurados en `.specify/extensions.yml` al revisar.
