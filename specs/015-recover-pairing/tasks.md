# Tareas: recuperar emparejamiento

- [X] T001 Revisar referencia/código y documentar delta y límites en specs/015-recover-pairing/spec.md y plan.md.
- [X] T002 Añadir pruebas de copia/aislamiento/invalidación en app/src/test/java/com/example/wearg7/storage/ConfirmedCredentialCacheTest.kt antes de implementar caché.
- [X] T003 Añadir pruebas de ruta guardada validada y fallos con clave/endpoint/vínculo incorrectos en app/src/test/java/com/example/wearg7/protocol/SavedAuthenticationTest.kt.
- [X] T004 Añadir pruebas de recuperación dirigida tras mismatch y agotamiento/cancelación en app/src/test/java/com/example/wearg7/protocol/PairingRecoveryTest.kt.
- [X] T005 Implementar caché y publicación/recuperación seguras en app/src/main/java/com/example/wearg7/storage/ConfirmedCredentialCache.kt, CredentialWriter.kt y AuthenticationProcessProvider.kt.
- [X] T006 Implementar ruta de autenticación guardada y helper en app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt y PairingRecovery.kt sin omitir checks.
- [X] T007 Integrar helper, delegación y recuperación dirigida en app/src/main/java/com/example/wearg7/protocol/SessionAttempt.kt, G7StateMachine.kt, FollowupSessionRunner.kt y PeriodicGlucoseCoordinator.kt.
- [X] T008 Verificar proveedor cifrado y wrappers, suite completa/build y privacidad; registrar evidencia en specs/015-recover-pairing/validation.md.
- [ ] T009 Preparar APK identificada e instalar conservando datos si ADB está disponible; registrar SHA256/resultado en specs/015-recover-pairing/validation.md.
- [ ] T010 Comprobar con propietario autenticación/primera glucosa y tres ventanas físicas; mantener pendiente si no hay evidencia en specs/015-recover-pairing/validation.md.
