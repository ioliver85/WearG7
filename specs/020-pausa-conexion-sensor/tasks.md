---
description: "Tareas de implementación y pruebas de la especificación 020"
---

# Tareas de implementación de la pausa y reanudación

**Entrada** · [Especificación](spec.md), [plan](plan.md), [investigación](research.md), [modelo](data-model.md), [contrato del control](contracts/glucose-pause-ui.md) y [guía de validación](quickstart.md)

**Formato** · Los identificadores indican el orden. [P] indica tareas que pueden ejecutarse a la vez dentro del grupo descrito en Dependencias. Los archivos nuevos se indican expresamente.

## Fase 1 · Preparación

- [X] T001 Ejecutar la línea base `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` desde la raíz y registrar resultados o impedimentos en `specs/020-pausa-conexion-sensor/quickstart.md`. Confirmar que se usa la configuración existente de `app/build.gradle.kts`.

## Fase 2 · Base compartida

- [X] T002 Implementar la preferencia privada de intención en el archivo nuevo `app/src/main/java/com/example/wearg7/storage/FollowupPausePreference.kt`. Aplicar «Preferencia privada con valores habilitado y pausado», «Si falta la preferencia en una instalación existente, el valor efectivo es habilitado» y «La intención se conserva hasta reanudar o borrar los datos de la app». Guardar solo el indicador, con escritura fuera del hilo principal y resultado comprobado.
- [X] T003 Incorporar la intención al propietario de proceso en `app/src/main/java/com/example/wearg7/service/FollowupSessionStore.kt` y compartirlo desde `app/src/main/java/com/example/wearg7/MainActivity.kt` y `app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt`. Aplicar «La pausa se carga antes de admitir trabajo y solo la acción de reanudar retira la pausa». Serializar en el hilo principal las transiciones y la exclusión de entregas. Mantener como máximo una sesión entre los estados pendiente, reclamada y en ejecución. Bloquear admisión mientras se carga o escribe la intención.
- [X] T004 Definir en `app/src/main/java/com/example/wearg7/ui/PeriodicGlucosePresentation.kt` los estados de pausa, preparación de reanudación y error en coherencia con el modelo. Aplicar «Se conservan hora, antigüedad y tendencia previa, si están disponibles» y mantener la presentación de glucosa disponible cuando no hay lectura.

## Fase 3 · US1 Pasar del reloj al móvil (P1)

**Objetivo** · Liberar el sensor tras confirmar la pausa y mantener el reloj en pausa hasta una acción explícita.

**Prueba independiente** · Pausar durante seguimiento o reconexión. Confirmar limpieza y ausencia de adquisiciones aunque se reabra la app o se reinicie el reloj. Conectar el móvil y verificar una lectura.

### Pruebas

- [X] T005 [P] [US1] Añadir pruebas del contrato de estado y acción en `app/src/test/java/com/example/wearg7/ui/PeriodicGlucosePresentationTest.kt`. Cubrir seguimiento, reconexión, limpieza, pausa confirmada, error al guardar y última lectura disponible o ausente. Verificar «A partir de diez minutos se muestra desactualizada».
- [X] T006 [P] [US1] Ampliar `app/src/test/java/com/example/wearg7/PeriodicLifecycleTest.kt` con pausa de una entrega pendiente, reclamada y en ejecución. Diferir por separado el fin de la adquisición y la confirmación del desmontaje del servicio. Comprobar que «Conexión pausada» se publica después de ambos y de la persistencia, incluso con una espera por alarma o anuncio, búsqueda o conexión en curso. Recrear propietarios con la pausa guardada y sin lectura. Simular permiso, entrega y acuse tardíos, pulsaciones repetidas y fallo de escritura.
- [X] T007 [P] [US1] Añadir en `app/src/test/java/com/example/wearg7/protocol/NightscoutAdmissionTest.kt` una regresión que entregue un resultado tras invalidar la adquisición y compruebe que queda excluido de la admisión en pantalla y en el publicador. Comprobar que la pausa no retira envíos previamente admitidos.

### Implementación

