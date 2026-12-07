# Implementation Plan: Búsqueda inicial hasta diez minutos

> **Revisión del 2026-11-11**. La configuración de producción deja la búsqueda manual sin temporizador. La sesión sigue siendo cancelable y arma el límite de conexión solo después de seleccionar un candidato. El ViewModel conserva la búsqueda manual al ocultarse. La actividad observa el estado de Bluetooth hasta destruirse. Las pruebas con reloj virtual cubren un candidato posterior a diez minutos y la cancelación de una búsqueda sin límite. El diseño original queda documentado a continuación.

**Branch**: `main` | **Date**: 2026-11-03 | **Spec**: [spec.md](spec.md)
**Input**: `specs/007-extend-sensor-search/spec.md`

## Summary

Separar explícitamente búsqueda inicial manual y búsqueda de recuperación. Añadir búsqueda inicial de 600000 ms con retorno al primer candidato admisible, mantener selectores y ventana de 12000 ms de recuperación, y comenzar el presupuesto inicial de 60000 ms después del hallazgo manual. Preservar cancelación, limpieza, admisión cifrada y todas las fases posteriores.

El setup devuelve BRANCH=007-extend-sensor-search como identificador lógico resuelto desde feature.json; Git sigue en main. No se crea rama ni se publica nada.

## Technical Context

**Language/Version**: Kotlin integrado con Android Gradle Plugin 9.1.1; plugin Compose 2.3.21; compatibilidad Java 17.
**Primary Dependencies**: Coroutines 1.10.2, Jetpack Compose para Wear 1.6.1, Bluetooth LE Android y Lifecycle 2.10.0 existentes. Sin nuevas dependencias.
**Storage**: Sin nuevos datos persistidos; conservar CredentialWriter y la reserva del recorrido.
**Testing**: JUnit 4.13.2, kotlinx-coroutines-test 1.10.2, fakes existentes; validación física aparte.
**Target Platform**: Wear OS/Android, minSdk 30, compileSdk/targetSdk 37, sin cambios.
**Project Type**: Aplicación de reloj con un módulo app.
**Performance Goals**: Búsqueda activa hasta 600 s; transición visible dentro de un segundo con pantalla activa; limpieza al terminar.
**Constraints**: Primer plano, un recorrido propietario, tiempo monotónico, rechazo de eventos tardíos, privacidad y autenticación intactas.
**Scale/Scope**: Una búsqueda manual por recorrido; recuperación máxima vigente de tres intentos y diez minutos independiente de esta ampliación.

## Constitution Check

| Principio | Antes de investigación | Después del diseño |
| --- | --- | --- |
| I. Evolución desde código | Conforme: inspección de scanner, sesión, máquina, UI, pruebas y Gradle | Conforme: cambios localizados; sin reescritura ni dependencias |
| II. Integridad y estados | Conforme: hallazgo separado de autenticación y glucosa | Conforme: estados y validación posterior conservados |
| III. Privacidad | Conforme: no necesita nuevos datos | Conforme: candidatos efímeros, ejemplos sintéticos, almacenamiento intacto |
| IV. Verificación | Conforme: regresiones temporales y limpieza identificadas | Conforme: matriz JVM más validación física, sin equiparar ambas |
| V. Experiencia y mantenimiento | Conforme: UI española existente | Conforme: Cancelar/Reintentar existentes, sin fondo ni contador nuevo |

Gates aprobados antes y después del diseño. Sin desviaciones ni aclaraciones pendientes. La aprobación es documental; no acredita implementación.

## Project Structure

### Documentation (this feature)

```text
specs/007-extend-sensor-search/
  spec.md
  plan.md
  research.md
  data-model.md
  contracts/search-contract.md
  quickstart.md
  checklists/requirements.md
```

`tasks.md` corresponde a la siguiente fase y no se genera aquí.

### Source Code (repository root)

```text
app/src/main/java/com/example/wearg7/
  bluetooth/ConnectionPorts.kt
  bluetooth/G7Scanner.kt
  bluetooth/SensorCandidate.kt
  protocol/ConnectionTimeouts.kt
  protocol/SessionAttempt.kt
  protocol/G7StateMachine.kt
  MainViewModel.kt
  MainActivity.kt
  ui/G7UiState.kt
app/src/test/java/com/example/wearg7/
  bluetooth/
  protocol/
  ui/
  support/
```

**Structure Decision**: Extender componentes existentes. MainActivity, MainViewModel y UI son puntos de verificación; solo modificarlos si las pruebas descubren un incumplimiento del contrato afectado.

## Phase 0 — Investigación

Completada en [research.md](research.md) mediante inspección local y un agente de investigación de tiempos. No se requieren APIs ni tecnologías nuevas ni investigación web para decidir este cambio local.

## Phase 1 — Diseño

