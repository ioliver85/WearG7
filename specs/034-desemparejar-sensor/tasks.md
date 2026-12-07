# Tareas: Desemparejar sensor

## Preparación

- [x] T001 Revisar restauración, pausa, publicación cifrada y configuración en `app/build.gradle.kts` y `specs/034-desemparejar-sensor/plan.md`.

## US1. Olvidar un sensor

- [x] T002 [US1] Cubrir borrado, recuperación, fallo de escritura e invalidación de caché en `app/src/test/java/com/example/wearg7/storage/CredentialPublicationStoreTest.kt`.
- [x] T003 [US1] Cubrir cierre, bloqueo y reintento de la sesión activa o pausada en `app/src/test/java/com/example/wearg7/protocol/FollowupForgetTest.kt`.
- [x] T004 [US1] Implementar borrado duradero y serializado en `app/src/main/java/com/example/wearg7/storage/AuthenticationProcessProvider.kt` y su backend.
- [x] T005 [US1] Orquestar parada, cancelación y limpieza en `app/src/main/java/com/example/wearg7/service/FollowupSessionStore.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt`.
- [x] T006 [US1] Añadir acción, confirmación, resultado y acceso a Bluetooth en `app/src/main/java/com/example/wearg7/ui/G7App.kt` y `app/src/main/java/com/example/wearg7/MainActivity.kt`.

## Verificación

- [x] T007 Ejecutar pruebas y ensamblado y registrar resultados en `specs/034-desemparejar-sensor/validation.md`.
- [ ] T008 Ejecutar los pasos físicos de `specs/034-desemparejar-sensor/quickstart.md`.
