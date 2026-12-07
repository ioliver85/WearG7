---
description: "Tareas de implementación y validación para el seguimiento periódico en segundo plano"
---

# Tareas de lecturas en segundo plano y con pantalla apagada

**Entradas** [Plan](plan.md), [especificación](spec.md), [investigación](research.md), [modelo de datos](data-model.md), [contrato](contracts/seguimiento.md) y [guía de validación](quickstart.md).

**Formato** Cada tarea incluye un ID y rutas relativas al repositorio. `[P]` indica que puede ejecutarse en paralelo con las tareas indicadas tras completar sus dependencias. `[USn]` identifica la historia.

## Fase 1 — Preparación

- [X] T001 Registrar en `specs/016-lecturas-segundo-plano/validation.md` el estado inicial del árbol y el resultado de `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` desde la configuración de `app/build.gradle.kts`. Identificar en la línea base la cancelación al ocultar y la recuperación periódica sin plazo. Conservar los cambios locales previos.

## Fase 2 — Base común

- [X] T002 [P] Configurar en `app/src/main/AndroidManifest.xml` el servicio no exportado de tipo `connectedDevice` y declarar `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE`, `WAKE_LOCK` y `POST_NOTIFICATIONS`. Limitar `ACCESS_BACKGROUND_LOCATION` a API 30 y `SCHEDULE_EXACT_ALARM` hasta API 33. Mantener los permisos BLE vigentes.
- [X] T003 [P] Crear en `app/src/main/java/com/example/wearg7/service/FollowupSessionStore.kt` la entrega de un solo uso y el estado observable en memoria. Aplicar las reglas del modelo «Único en el proceso. Una orden antigua solo afecta a su propia sesión.», «`RecoveryTarget` asociado a la generación inicial. Se usa internamente para rechazar otro sensor.» y «Primera lectura o última posterior admitida. La instantánea detenida puede conservarla en memoria.». Modelar «Pendiente de promoción, espera, adquisición, recuperación, detención en curso o detenida.» y «Estado público de la sesión, sin revelar identificadores ni material de emparejamiento.». Hacer atómicos consumo, invalidación y exclusión de una segunda sesión hasta terminar la limpieza.
- [X] T004 [P] Crear en `app/src/main/java/com/example/wearg7/service/FollowupPrerequisites.kt` la comprobación desde contexto de aplicación de BLE, adaptador, permiso de ubicación en segundo plano en API 30, acceso a alarmas exactas en API 31–33 y disponibilidad global y por canal de las notificaciones. Devolver motivos y acciones para la UI y usar el adaptador como fuente de estado de Bluetooth durante el servicio. Usar únicamente permisos requeridos por la versión y fase.
- [X] T005 [P] Preparar en `app/src/main/java/com/example/wearg7/service/FollowupNotification.kt` y `app/src/main/res/values/followup_strings.xml` la notificación local, silenciosa y de bajo impacto, con texto genérico y acción Detener mediante intent explícito e inmutable asociado solo al identificador opaco. Evitar colisiones entre sesiones en la identidad del PendingIntent y excluir datos del sensor, lecturas y credenciales.

## Fase 3 — US1 Consultar la última lectura al volver (P1, MVP)

**Objetivo** Mantener una sesión al salir de WearG7 o apagar la pantalla y presentar al volver la última lectura válida y su estado.

**Prueba independiente** Con sensor disponible, recibir una lectura nueva en cada una de tres ventanas con otra pantalla visible y repetir con la pantalla apagada. Volver y recrear la actividad sin abrir una segunda sesión. (SC-001)

### Regresiones y contrato

- [X] T006 [P] [US1] Adaptar `app/src/test/java/com/example/wearg7/PeriodicLifecycleTest.kt` para comprobar la entrega única tras dibujo y limpieza inicial en ambos órdenes, el rechazo de señales antiguas y el inicio fallido o duplicado. Comprobar que ocultar, cerrar o recrear la actividad conserva el seguimiento promovido y que volver muestra la misma sesión, incluidos los casos con un traspaso pendiente.
- [X] T007 [P] [US1] Extender `app/src/test/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinatorTest.kt` con reloj virtual para cubrir agenda a cinco minutos, entrega retrasada sin ráfaga de adquisiciones y conservación de lectura ante resultados inválidos, repetidos, antiguos o de otro sensor. Comprobar la expiración del temporizador y la cancelación de su callback.

### Implementación

