# Contrato de interfaz del reloj

| Estado | Texto mínimo y acción |
| --- | --- |
| Pausa | «Reconectando», «Intento n de 3», «Próximo intento en X s», Cancelar |
| Búsqueda/conexión/autenticación | «Reconectando», intento n de 3, fase concreta, Cancelar |
| Espera de lectura | «Esperando lectura», contexto de recuperación n de 3, Cancelar |
| Lectura recuperada | Presentación de glucosa existente con valor, mg/dL y edad; no afirmar conexión continua |
| Agotamiento | «No se ha podido recuperar la conexión», motivo por límite de intentos o tiempo, Reintentar |
| Intervención | Motivo específico y acción vigente; sin aperturas automáticas de ajustes/permisos |
| Cancelación | «Reconexión cancelada», acción manual disponible salvo bloqueo de almacenamiento |
| Guardado pendiente | Mensaje/acciones existentes de 004; salida libre y nuevo intento bloqueado |

Cuenta atrás = techo(max(0, próximo instante - ahora)/1000); llegar a cero no lanza conexión desde UI. Tick <=1 s con pantalla activa. El dueño del recorrido publica fase y termina independientemente del tick. Nunca incluir dirección, código, clave ni tramas en textos diagnósticos.

La reserva Active del propio recorrido no debe ocultar Cancelar como si fuese admisión ajena bloqueada. MainViewModel sigue impidiendo nueva entrada manual mientras el recorrido existe; parar invalida el ciclo aunque esté en pausa. Abrir ajustes sale de primer plano y termina el recorrido; volver requiere acción manual.

Descartar datos parciales del intento cortado al entrar en recuperación; no mostrar un dato de otra sesión como actual. Tras éxito, mantener GlucoseScreen y envejecimiento existentes (desactualizada desde diez minutos); su cierre GATT no inicia otro ciclo.

Verificar redondos de 192/227 dp con textos largos, cuenta de tres intentos, espera, permiso y guardado pendiente. Scroll si es necesario; objetivos >=48 dp, sin recortes que oculten motivo o acción. Mapeos unitarios no sustituyen revisión visual/táctil.
