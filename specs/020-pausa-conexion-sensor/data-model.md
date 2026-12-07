# Modelo de datos y estados

## Intención de seguimiento

Preferencia privada con valores habilitado y pausado. Si falta la preferencia en una instalación existente, el valor efectivo es habilitado. La pausa se carga antes de admitir trabajo y solo la acción de reanudar retira la pausa. Su finalidad es recordar la decisión del usuario entre procesos y reinicios. La intención se conserva hasta reanudar o borrar los datos de la app. Se aplica al seguimiento del sensor guardado. El destino, las claves y el PIN quedan fuera de esta preferencia.

## Sesión de seguimiento

Una generación de proceso y un identificador de entrega relacionan el destino de seguimiento, la ejecución y los eventos admitidos. Una entrega está pendiente, reclamada, en ejecución o terminada. La generación de reanudación se crea con el destino confirmado y, si está disponible para el mismo sensor, una lectura previa. Las entregas, acuses y resultados vencidos quedan descartados. La limpieza de la generación anterior termina antes de admitir otra.

## Lectura y tendencia

Se reutiliza `ValidatedReading` y la presentación en memoria. Se conservan hora, antigüedad y tendencia previa, si están disponibles. A partir de diez minutos se muestra desactualizada. La primera lectura válida y vigente tras reiniciar establece la referencia. Con referencia previa, la lectura debe avanzar en secuencia y tiempo bajo las reglas vigentes. La tendencia aplica la diferencia en mg/dL cuando ambos valores son numéricos.

## Transiciones

| Estado visible | Evento | Resultado |
| --- | --- | --- |
| Seguimiento o Reconectando | Pulsar «Pausar conexión» | Abrir la confirmación, con el seguimiento en curso |
| Confirmación abierta | Cancelar o cerrar | Cerrar el diálogo y continuar con el estado de seguimiento vigente |
| Confirmación abierta | Confirmar «Pausar conexión» | Bloquear admisión, persistir, invalidar y limpiar. Confirmar Pausada tras ambas operaciones |
| Pausando | Pulsación o callback tardío | Mantener la transición y rechazar trabajo de la generación cancelada |
| Pausada | Recreación o reinicio | Mostrar Pausada sin solicitar actividad BLE |
| Pausada | Reanudar | Preparar una única entrega autorizada con la pausa persistida y BLE bloqueado |
| Preparando reanudación | Servicio arrancado y promovido, con escritura verificada | Retirar la pausa y habilitar la búsqueda del destino confirmado |
| Preparando reanudación | Fallo de solicitud, promoción o escritura | Invalidar y limpiar la entrega, volver a Pausada con el motivo y ofrecer «Reanudar conexión». La pausa persiste tras reabrir |
| Reconectando | Lectura nueva admitida | Mostrar lectura y programar el seguimiento periódico |
| Reconectando | Ausencia o corte recuperable | Mantener recuperación dirigida por ventanas |
| Reconectando | Bloqueo que requiere intervención | Mostrar causa y acción de recuperación existente |
| Pausando | Error de escritura | Mostrar el error y permitir reintentar. Mantener la exclusión de sesiones durante la limpieza |
