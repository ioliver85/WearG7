# Tareas de reconexión del sensor vinculado

## US1 · Selección de ruta y lectura

- [x] T001 [US1] Probar la ruta vinculada, la ruta con anuncio y el respaldo por escaneo en `app/src/test/java/com/example/wearg7/protocol/FollowupSessionRunnerTest.kt`.
- [x] T002 [US1] Implementar la selección en `app/src/main/java/com/example/wearg7/protocol/FollowupSessionRunner.kt` y `app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt`.
- [x] T003 [US1] Abrir la conexión vinculada con el plazo calculado en `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt` mediante `ConnectionPorts.kt`.

## US2 · Terminación

- [x] T004 [US2] Probar vencimiento, cancelación y callback tardío en `app/src/test/java/com/example/wearg7/protocol/FollowupSessionRunnerTest.kt`.
- [x] T005 [US2] Esperar la liberación en `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt`, `G7GattClient.kt` y `app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt`.

## Verificación

- [x] T006 Ejecutar pruebas y ensamblar la APK. Registrar resultados y límites en `quickstart.md`.
- [ ] T007 Verificar con reloj y sensor físicos según `quickstart.md`.

T001 y T004 preparan los casos automatizados. T002 y T003 definen el recorrido que completa T005. T006 y T007 comprueban resultados independientes.
