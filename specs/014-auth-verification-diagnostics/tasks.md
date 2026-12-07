# Tareas: diagnóstico de verificación G7

- [X] T001 Revisar referencia/código y documentar alcance en specs/014-auth-verification-diagnostics/research.md.
- [X] T002 Añadir pruebas de discrepancia local frente a rechazo remoto y de callback repetido procesado en app/src/test/java/com/example/wearg7/protocol/LocalVerificationDiagnosticTest.kt y bluetooth/CallbackAttributionTest.kt; comprobar fallo antes de cambios.
- [X] T003 Implementar evidencia y mensaje local en app/src/main/java/com/example/wearg7/protocol/AuthenticatedSessionResult.kt y ConnectionFailure.kt, y mapping en logging/DiagnosticMapping.kt.
- [X] T004 Añadir trazas de petición/respuesta/comprobación en app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt y eventos cerrados en logging/DiagnosticEvent.kt sin secretos ni nuevas operaciones.
- [X] T005 Corregir atribución de callbacks procesados en app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt y añadir regresión de callback no coincidente.
- [X] T006 Ejecutar regresiones, suite completa y assembleDebug y registrar resultados/privacidad en specs/014-auth-verification-diagnostics/validation.md.
- [ ] T007 Preparar APK diagnóstica identificada e instalar actualización sin borrar datos; registrar SHA256/resultado en specs/014-auth-verification-diagnostics/validation.md.
- [ ] T008 Comprobar autenticación y primera lectura física con acción manual del propietario y registrar metadatos en specs/014-auth-verification-diagnostics/validation.md. Si no se puede, mantener pendiente sin declarar el fallo resuelto.

- [X] T009 Corregir propagación de evidencia al motivo de JOURNEY_END en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt tras reproducirla en LocalVerificationDiagnosticTest.kt; validar test y compilar, sin cambiar control de conexión.