- [X] T008 [US1] Implementar en `app/src/main/java/com/example/wearg7/service/FollowupWakeScheduler.kt` la agenda «Siguiente vencimiento monotónico. A lo sumo una alarma pendiente para la sesión.» mediante `setExact(ELAPSED_REALTIME_WAKEUP, …, OnAlarmListener, Handler)` y `elapsedRealtime()`. Cancelar con el mismo listener, rechazar callbacks de sesiones antiguas y exponer el fallo de plataforma. Registrar en debug el vencimiento y la hora efectiva en tiempo relativo para T013. Implementar el bloqueo parcial con timeout solo durante el trabajo BLE y liberación al finalizar.
- [X] T009 [US1] Integrar la agenda y el bloqueo de T008 en `app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt`. Calcular la ventana desde la última lectura válida con `PeriodicReadingPolicy`. Ante un despertar tardío, contrastar el vencimiento y ejecutar como máximo una adquisición pendiente. Conservar el escaneo filtrado y la validación de objetivo del runner. Aplicar en la admisión «La sesión mantiene una lectura, reemplazada solo si el objetivo coincide y la política vigente admite una medición posterior y vigente. Se descartan duplicados, retrocesos y respuestas inválidas.».
- [X] T010 [US1] Implementar en `app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt` el consumo de la entrega por identificador y la promoción antes de ejecutar el coordinador. Usar `START_NOT_STICKY`, ignorar comandos residuales, ejecutar una única sesión y limpiar y publicar el fallo si no se puede promover. Mantener el servicio como propietario del trabajo, con contexto de aplicación y la reserva de autenticación existente. Habilitar desde este incremento una detención operativa por sesión para la acción de la notificación, que cancele y libere recursos. T019 integra la vía interna y endurece las carreras de limpieza y reentrada.
- [X] T011 [US1] Sustituir en `app/src/main/java/com/example/wearg7/MainViewModel.kt` la creación y cancelación del coordinador por la entrega y observación de T003. Aplicar «Solo se crea tras confirmación de dibujo, recepción válida y limpieza inicial. Se invalida si falla el arranque, el usuario cancela o se sustituye la generación. El contexto de autenticación se mantiene en memoria hasta detener o descartar la entrega.». Preservar la búsqueda manual y sus reglas de ciclo de vida. Bloquear nuevos inicios mientras la sesión o su limpieza estén activas.
- [X] T012 [US1] Conectar en `app/src/main/java/com/example/wearg7/MainActivity.kt` el inicio del servicio desde la actividad visible y el retorno desde permisos o Ajustes. Pedir notificaciones desde API 33, acceso especial solo en API 31–33 y ubicación de fondo por separado en API 30, después de la lectura inicial. Conservar la lectura y ofrecer un nuevo inicio explícito cuando la entrega ya no sea elegible. En `app/src/main/java/com/example/wearg7/ui/PeriodicGlucoseScreen.kt`, mostrar la última lectura y la fase tras recreación y aplicar «La vista marca desactualizada a partir de 600 000 ms y muestra antigüedad desconocida si el cálculo no es válido.».
- [ ] T013 [US1] Ensamblar una APK con T001–T012 completadas y anterior a la integración de T015. Registrar su revisión o hash y ejecutar primero la prueba física de continuidad de `specs/016-lecturas-segundo-plano/quickstart.md`, con pantalla apagada, reloj quieto y fuera del cargador, y después la variante con otra pantalla visible. Registrar ventanas y tiempos de alarma previstos y efectivos en `specs/016-lecturas-segundo-plano/validation.md`. Si el reposo difiere alarmas o impide la limpieza a plazo, documentar el modo de energía y revisar la agenda antes de aceptar SC-001. Si falta hardware, conservar esta tarea pendiente y avanzar con el trabajo verificable sin él.

## Fase 4 — US2 Recuperar un corte de señal (P2)

**Objetivo** Restablecer la cadencia tras un corte breve y ofrecer recuperación manual si se agota el presupuesto o aparece un impedimento terminal.

**Prueba independiente** Con seguimiento iniciado, simular un corte y restaurar el sensor dentro del presupuesto. Repetir manteniéndolo ausente. Verificar nueva lectura y siguiente ventana en el primer caso y detención dentro del límite en el segundo. (SC-002)

### Regresión

- [X] T014 [P] [US2] Sustituir las expectativas de reconexión periódica indefinida de `app/src/test/java/com/example/wearg7/protocol/PeriodicRecoveryTest.kt` por casos de tres intentos, vencimiento absoluto durante espera o intento, cese del escaneo y cierre de conexión al vencer, rechazo de resultados desde el vencimiento y despertar tardío, alineación del tercero, restablecimiento de presupuesto y prioridad de almacenamiento incierto. Mantener las pruebas de recuperación manual y de emparejamiento.

### Implementación

