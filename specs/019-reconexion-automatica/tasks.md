# Tareas

## Historia 1 — Recuperar el sensor tras un corte prolongado

- [x] T001 [US1] Programar ventanas posteriores en app/src/main/java/com/example/wearg7/protocol/PeriodicGlucoseCoordinator.kt.
- [x] T002 [US1] Mostrar la reconexión en app/src/main/java/com/example/wearg7/ui/PeriodicGlucoseScreen.kt.
- [x] T003 [US1] Verificar transición, plazos y cancelación en app/src/test/java/com/example/wearg7/protocol/PeriodicRecoveryTest.kt.
- [ ] T004 Verificar el escenario físico de specs/019-reconexion-automatica/spec.md.

## Verificación

Pasaron las 395 pruebas unitarias y el ensamblado debug con Gradle sin red. ADB no detectó ningún reloj. Queda pendiente verificar la reconexión con pantalla apagada y sensor real.
