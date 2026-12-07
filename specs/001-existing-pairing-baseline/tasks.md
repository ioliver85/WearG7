# Tasks: Base existente de WearG7

**Input**: `specs/001-existing-pairing-baseline/`

**Prerequisites**: spec.md, plan.md, research.md, data-model.md y contracts/.

**Tests**: Ejecutar las pruebas existentes para obtener evidencia; no generar nuevos tests
ni cambiar código en esta adopción retrospectiva.

**Organization**: Tareas por historia; las marcadas [x] son inspecciones/documentación
realizadas o evidencia ejecutada. No representan funcionalidades físicas certificadas ni
fechas históricas de implementación. Las pendientes son registros manuales de evidencia.

## Format: `[ID] [P?] [Story] Description`

[P] indica documentos distintos revisables en paralelo. Las rutas de Kotlin se expresan
completas desde la raíz del repo. No reabrir tareas para reimplementar código ya presente.

## Phase 1: Setup (Shared Infrastructure)

- [x] T001 Resolver las plantillas instaladas y registrar alcance/commit de referencia en specs/001-existing-pairing-baseline/spec.md.
- [x] T002 Crear selección local en .specify/feature.json y documentar cómo reproducirla en specs/001-existing-pairing-baseline/quickstart.md.

## Phase 2: Foundational (Blocking Prerequisites)

- [x] T003 Inventariar todos los archivos de app/src/main y las pruebas en specs/001-existing-pairing-baseline/inventory.md.
- [x] T004 Registrar evaluación de los cinco principios y gaps heredados en specs/001-existing-pairing-baseline/plan.md y specs/001-existing-pairing-baseline/research.md.

## Phase 3: User Story 1 - Iniciar el emparejamiento (Priority: P1)

**Goal**: Describir el recorrido conectado sin declarar autenticación remota validada.

**Independent Test**: Trazabilidad FR-001 a FR-005/FR-009, motor sintético y registro MAN-01.
MVP documental: contrato del recorrido y sus límites; no MVP de recepción de glucosa.

- [x] T005 [US1] Inspeccionar permisos y código de cuatro cifras en app/src/main/java/com/example/wearg7/MainActivity.kt y app/src/main/java/com/example/wearg7/MainViewModel.kt; reflejar criterios en specs/001-existing-pairing-baseline/spec.md.
- [x] T006 [US1] Reconstruir búsqueda, UUID y transporte en specs/001-existing-pairing-baseline/contracts/pairing-and-ui.md a partir de app/src/main/java/com/example/wearg7/bluetooth/G7Scanner.kt y app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt.
- [x] T007 [US1] Documentar rondas de 160 bytes, fragmentos de 20 bytes, clave de 16 bytes y ausencia de confirmación final en specs/001-existing-pairing-baseline/contracts/pairing-and-ui.md.
- [x] T008 [US1] Documentar credenciales y estados existentes, incluidos campos opcionales y límites del guardado, en specs/001-existing-pairing-baseline/data-model.md.
- [x] T009 [US1] Ejecutar app/src/test/java/com/example/wearg7/protocol/G7PairingEngineTest.kt y tests de crypto mediante wrapper y registrar alcance sintético en specs/001-existing-pairing-baseline/validation.md.
- [ ] T010 [US1] Con hardware y participación del propietario, ejecutar el escenario US1 de specs/001-existing-pairing-baseline/quickstart.md y registrar MAN-01 en specs/001-existing-pairing-baseline/validation.md sin claves ni identificadores personales; admitir fallo/bloqueo explícito, sin modificar código.

## Phase 4: User Story 2 - Entender errores y reintentar (Priority: P2)

**Goal**: Distinguir mensajes existentes de recuperación realmente comprobada.

**Independent Test**: Contrastar mensajes/acciones y registrar la matriz MAN-02.