1. Añadir `manualScanMs = 600000` a ConnectionTimeouts sin cambiar `scanMs = 12000` ni los demás valores. Añadir `findInitialSensor(budget: ManualSearchBudget)` a CandidateScanner como operación explícita, sin fallback silencioso al selector antiguo; adaptar todos los implementadores, wrappers y fakes al compilar.
2. G7Scanner implementa la nueva operación con un selector manual separado, tiempo monotónico inyectable y finalización al primer candidato admitido. Mantener intactos selectCandidates y selectTargetCandidates para recuperación. El filtro de servicio actual continúa siendo admisión de candidato, nunca identidad verificada.
3. G7StateMachine elige modo explícito ManualInitial cuando cycle es null, y Recovery cuando hay ciclo. Su wrapper invoca findInitialSensor solo para el primero; las búsquedas posteriores siguen dirigidas al objetivo fijado. SessionAttempt recibe ese modo explícito; no deducirlo del valor de scanMs ni de automaticRecovery.
4. En manual, iniciar plazo de búsqueda después de requisitos y reserva, al entrar en la operación de búsqueda; comprobar el límite monotónico al aceptar candidato y usar timeout cancelable. Agotamiento se traduce a Scanning/NotFound. Mantener una cota en SessionAttempt para que un puerto defectuoso no bloquee indefinidamente. Ambas cotas comparten origen o presupuesto restante, sin reiniciar 600 s en cada capa; el arranque BLE no concede un plazo adicional.
5. En manual, crear InitialDeadline y watchdog de initialMs inmediatamente después del hallazgo y antes de conectar. En Recovery conservar origen previo a búsqueda y watchdog original. Antes de crear ese deadline manual, los fallos/cancelaciones deben seguir produciendo InitialOutcome correcto: adaptar su almacenamiento y finalización para no depender de un objeto aún inexistente. No cambiar la arbitraje de authenticate frente a expire después de armarlo.
6. La aceptación de un candidato antes de los 600 segundos cierra definitivamente el plazo de búsqueda y desarma su timeout antes de la limpieza; esta no invalida el hallazgo aunque cruce el segundo 600. Antes de conectar, comprobar cancelación y vigencia del recorrido sin volver a aplicar el plazo de búsqueda; cancelar y unir el watchdog correspondiente al salir de su fase. Ningún timeout de búsqueda puede cancelar autenticación posterior. Preservar finally del scanner y sesión, reserva del recorrido, cierre de router y bloqueo de almacenamiento incierto.
7. Mantener Scanning con Cancelar, Error(NotFound) con Reintentar y transiciones existentes de conexión. No añadir mensajes de éxito autenticado ni contador de diez minutos. Mantener observación de permisos/Bluetooth y stop del ciclo de vida.

Detalles de entidades y arbitraje: [data-model.md](data-model.md). Contrato de usuario y puertos: [contracts/search-contract.md](contracts/search-contract.md).

## Validation Strategy

- Selector manual: ausencia hasta 600000 ms, hallazgos en 5000/480000/599000 ms, límite exacto y tardío, anuncios ajenos/repetidos, errores y cierre una sola vez. Inyectar reloj del TestCoroutineScheduler; ejecutar ambas ordenaciones de carreras sin depender solo del orden de tareas del scheduler.
- Integración máquina/sesión: continuidad a 12/60/599 s, hallazgo tardío con conexión/preparación que cruzan 600 s, aceptación a 599,9 s con limpieza que termina después de 600 s sin invalidar el hallazgo, límite posterior de 60 s, autenticación con sus 120 s, no fallback manual a selector de ventana y no recuperación automática por ausencia inicial.
- Terminación: cancelar frente a hallazgo/vencimiento, permisos/Bluetooth, stop, doble pulsación, reintento con reloj nuevo, ausencia de conexiones por callbacks tardíos y limpieza antes de admitir recorrido nuevo.
- Recuperación: probar uso dirigido, ventana 12 s, presupuesto inicial 60 s y ciclo de 600 s desde desconexión, pausas 5/15/30 s y máximo tres intentos; conservar pruebas de ambigüedad/conflicto de recuperación.
- Ejecutar `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug` en implementación. Verificar también estados españoles y acciones con pruebas de UI existentes.
- En reloj: validar legibilidad, Cancelar, pantalla activa, espera real sin sensor y transición con sensor. Registrar modelo/versiones y resultados sin identificadores personales. Un anuncio de servicio no prueba interoperabilidad ni glucosa.

## Risks and Limits

La búsqueda finaliza con el primer candidato: ya no puede detectar candidatos que aparezcan después de finalizar, según el nuevo contrato. Android puede suspender o terminar la app; esta funcionalidad se limita al primer plano y no añade garantías de segundo plano. La cota de búsqueda no debe confundirse con los diez minutos de recuperación. La reserva cifrada permanece ocupada durante la búsqueda y se libera al terminar conforme al propietario existente.

Esta fase solo genera documentación. No se han ejecutado compilación, pruebas JVM ni validación física.