- [X] T008 [US1] Implementar la pausa efectiva en `app/src/main/java/com/example/wearg7/service/FollowupSessionStore.kt` y `app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt`. Bloquear la admisión antes de cancelar, invalidar entregas, cancelar y esperar el cierre de la generación y el desmontaje del servicio. Verificar que la cancelación espera los recursos de `app/src/main/java/com/example/wearg7/service/FollowupWakeScheduler.kt`, `app/src/main/java/com/example/wearg7/service/FollowupAdvertisement.kt` y `app/src/main/java/com/example/wearg7/protocol/FollowupSessionRunner.kt`. Confirmar pausa tras limpieza y persistencia. Si falla la escritura, mostrar error con reintento sin confirmar una pausa duradera.
- [X] T009 [US1] Aplicar la barrera de pausa a inicio, reintento, permisos y entrega por primer dibujo en `app/src/main/java/com/example/wearg7/MainViewModel.kt` y `app/src/main/java/com/example/wearg7/protocol/FollowupModels.kt`. Invalidar el acuse y cancelar y esperar el intento en primer plano. Aplicar «Las entregas, acuses y resultados vencidos quedan descartados» también en el punto de admisión de `app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt` y su publicación configurada en `app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt`. Mantener la resolución de cualquier escritura autenticada que ya esté finalizando en su propietario, sin reactivar la sesión invalidada.
- [X] T010 [US1] Mostrar la pantalla pausada al restaurar la intención, incluso sin lectura, desde `app/src/main/java/com/example/wearg7/MainActivity.kt` y `app/src/main/java/com/example/wearg7/ui/G7App.kt`. Añadir en `app/src/main/java/com/example/wearg7/ui/PeriodicGlucoseScreen.kt` el control accesible «Pausar conexión», el estado transitorio deshabilitado, y la etiqueta «Reanudar conexión» para la acción de US2. Compartir el diálogo de confirmación en G7App para ambas pantallas de glucosa y mantener el seguimiento al cancelar o cerrar. Preservar lectura, tendencia y antigüedad mediante `app/src/main/java/com/example/wearg7/ui/GlucoseScreen.kt`.
- [ ] T011 [US1] Ejecutar el tramo físico de pausa de `specs/020-pausa-conexion-sensor/quickstart.md`. Comprobar que abrir y cancelar el diálogo permite seguir recibiendo lecturas, que confirmar inicia la pausa y verificar legibilidad y alcance táctil. Comprobar tres ventanas seguidas sin adquisiciones con pantalla apagada y repetir tras reapertura y reinicio. Verificar al menos una lectura con la app del móvil y guardar evidencia sin datos sensibles.

## Fase 4 · US2 Volver del móvil al reloj (P1)

**Objetivo** · Recuperar el mismo sensor por orden del usuario, con el emparejamiento válido y aunque el proceso se haya reiniciado.

**Prueba independiente** · Preparar la intención pausada con un destino confirmado. Liberar el sensor desde el móvil y pulsar «Reanudar conexión». Verificar reconexión, primera lectura y cadencia posterior. Repetir con sensor ocupado para comprobar que se puede volver a pausar.

### Pruebas

- [X] T012 [P] [US2] Ampliar `app/src/test/java/com/example/wearg7/protocol/SavedAuthenticationTest.kt` y `app/src/test/java/com/example/wearg7/protocol/FollowupSessionRunnerTest.kt` para cubrir el destino confirmado exacto, credencial válida sin PIN, ausencia de vínculo o clave y rechazo concluyente sin intento de J-PAKE sin código. Cubrir también que el flujo manual sigue requiriendo código.
- [X] T013 [P] [US2] Añadir en `app/src/test/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinatorTest.kt` y `app/src/test/java/com/example/wearg7/protocol/PeriodicRecoveryTest.kt` la recuperación inicial con y sin lectura anterior. Rechazar respuestas inválidas y antiguas. Comprobar la siguiente ventana, la diferencia de glucosa solo con dos valores numéricos y los reintentos con sensor fuera de alcance.
- [X] T014 [P] [US2] Ampliar `app/src/test/java/com/example/wearg7/PeriodicLifecycleTest.kt` y `app/src/test/java/com/example/wearg7/ui/PeriodicGlucosePresentationTest.kt` con arranque tras reinicio desde la pausa, contrato de «Reconectando» y «Pausar conexión», activación del servicio fallida, Bluetooth apagado, doble reanudación y nueva pausa durante una entrega activa. Simular fallo al solicitar o promover el servicio y fallo al guardar la reanudación. Verificar que la entrega se invalida y limpia, se restaura «Conexión pausada» con el motivo y «Reanudar conexión», y al reabrir sigue pausada sin actividad BLE. Comprobar que el reintento explícito puede arrancar. En el mismo escenario de doble reanudación y nueva pausa durante reconexión, inyectar una respuesta tardía de la generación cancelada y comprobar como máximo un seguimiento activo y cero admisiones en pantalla o Nightscout. Verificar que el botón y el estado permanecen visibles sin lectura.

### Implementación

