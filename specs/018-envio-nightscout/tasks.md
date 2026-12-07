# Tareas — Envío de glucosa a Nightscout

**Entrada** — [Especificación](spec.md), [plan](plan.md), [investigación](research.md), [modelo de datos](data-model.md), [contrato](contracts/nightscout.md) y [guía de validación](quickstart.md).

**Formato** — [P] indica trabajo simultáneo dentro de la misma etapa de dependencia. [US1], [US2] y [US3] identifican historias. Las pruebas nuevas se derivan de los escenarios de aceptación y del plan de verificación.

## Fase 1 — Preparación compartida

- [X] T001 [P] Añadir una versión compatible de OkHttp y las dependencias de prueba necesarias en `app/build.gradle.kts`, manteniendo las versiones de SDK.
- [X] T002 [P] Declarar INTERNET en `app/src/main/AndroidManifest.xml` y conservar la configuración TLS predeterminada del sistema.

## Fase 2 — Base común

- [X] T003 [P] Definir el modelo de ajustes y su validación en `app/src/main/java/com/example/wearg7/nightscout/NightscoutSettings.kt`. «URL HTTPS con host, sin credenciales embebidas, consulta ni fragmento. Se admite prefijo de ruta. Token obligatorio para habilitar.»
- [X] T004 [P] Implementar el transporte en `app/src/main/java/com/example/wearg7/nightscout/NightscoutTransport.kt` con llamadas cancelables, presupuesto monotónico total de 15 s y plazo restante por llamada, sin redirecciones, caché, autenticadores automáticos, reintentos ni logs HTTP. Mantener el prefijo de ruta, codificar el token como segmento, limitar cuerpos y cerrar respuestas.
- [X] T005 Implementar el almacén y el estado efectivo compartidos en `app/src/main/java/com/example/wearg7/nightscout/NightscoutSettingsStore.kt`. «Guardado cifrado y atómico. Ausencia o error de lectura implica envío inactivo.» Conservar los últimos ajustes válidos si falla un cambio. La revisión «Cambia al publicar nuevos ajustes o borrar. Invalida llamadas y JWT de una revisión anterior.»
- [X] T006 Implementar el intercambio GET v2 y la validación de token, iat y exp en `app/src/main/java/com/example/wearg7/nightscout/NightscoutAuth.kt`. Diferenciar 401 de 404 y mantener el JWT en «Memoria de proceso por revisión. Renovar antes de usar si caducó. Ante rechazo invalidar para la siguiente lectura, sin reenviar la actual. La prueba hace un intercambio independiente.»

## Fase 3 — US1. Recibir las mediciones en Nightscout (P1)

**Objetivo** — Publicar una vez por evento admitido, también con la pantalla apagada.

**Prueba independiente** — Inyectar ajustes habilitados en la prueba de integración. Verificar un POST por lectura inicial y periódica, valor original para «BAJO», cero POST ante repeticiones y continuidad al fallar la red. Completar SC-001 y SC-004 en el reloj según la guía.

