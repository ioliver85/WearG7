# Contrato de presentación y acciones — NEXT-02

Revisión2026-11-02. Diseño para T137/T138; no acredita UI implementada. Complementa [autenticación](sensor-authentication.md), [publicación](credential-publication.md) y [modelo](../data-model.md).

## Estados observables

| Estado de producto | Mensaje orientativo | Acciones e invariantes |
| --- | --- | --- |
| Recuperación inicial | Comprobando el guardado anterior | Conectar/reintentar deshabilitados hasta recuperar; permitir salir. No muestra autenticación actual. |
| Disponible sin aceptación actual | Código del sensor | Conectar con prerrequisitos existentes. Un registro histórico no lleva a éxito. |
| Intercambio/verificación | Autenticando con el sensor | Cancelar; conservar fase legible y plazo global. |
| AES/aceptación pendientes | Esperando confirmación del sensor | Cancelar; clave local no equivale a aceptación. |
| Vínculo pendiente | Confirma la vinculación en el reloj | Cancelar espera; diálogo sigue bajo control del sistema/usuario. |
| Aceptación actual, guardado en curso | Autenticación aceptada. Guardando… | Aceptación y guardado distinguibles; aún no éxito completo. Cancelar espera. |
| Éxito completo | Autenticado. Guardado confirmado | Solo aceptación actual, vínculo y recibo a tiempo; sin navegar a glucosa ni afirmar conexión permanente. Nueva conexión cuando se libere sesión. |
| Terminal StoragePending | Guardado pendiente de comprobar | Salir libremente. Conectar/reintentar deshabilitados con causa hasta resolución verificable; sin cola ni temporizador de reintento automático. |
| Resolución posterior confirmada | Guardado anterior confirmado | Información histórica separada; terminal anterior no cambia a éxito completo y nueva sesión no queda autenticada. Conectar tras liberar admisión. |
| Recuperación del previo | Se ha recuperado el guardado anterior | Describir estado histórico, nunca aceptación actual; nueva conexión si recuperación verificable libera admisión. |
| Resultado no verificable | No se puede comprobar el guardado anterior | Salir; mantener bloqueo sin borrar para desbloquear ni prometer tiempo de resolución. |
| Fallo comprobado antes de escritura final | No se pudo completar el guardado | Fase/causa y recuperación manual cuando admisión permita; sin éxito. |
| Cancelación antes de inicio final | Conexión cancelada | Entrada editable al liberar sesión; ninguna nueva escritura final. |
| Error remoto/plazo/conexión | Causa comprobada o desconocida y fase | Recuperación del contrato de autenticación; si hay publicación incierta, prevalece pendiente para admisión/guardado sin ocultar causa estructural. |

## Propiedad y acciones

MainViewModel observa estado del proveedor de proceso y de su sesión. UI recibe un modelo sin códigos remotos, bytes, claves, referencias durables ni identificadores. Componer esos ejes no debe convertir PublicationResolution.Confirmed en AuthenticationTerminal.Succeeded. No persistir PIN al recrear proceso ni presentar contenido histórico como sesión actual.

Conectar, reintentar y acciones procedentes de permisos usan la misma reserva global; deshabilitar un botón no sustituye la guardia en el dominio. Salir/onStop/onCleared cierran sesión y observación sin esperar escritura final. Un ViewModel nuevo observa pendiente/resolución del proveedor existente. Al reiniciar proceso, primero recuperación durable, después admisión.

## Comprobación

T137: mapeos exhaustivos y acciones para todos los estados; cero éxito por clave local, legado, bond aislado, pendiente o resolución histórica. T130/T132/T139: recreación durante E/S retenida, un propietario/trabajador, cero admisión/cola y reintento tras resolución. T140: carga, vínculo, aceptación, guardado, pendiente, error y resolución en192/227dp; texto español, desplazamiento, acciones≥48dp y salida visible≤2s. Los tests de mapeo no acreditan tamaño táctil ni latencia física.
