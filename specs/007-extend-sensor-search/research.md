# Investigación: búsqueda inicial prolongada

## Evidencia local

- ConnectionTimeouts.kt: scanMs=12000, initialMs=60000; conexión 15000, servicios 10000, operación 5000, autenticación 120000 y persistencia 5000 ms.
- SensorCandidate.kt y CandidateSelectionTest: selección libre espera la ventana completa con un candidato único; otro candidato termina por ambigüedad. RecoveryTargetSelectionTest verifica objetivo exacto, conflicto de handles y cancelación.
- G7Scanner.kt: ambas operaciones existentes comparten scanMs y callbackFlow; finally invoca stopScan.
- SessionAttempt.kt: InitialDeadline se construye antes de requisitos y watchdog antes de buscar; aumentar solo scanMs seguiría dejando un corte a 60 s.
- G7StateMachine.kt: propietario y reserva por recorrido; cycle diferencia inicial y recuperación; fija target tras hallazgo y dirige búsquedas posteriores.
- RecoveryCycle.kt: 600000 ms desde desconexión, máximo tres intentos, pausas 5000/15000/30000 ms.
- MainActivity.onStop y MainViewModel.stop cancelan el recorrido; G7UiState ya ofrece Buscando sensor, Cancelar y error con Reintentar.

Inspección estática y revisión independiente por agente de investigación; no ejecución de tests ni evidencia física.

## Decisión 1 — Separar operaciones y políticas

**Decision**: Nueva operación findInitialSensor, nuevo manualScanMs y modo explícito ManualInitial/Recovery propagado por la máquina a la sesión.
**Rationale**: Evita modificar búsqueda dirigida y presupuestos automáticos; hace verificable el enrutamiento y conserva selectores de recuperación.
**Alternatives considered**: Cambiar scanMs global rompe recuperación. Inferir modo por duración o automaticRecovery confunde intención. Reutilizar selector antiguo retrasa la conexión hasta diez minutos.

## Decisión 2 — Primer candidato y reloj monotónico

**Decision**: Selector manual independiente con retorno al primer candidato admitido antes del límite; comparar elapsed >= 600000 para rechazar límite y eventos tardíos. Usar reloj inyectable existente basado en System.nanoTime, timeout cancelable y cancelación de la fuente.
**Rationale**: Cumple salida inmediata, frontera definida y cambios de hora sin efecto. El filtro existente solo identifica candidatos; autenticación sigue verificando después.
**Alternatives considered**: Esperar una ventana adicional para descartar sensores posteriores incumple salida inmediata. Medir hora civil permite prolongaciones por ajuste de hora.

## Decisión 3 — Presupuesto posterior al hallazgo

**Decision**: Manual arma initialMs tras hallazgo; Recovery conserva el origen y watchdog actual. Adaptar InitialOutcome en rutas anteriores a la creación del deadline manual.
**Rationale**: Hallazgo a 599 s aún debe disponer de conexión/preparación acotadas; no concede más tiempo a cada operación. Las capas comparten presupuesto de búsqueda, sin ventanas consecutivas.
**Alternatives considered**: Límite global 600 s corta hallazgos tardíos. Límite global 660 s deja tiempo posterior variable según lo consumido buscando. Eliminar el watchdog deja extensiones sin cota ante puertos defectuosos.

## Decisión 4 — Verificación proporcional

**Decision**: Pruebas con tiempo virtual de selectores, sesión y máquina, regresión de recuperación y validación física documentada aparte.
**Rationale**: Permite cubrir carreras y minutos sin esperas reales en JVM, manteniendo pendiente el comportamiento Android real.
**Alternatives considered**: Solo cambiar aserciones de constantes no verifica continuidad, limpieza ni enrutamiento. Solo pruebas físicas no cubren carreras reproducibles.

No quedan incertidumbres que bloqueen diseño. La validación física sigue pendiente y no se sustituye por esta investigación.

## Inspección de implementación (2026-11-03)

T001: código y Gradle coinciden con el diseño. Ignore existente cubre salidas, configuración local y credenciales; sin cambios necesarios. La operación manual recibirá explícitamente el presupuesto compartido. Los dobles antiguos se adaptan mediante una clase exclusivamente de pruebas; producción no usa fallback.

## Resultado de implementación

T001-T023 completadas. El presupuesto compartido se pasa por `findInitialSensor(budget: ManualSearchBudget)`; su aceptación sincronizada impide que los timers de sesión y selector invaliden la limpieza posterior. El scanner conserva filtro BLE y finally/stopScan existentes. La sesión arma InitialDeadline después del retorno limpio del hallazgo manual; Recovery conserva su límite previo a búsqueda. La máquina espera la finalización de la sesión antes de copiar su resultado terminal. Suite completa y APK debug verificados; resultados concretos y límite físico en quickstart.md. T024 pendiente sin dispositivos ADB.
