# Contrato del control en la pantalla de glucosa

| Situación | Estado visible | Acción |
| --- | --- | --- |
| Seguimiento | Presentación de glucosa habitual | «Pausar conexión» |
| Recuperación o reanudación con sesión activa | «Reconectando» | «Pausar conexión» |
| Confirmación abierta | «¿Pausar la conexión con el sensor?» | «Cancelar» o «Pausar conexión» |
| Limpieza de la pausa | «Pausando conexión» | Control temporalmente deshabilitado |
| Pausa confirmada | «Conexión pausada» | «Reanudar conexión» |
| Preparación de la entrega autorizada | «Reconectando» | Bloquear pulsaciones duplicadas hasta poder cancelar la entrega |
| Fallo al arrancar el servicio o guardar la reanudación | «Conexión pausada» y motivo del fallo | «Reanudar conexión» para reintentar |
| Bloqueo que requiere intervención | Mensaje de la causa | Acción de recuperación pertinente |

La acción principal de pausa o reanudación se implementa con el mismo botón y etiqueta accesible. Se mantiene alcanzable táctilmente en la pantalla circular, con desplazamiento cuando corresponda. En pausa y reconexión, la última lectura disponible conserva su antigüedad y tendencia y muestra la indicación de desactualización según el [modelo](../data-model.md). Si falta la lectura, siguen visibles el estado y la acción.

El diálogo también se abre desde la primera lectura. Abrirlo mantiene activas la recepción y la reconexión. «Cancelar» o cerrar el diálogo conserva el seguimiento. Confirmar cierra el diálogo e inicia la pausa.

Al reabrir la aplicación durante una pausa, se presenta el estado de glucosa pausado. Las respuestas genéricas de permisos y los eventos de fondo quedan sujetos a la intención de pausa. Desconectar el móvil corresponde a su propia aplicación.
