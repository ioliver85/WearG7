# Especificación: recuperar emparejamiento G7

**Fecha**: 2026-11-04. **Rama**: main. **Estado**: especificado para corrección solicitada por el propietario.

## Escenarios de usuario y pruebas

### US1 — Reconectar conservando vínculo y clave confirmada (P1)

Como usuario quiero actualizar la app y volver a leer sin rehacer innecesariamente el emparejamiento.
Aceptación: si existe vínculo Android y credencial previamente aceptada del mismo endpoint, comprobar token, aceptación remota y vínculo con esa clave antes de admitir una nueva lectura. La mera existencia de credencial nunca equivale a autenticación.
Prueba independiente: transporte sintético que acepta clave guardada, rechaza comandos de rondas y entrega desafío/aceptación válidos.

### US2 — Recuperar estados discrepantes (P1)

Si la autenticación de la clave guardada falla o se han perdido datos/vínculo, quiero recuperar mediante nueva sesión al mismo sensor.
Aceptación: invalidar copia reutilizable rechazada, cerrar completamente GATT y crear sesión con material nuevo; con ausencia de clave o vínculo ir directamente a J-PAKE. Máximo tres reintentos y diez minutos, cancelables. Un fallo de prueba J-PAKE, permisos o publicación incierta no permite esta recuperación. No cambiar de sensor.
Prueba independiente: primera sesión rechazada, segunda dirigida válida; y cuatro sesiones que fallan sin bucle ilimitado.

### Casos límite

Desinstalación, olvidar vínculo, credencial legacy sin confirmar, otro endpoint, clave alterada o respuesta ajena, cancelación en espera y persistencia pendiente. Sin borrado global de Bluetooth, reinicio del sensor ni aceptación de hashes incorrectos.

## Requisitos

- FR-001: Reutilizar exclusivamente credenciales RemoteAccepted seleccionadas por recuperación cifrada existente, del mismo endpoint, con vínculo Android Bonded.
- FR-002: Comprobar nuevamente token AES, aceptación remota y vínculo en cada conexión; publicación cifrada existente y primera recepción solo después de autenticación comprobada.
- FR-003: Con credencial/vínculo ausente ejecutar J-PAKE completo existente; no reconstruir claves perdidas ni probar valores alternativos.
- FR-004: Ante discrepancia local del token, rechazo remoto de una credencial reutilizada o solicitud explícita de renovar autenticación, invalidar copia reutilizable local del endpoint y terminar conexión; permitir recuperación dirigida con máximo tres reintentos/600000 ms, sin ampliar plazo por mensajes.
- FR-005: Cancelar libera conexión/reserva y detiene reintentos. Prueba inválida, código con formato inválido, permisos, errores de almacenamiento o publicación incierta exigen intervención.
- FR-006: Mantener implementación 013 de mediciones periódicas; sus sesiones posteriores usan la misma recuperación y validaciones, con límites ya definidos.
- FR-007: No imprimir secretos ni persistir nueva información sensible. No eliminar registros de credenciales, datos de app, vínculo Bluetooth ni datos del sensor automáticamente.

## Criterios de éxito

- SC-001: Pruebas diferencian ruta con clave/vínculo de ruta J-PAKE y nunca reutilizan credencial de otro endpoint, legacy o sin vínculo.
- SC-002: Clave equivocada no produce aceptación/publicación/lectura; la sesión rechazada cierra antes de siguiente conexión. Recuperación termina dentro de tres reintentos/diez minutos.
- SC-003: Suite de regresión y compilación pasan; validar por separado reconexión/primera lectura y tres ventanas posteriores en hardware.

## Supuestos y evidencia

El propietario confirma desinstalación de app y retirada manual de vínculo entre pruebas. No se ha demostrado que eso sea la causa de TokenHashMismatch. Se autoriza corregir recuperación de emparejamiento, ampliando el alcance anterior que protegía todo el recorrido inicial. El receptor de glucosa y las matemáticas siguen fuera del cambio.

Referencia Juggluco d8233ce3fe18ae57031a670c0c23677426733830: onDescriptorWrite reutiliza clave solo si bonded/isAuthenticated; authenticate comprueba AES y resetCerts invalida claves locales y desconecta. dexResetKeys no envía un comando especial de reset remoto. Hay retirada de vínculo en ciertas ramas de Juggluco; no se traslada aquí porque no es necesaria para reutilización/cierre y no está demostrada como solución para el caso sin vínculo del usuario. No prometer recuperación real por pruebas sintéticas.