- [X] T015 [US2] Exponer el metadato del destino confirmado desde `app/src/main/java/com/example/wearg7/storage/ConfirmedCredentialCache.kt` y `app/src/main/java/com/example/wearg7/storage/AuthenticationProcessProvider.kt`. Obtener el destino tras resolver la carga y mantener la reserva y el préstamo de clave para el intento exacto. No duplicar el destino ni persistir PIN, claves o lecturas adicionales en la preferencia.
- [X] T016 [US2] Añadir el modo dirigido con credencial guardada sin PIN en `app/src/main/java/com/example/wearg7/protocol/FollowupSessionRunner.kt`, `app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt` y `app/src/main/java/com/example/wearg7/protocol/PairingRecovery.kt`. Verificar destino, vínculo y credencial en el intento. Dirigir ausencia de vínculo o clave y rechazo concluyente a «Editar código», sin caer a J-PAKE sin código. Mantener validación del flujo manual y recuperación de fallos transitorios.
- [X] T017 [US2] Ampliar el arranque de recuperación en `app/src/main/java/com/example/wearg7/protocol/FollowupModels.kt`, `app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt` y `app/src/main/java/com/example/wearg7/glucose/PeriodicReadingPolicy.kt`. Aplicar «La generación de reanudación se crea con el destino confirmado y, si está disponible para el mismo sensor, una lectura previa», «La primera lectura válida y vigente tras reiniciar establece la referencia» y «Con referencia previa, la lectura debe avanzar en secuencia y tiempo bajo las reglas vigentes». Programar la cadencia a partir de la lectura admitida. Aplicar «La tendencia aplica la diferencia en mg/dL cuando ambos valores son numéricos».
- [X] T018 [US2] Enlazar «Reanudar conexión» en `app/src/main/java/com/example/wearg7/ui/PeriodicGlucoseScreen.kt`, `app/src/main/java/com/example/wearg7/MainActivity.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt`. Reservar una única generación y preparar el servicio desde la actividad visible con la pausa persistida y BLE bloqueado en `app/src/main/java/com/example/wearg7/service/FollowupSessionStore.kt` y `app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt`. Tras confirmar el arranque y la promoción del servicio, retirar la pausa mediante escritura verificada antes de habilitar BLE. Ante fallo de solicitud, promoción o escritura, invalidar y limpiar la entrega, restaurar «Conexión pausada» con la pausa persistida, mostrar el motivo y permitir reintentar con «Reanudar conexión». Habilitar una nueva pausa durante la reconexión y ofrecer acciones específicas ante bloqueos que requieren intervención. Aplicar «La limpieza de la generación anterior termina antes de admitir otra». Conservar la entrega ordinaria tras el primer dibujo.
- [ ] T019 [US2] Ejecutar el tramo físico de reanudación de `specs/020-pausa-conexion-sensor/quickstart.md`. Tras liberar el sensor desde el móvil, reanudar con una pulsación y comprobar dos lecturas consecutivas en el reloj sin volver a introducir el código. Repetir con sensor ocupado o fuera de alcance y verificar que se puede volver a pausar. Probar Bluetooth apagado y documentar la acción ofrecida.

## Fase 5 · Verificación transversal

- [X] T020 Ejecutar `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` sobre `app/build.gradle.kts` y registrar resultados en `specs/020-pausa-conexion-sensor/quickstart.md`. Incluir regresiones de emparejamiento, entrega al primer dibujo, recuperación periódica, permisos y publicación.
- [X] T021 Revisar la evidencia contra `specs/020-pausa-conexion-sensor/spec.md`, `specs/020-pausa-conexion-sensor/contracts/glucose-pause-ui.md` y `.specify/memory/constitution.md`. Registrar en `specs/020-pausa-conexion-sensor/quickstart.md` versiones y condiciones de ensayo, resultados y comprobaciones físicas pendientes. Mantener abiertas las tareas físicas que no se hayan ejecutado.

## Dependencias y orden de ejecución

- T001 → T002 → T003 → T004.
- US1 tras T004. Escribir T005, T006 y T007 antes de T008–T010 y comprobar que detectan la carencia correspondiente tan pronto como exista la interfaz bajo prueba. T011 puede ejecutarse con la pausa integrada, tras compilar la APK de esa revisión.
- US2 usa la base y el arbitraje de cancelación de US1. Su prueba independiente puede sembrar la preferencia pausada en vez de ejecutar la historia anterior. Escribir T012–T014 antes de T015–T018. T018 integra T015–T017. T019 requiere ambas acciones integradas y compilar la APK de esa revisión.
- T020 requiere ambas implementaciones y sus pruebas automatizadas. T021 consolida T011, T019 y T020. Si el hardware no está disponible, registrar el impedimento sin cerrar las tareas físicas.

## Ejemplos de ejecución en paralelo

- **US1** · T005 prueba presentación, T006 ciclo de vida y T007 admisión. Pueden prepararse a la vez tras T004.
- **US2** · T012 prueba autenticación dirigida, T013 coordinación y ventanas, y T014 ciclo de vida y presentación. Pueden prepararse a la vez tras finalizar las pruebas compartidas de US1.

## Estrategia de implementación

1. Validar la base y demostrar primero la pausa con US1, incluida su persistencia.
2. Completar US2 antes de entregar el control al usuario. El MVP de uso diario incluye pausa y reanudación, ya que se necesita poder volver del móvil al reloj.
3. Ejecutar las pruebas automatizadas y físicas. Correspondencia mínima de aceptación: FR-001, FR-005 y FR-006 en T005, T010, T013, T014 y T018. FR-002, FR-003 y FR-007 en T006–T009 y T014. FR-004 en T012 y T015–T019. SC-001 a SC-003 en T011 y T019. SC-004 en T006, T007 y T014.