- [X] T015 [US2] Implementar en `app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt` «Momento del fallo, plazo absoluto, intentos iniciados y próximo vencimiento. Se reinicia tras admitir una lectura válida.». Usar el runner acotado de `app/src/main/java/com/example/wearg7/protocol/FollowupSessionRunner.kt` y el plan de 5/15/30 s con margen de cinco segundos para la última ventana estimada cuando quepa. Limitar cada intento a 120 s o al tiempo restante y comprobar el plazo antes de iniciarlo y de admitir su resultado. Terminar al agotar tres intentos o al alcanzar diez minutos desde el fallo, incluido el tiempo en suspensión. Al vencer durante un intento, hacer cesar el escaneo y cerrar la conexión dentro del plazo y descartar resultados desde el vencimiento. Mantener la última lectura y ofrecer recuperación manual al detener.
- [X] T016 [US2] Aplicar en `app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt` los cambios de Bluetooth y las comprobaciones de permisos, canal y restricciones antes de cada trabajo BLE y al despertar. En `app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt`, distinguir fallo recuperable, impedimento terminal y guardado incierto incluso tras timeout. En `app/src/main/java/com/example/wearg7/ui/PeriodicGlucoseScreen.kt`, mostrar motivo y acción aplicable.
- [ ] T017 [US2] Ejecutar corte breve y ausencia prolongada de `specs/016-lecturas-segundo-plano/quickstart.md` y registrar en `specs/016-lecturas-segundo-plano/validation.md` resultado, recuento, tiempo desde el fallo y próxima lectura si se recupera. Confirmar que la antigüedad conserva su tiempo original hasta admitir otra lectura. Hacer coincidir el vencimiento con un intento en curso con la pantalla apagada y registrar por separado el vencimiento, el cese del escaneo y el cierre de la conexión si existe. Si el reposo retrasa la limpieza o impide verificarla, revisar el mecanismo de cancelación y mantener SC-002 pendiente.

## Fase 5 — US3 Controlar el seguimiento y su consumo (P2)

**Objetivo** Detener la sesión desde dentro o fuera de la app y medir el coste del seguimiento durante el reposo.

**Prueba independiente** Detener desde el indicador durante espera y recuperación. Reabrir y observar dos ventanas sin adquisiciones ni publicaciones tardías. Comparar sesiones de ocho horas con seguimiento activo y detenido. (SC-003 a SC-005)

### Regresión y contrato

- [X] T018 [US3] Extender `app/src/test/java/com/example/wearg7/PeriodicLifecycleTest.kt` para comprobar detención en espera y en curso, dos ventanas sin actividad posterior, cancelación repetida, orden antigua tras iniciar otra sesión, respuesta tardía y reserva no reutilizable antes de acabar la limpieza.

### Implementación y aceptación

- [X] T019 [US3] Unificar en `app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt`, `app/src/main/java/com/example/wearg7/service/FollowupSessionStore.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt` las órdenes Detener de pantalla y notificación por identificador. Invalidar publicación, cancelar agenda y trabajo y esperar el cierre de escaneo y GATT y la liberación de bloqueo y reserva. Retirar la notificación tras la limpieza. Mantener solo la vista detenida con la lectura disponible y requerir inicio explícito. Tratar la destrucción del servicio y los comandos residuales sin reactivar BLE.
- [X] T020 [P] [US3] Ampliar en `app/src/main/java/com/example/wearg7/service/FollowupWakeScheduler.kt` los diagnósticos debug con estado del temporizador y duración del trabajo activo para comprobar reposo y demoras. Excluir valores, credenciales e identificadores del sensor. Verificar que entre ventanas queda una sola alarma, sin escaneo activo, conexión abierta ni bloqueo de CPU del seguimiento.
- [ ] T021 [US3] Validar detención durante espera y recuperación, reentrada, permisos denegados o revocados, fin de proceso y legibilidad de la acción en reloj redondo. Provocar además un fallo de promoción con los permisos concedidos y verificar que se conserva la primera lectura, se libera la entrega y se ofrece un nuevo inicio explícito. Confirmar SC-003 y SC-004, incluida la marca de desactualización a los diez minutos. Seguir `specs/016-lecturas-segundo-plano/quickstart.md` y registrar en `specs/016-lecturas-segundo-plano/validation.md` los resultados, incluidas las variantes de API 30 y API 31–33 cuando se disponga de esos dispositivos.
- [ ] T022 [US3] Ejecutar la comparación de consumo de `specs/016-lecturas-segundo-plano/quickstart.md` y registrar en `specs/016-lecturas-segundo-plano/validation.md` ambos descensos, ventanas completadas y condiciones. Fijar antes de la prueba las ocho horas de medición, mantener el sensor al alcance y registrar ventanas previstas, completadas y perdidas, incluidas las omitidas en reposo, y batería inicial y final de ambas sesiones. Aceptar SC-005 con al menos un 95 % de ventanas completadas con una lectura válida nueva y un máximo de diez puntos porcentuales adicionales de consumo.