- [X] T007 [P] [US1] Escribir pruebas de POST en `app/src/test/java/com/example/wearg7/nightscout/NightscoutHttpTest.kt` para campos, confirmación 201, deduplicación explícita, 403, respuesta ambigua, redirección, vencimiento y ausencia de reenvío.
- [X] T008 [P] [US1] Escribir pruebas de entrega en `app/src/test/java/com/example/wearg7/nightscout/NightscoutPublisherTest.kt` para BAJO, duplicados, integración inactiva, cambio de revisión, liberación de protección de CPU, fallos aislados y ausencia de recuperación histórica. Cubrir los puntos de admisión inicial y periódica en `app/src/test/java/com/example/wearg7/protocol/NightscoutAdmissionTest.kt`. Verificar que reanudar el seguimiento o cambiar los ajustes conserva el marcador para el mismo sensor y que volver a recibir la lectura no genera otro POST. Con un reloj simulado, demorar el inicio de la operación de red y verificar que dispone solo del tiempo restante de los 15 segundos contados desde la admisión. Si el plazo vence antes de iniciar la red, comprobar que no se abre ninguna llamada. Si vence con una llamada activa, comprobar que se cancela. En ambos casos, verificar que no queda retenida la protección de CPU.
- [X] T009 [P] [US1] Conservar el entero original en `app/src/main/java/com/example/wearg7/glucose/GlucoseReading.kt` y poblarlo en `app/src/main/java/com/example/wearg7/glucose/GlucoseAdmissionPolicy.kt`. «Solo se forma desde una lectura admitida. Rango actual 14–501 mg/dL. Entre 14 y 39 se conserva el número y la pantalla sigue mostrando «BAJO». Convertir la hora a época Unix en ms.»
- [X] T010 [P] [US1] Implementar POST v3 en `app/src/main/java/com/example/wearg7/nightscout/NightscoutEntries.kt` con cuerpo de un solo uso y solo type, sgv, units, date y app. Interpretar 201 con identificador, 200 con deduplicación explícita, rechazos y resultado indeterminado según el contrato.
- [X] T011 [US1] Implementar el publicador cancelable de proceso en `app/src/main/java/com/example/wearg7/nightscout/NightscoutPublisher.kt`. Capturar la configuración al admitir, serializar la autorización de intentos con los cambios de revisión y cancelar llamadas invalidadas. Aplicar «Memoria de proceso, acotada al sensor vigente. Mantener el marcador al reanudar seguimiento o cambiar ajustes. Reiniciar al sustituir el sensor. La supresión cubre la continuidad observable dentro del proceso. Registrar también con el envío inactivo. Nunca incluir este marcador en el cuerpo ni en registros.» Usar clave de continuidad, tiempo del sensor y secuencia. Terminar en confirmado, rechazado, cancelado o indeterminado. Liberar cuerpo y protección temporal de CPU al finalizar, sin cola persistente.
- [X] T012 [P] [US1] Entregar el evento desde la rama de lectura inicial admitida en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt` e inyectar el publicador compartido desde `app/src/main/java/com/example/wearg7/MainViewModel.kt`. Excluir cancelaciones, rechazos y eventos de presentación.
- [X] T013 [P] [US1] Entregar el evento tras la aceptación en `app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt` y conectar el mismo publicador en `app/src/main/java/com/example/wearg7/service/G7ConnectionService.kt`. Excluir la semilla y aislar la operación HTTPS del trabajo BLE.

## Fase 4 — US2. Configurar Nightscout desde el reloj (P1)

**Objetivo** — Guardar, activar, desactivar y borrar desde WearG7.

**Prueba independiente** — Usar un transporte simulado. Guardar, reabrir, comprobar el estado y el token oculto, desactivar y borrar. Tras desactivar o borrar, comprobar cero intentos en dos nuevas lecturas (SC-003).

- [X] T014 [US2] Escribir pruebas de validación, estado inicial, persistencia, errores de guardado, borrado y publicación de revisiones en `app/src/test/java/com/example/wearg7/nightscout/NightscoutSettingsTest.kt`.
- [X] T015 [US2] Implementar borrador, guardado explícito, activación y borrado en `app/src/main/java/com/example/wearg7/nightscout/NightscoutSettingsViewModel.kt` y los controles en `app/src/main/java/com/example/wearg7/ui/NightscoutSettingsScreen.kt`. Aplicar «Estado efímero. Token oculto y excluido del estado serializado de la interfaz. La prueba usa una copia independiente.» Mostrar una acción de recuperación para errores.
- [X] T016 [US2] Añadir el acceso y retorno a «Nightscout» en `app/src/main/java/com/example/wearg7/ui/G7App.kt` y conectar el almacén compartido desde `app/src/main/java/com/example/wearg7/MainActivity.kt`. Mantener el ciclo de adquisición y el acuse de presentación inicial al navegar.

## Fase 5 — US3. Probar la conexión (P1)

**Objetivo** — Confirmar autenticación y permiso para crear mediciones con los datos del formulario.

**Prueba independiente** — Desde el formulario sin guardar, probar tokens de escritura, de solo lectura e inválido en una instancia de pruebas con lectura pública. Verificar resultados distintos en 15 s y cero entradas nuevas (SC-002).

- [X] T017 [US3] Escribir pruebas del intercambio y del estado v3 en `app/src/test/java/com/example/wearg7/nightscout/NightscoutHttpTest.kt` para los tres tokens, 404, acceso anónimo permitido, permisos ausentes o mal formados, red caída y plazo total. Afirmar que se usan solo GET.
- [X] T018 [US3] Implementar la comprobación en `app/src/main/java/com/example/wearg7/nightscout/NightscoutConnectionTestClient.kt`. Exigir rechazo del estado anónimo y, con JWT nuevo, interpretar el permiso c de result.apiPermissions.entries. Distinguir mapa válido sin permiso de respuesta no verificable. Usar los estados «En curso, confirmado, URL inválida, inaccesible, incompatible, token rechazado, permiso insuficiente o sin confirmar». Excluir texto arbitrario del servidor.
- [X] T019 [US3] Integrar «Probar conexión» en `app/src/main/java/com/example/wearg7/nightscout/NightscoutSettingsViewModel.kt` y `app/src/main/java/com/example/wearg7/ui/NightscoutSettingsScreen.kt`. Probar una copia del borrador, mostrar progreso, limitar a una prueba simultánea y cancelar o descartar resultados si cambia. Conservar los ajustes guardados y el estado de activación. Con una respuesta demorada, pulsar «Probar conexión» y cambiar la URL o el token mientras la prueba está en curso. Verificar que el resultado anterior no aparece y que los ajustes guardados y el estado de activación conservan sus valores.

## Fase 6 — Verificación transversal

- [X] T020 Ejecutar `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug` desde la raíz y registrar resultados en `specs/018-envio-nightscout/quickstart.md`. Revisar aislamiento de fallos, liberación de recursos y ausencia de secretos, lecturas y URL completas en diagnósticos.
- [ ] T021 Ejecutar los escenarios físicos y registrar evidencia en `specs/018-envio-nightscout/quickstart.md`, con tres lecturas consecutivas, pantalla apagada, disponibilidad de red en Doze, accesibilidad táctil, estado de carga y recuperación. Registrar como pendiente cualquier escenario sin evidencia física.

## Dependencias y orden

- T001 y T002 → base compartida. T003 → T005 y T004 → T006.
- Base → US1 y US2. US1 se prueba con ajustes inyectados y US2 con transporte simulado. US3 usa la base y el formulario de US2. El botón se puede comprobar sin US1.
- En US1, T007 y T008 preceden a los cambios que verifican. T009 y T010 → T011 → T012 y T013.
- En US2, T014 → T015 → T016. En US3, T017 → T018 → T019. T019 requiere T015. T020 y T021 siguen a la integración de las tres historias.

## Ejemplos de trabajo en paralelo

- **US1** — Preparar las pruebas de contrato y entrega (T007 y T008) en archivos distintos. Después, trabajar en el modelo de lectura y el POST (T009 y T010). Con el publicador disponible, conectar las dos rutas de admisión (T012 y T013).
- **US2** — T014 puede avanzar mientras se prepara T007 de US1, tras la base. T015 y T016 son secuenciales.
- **US3** — Las pruebas HTTP de T017 se pueden preparar tras T006 en paralelo con T014 de US2. Integrar T019 cuando estén listos el cliente y el formulario.

## Estrategia de implementación

Validar primero US1 con ajustes inyectados. Incorporar US2 para que el envío se pueda habilitar desde el reloj y US3 para verificar la conexión desde el formulario. El MVP entregable al usuario incluye las tres historias P1. Ejecutar la comprobación física antes de declarar operativo el envío en segundo plano.
