# Trazas de diagnóstico

## Especificación
Registrar búsqueda activa, detección, cierre y resultado de sesión en Logcat debug,
sin identificadores, PIN, claves, paquetes ni lecturas. Preservar el comportamiento.

## Plan
Reutilizar G7Logger. Añadir heartbeat de 30 segundos hijo del escaneo, cancelado
en finally. Registrar solo enums y contadores. Sin nuevas dependencias.
Cumple evolución incremental, estados explícitos, privacidad, verificación
proporcional y limpieza de recursos de la constitución.

## Tareas
- [x] Instrumentar escaneo y sesión.
- [x] Ejecutar pruebas y ensamblado debug.
- [ ] Comprobar trazas en reloj; pendiente de dispositivo.

## Consulta
`adb logcat -s WearG7:D '*:S'` o filtro `tag:WearG7` en Android Studio.
SCAN_ACTIVE indica solicitud abierta, sin demostrar actividad física de la radio.

Verificación 2026-11-03: `:app:testDebugUnitTest :app:assembleDebug` completado
correctamente. Revisión de trazas: solo nombres de estados, categorías, etapas,
duraciones y contadores; sin serializar objetos de conexión o excepciones.
No se añaden pruebas que repliquen mensajes de log: se ejecuta la suite existente
para comprobar regresiones. Validación de Logcat en reloj pendiente.