- [x] T011 [US2] Inspeccionar errores y reintento en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt y app/src/main/java/com/example/wearg7/ui/G7UiState.kt; registrar FR-006 en specs/001-existing-pairing-baseline/inventory.md.
- [x] T012 [US2] Registrar límites de cancelación, callbacks y permisos en specs/001-existing-pairing-baseline/research.md sin introducir correcciones.
- [x] T013 [US2] Ejecutar las pruebas existentes de app/src/test/java/com/example/wearg7/ui/G7UiStateTest.kt mediante wrapper y distinguir su cobertura parcial en specs/001-existing-pairing-baseline/validation.md.
- [ ] T014 [US2] Con hardware y participación del propietario, ejecutar la matriz US2 de specs/001-existing-pairing-baseline/quickstart.md y registrar MAN-02 en specs/001-existing-pairing-baseline/validation.md, incluidos fallos o bloqueos observados; sin modificar código.

## Phase 5: User Story 3 - Conocer la base antes de ampliarla (Priority: P3)

**Goal**: Hacer consultable la implementación, los esqueletos y la evidencia mediante Spec Kit.

**Independent Test**: Inventario completo, diez requisitos trazados y scripts de prerrequisitos correctos.

- [x] T015 [P] [US3] Documentar campos y offsets del parser aislado en specs/001-existing-pairing-baseline/contracts/egv-parser.md sin integrarlo en la app.
- [x] T016 [P] [US3] Clasificar utilidades y esqueletos y trazar FR-001 a FR-010 en specs/001-existing-pairing-baseline/inventory.md.
- [x] T017 [US3] Ejecutar las 23 pruebas y :app:assembleDebug; registrar resultado y límites en specs/001-existing-pairing-baseline/validation.md.
- [x] T018 [US3] Verificar resolución mediante .specify/scripts/powershell/check-prerequisites.ps1 con RequireSpec/RequireTasks/IncludeTasks y documentar continuidad en specs/001-existing-pairing-baseline/quickstart.md.

## Phase 6: Polish & Cross-Cutting Concerns

- [x] T019 Revisar coherencia de historias, requisitos, gaps y niveles de evidencia entre specs/001-existing-pairing-baseline/spec.md, specs/001-existing-pairing-baseline/plan.md y specs/001-existing-pairing-baseline/tasks.md.
- [x] T020 Validar formato, referencias y ausencia de marcadores pendientes en specs/001-existing-pairing-baseline/checklists/requirements.md y comprobar que app/ no tiene cambios versionables.

## Dependencies & Execution Order

T001-T002 → T003-T004 → inspecciones por historia → T019-T020.
T005-T008 preceden a T009-T010; T011-T012 preceden a T013-T014.
T015-T016 preceden a T017-T018. T010 y T014 necesitan hardware, pero no bloquean la
adopción documental ni la creación de otra feature; sí impiden afirmar validación física.
Las observaciones de US2 se pueden contrastar sin un emparejamiento exitoso de US1.
US3 puede verificarse enteramente con fuentes, documentos y ejecución local.

## Parallel Example

En US3 pueden revisarse en paralelo el contrato de parser (T015) y la clasificación de
componentes (T016), con una comprobación de coherencia posterior. US1 y US2 comparten
contrato e informe: sus escrituras documentales se hacen secuencialmente para evitar
conflictos. MAN-01 y MAN-02 actualizan el mismo informe y también se registran en secuencia.

## Implementation Strategy

1. Conservar la base existente; no volver a implementar tareas inspeccionadas.
2. Mantener la evidencia física pendiente hasta disponer de hardware y resultados.
3. Usar analyze/converge para revisión. Para corregir un gap o añadir una capacidad,
   crear otra feature con specify → clarify si procede → plan → tasks → analyze → implement.
4. No interpretar esta lista ni los esqueletos como autorización para completar glucosa,
   certificados, backfill, servicio persistente o autenticación remota.

Total: 20 tareas, 18 cerradas y 2 registros físicos pendientes.
Por historia: US1 6 (5/1), US2 4 (3/1), US3 4 (4/0); transversales 6 (6/0).