## Fase 6 — Verificación transversal

- [X] T023 Ejecutar `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` desde el proyecto de `app/build.gradle.kts`. Confirmar regresiones de conexión inicial, autenticación, selección del objetivo, recuperación manual y almacenamiento. Registrar los resultados en `specs/016-lecturas-segundo-plano/validation.md`.
- [X] T024 Revisar los cinco principios constitucionales, la ausencia de datos personales en los artefactos y el estado de SC-001 a SC-005. Registrar evidencia física, condiciones y comprobaciones pendientes en `specs/016-lecturas-segundo-plano/validation.md`.

## Dependencias y orden de ejecución

- T001 → T002–T005 → historias de usuario. Las tareas de base son independientes entre sí.
- **US1** — T006 y T007 pueden avanzar juntas. T008 → T009 → T010 → T011 → T012. Ejecutar las regresiones tras integrar su código y la prueba física T013 tras obtener la APK.
- **US2** — T014 puede prepararse tras la base, en paralelo con T006 y T007, porque usa otro archivo. T015 se integra después de ensamblar la APK de US1 de T013, que se conserva para el ensayo. Si el reloj no está disponible, se puede integrar T015 tras guardar esa APK y ejecutar el ensayo después. T016 se integra después de T010 y T012. T017 requiere T015 y T016. Su escenario usa una sesión activa y no depende del botón externo.
- **US3** — T018 sigue a T006 porque comparten archivo. T019 requiere la sesión integrada y la ruta terminal de T016. Tras T009, T020 puede avanzar en paralelo con T019 porque toca otro archivo. T021 requiere la detención integrada. T022 requiere T019 y T020 y una APK estable con US1 y US2.
- **Verificación transversal** — T023 requiere el código y las regresiones de las tres historias. T024 consolida los resultados de T013, T017 y T021–T023. Una prueba física pendiente se registra con su estado y no impide ejecutar la suite local.

## Estrategia de implementación

1. Completar preparación y base común.
2. Integrar US1 como primer incremento. Comprobar temprano las tres ventanas en reposo y conservar la detención básica como requisito para activar el servicio.
3. Integrar US2 y verificar cortes dentro y fuera del presupuesto.
4. Completar US3, verificar ambas vías de detención y medir ocho horas. Usar los criterios de las tres historias para la aceptación de la funcionalidad completa.


## Phase 7: Convergence

- [X] T025 Aplicar el vencimiento absoluto de recuperación en tiempo monotónico a la cancelación del intento BLE en curso en `app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt` y `app/src/main/java/com/example/wearg7/service/FollowupWakeScheduler.kt`. Cancelar escaneo y GATT al vencer, incluso si el temporizador de la corrutina todavía no ha agotado su presupuesto. Retirar la vigilancia al completar o detener el intento, mantener el rechazo de resultados vencidos y añadir en `app/src/test/java/com/example/wearg7/protocol/PeriodicRecoveryTest.kt` una regresión con relojes de ejecución y monotónico desacoplados. Verificar la liberación efectiva en T017 conforme a FR-004, SC-002 y T015 (partial).
- [X] T026 Vincular el motivo y la acción de la sesión detenida en `app/src/main/java/com/example/wearg7/ui/PeriodicGlucoseScreen.kt`, `app/src/main/java/com/example/wearg7/MainActivity.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt`. Mostrar y ejecutar la acción aplicable a la causa, y ofrecer Reintentar cuando se resuelva el impedimento. Durante un guardado incierto o un impedimento sin acción disponible, mostrar el estado sin un botón inoperante. Probar los estados bloqueado y resuelto en `app/src/test/java/com/example/wearg7/PeriodicLifecycleTest.kt` conforme a FR-005, US2/AC2 y T016 (partial).

## Fase 8 — Activación automática sin permiso de avisos

- [ ] T027 Retirar la autorización de avisos como prerrequisito en "app/src/main/java/com/example/wearg7/service/FollowupPrerequisites.kt", eliminar su petición de la interfaz y verificar la compilación y el seguimiento físico con notificaciones denegadas según FR-001 y SC-004. Las tareas anteriores que condicionaban el arranque a los avisos quedan sustituidas en ese punto.

- [ ] T028 Retirar la acción Detener de la pantalla y de la notificación. Para SC-003, validar la limpieza al perder Bluetooth. Esta decisión sustituye la acción manual prevista en las tareas anteriores.

### Ajuste de continuidad en reposo

- [x] Registrar y cancelar la escucha BLE de espera y la alarma de respaldo.
- [x] Transferir el candidato dirigido y ampliar la cobertura del último intento.
- [x] Ejecutar pruebas JVM y ensamblar la APK de depuración.
- [ ] Verificar en el reloj continuidad durante reposo, recuperación y consumo.

