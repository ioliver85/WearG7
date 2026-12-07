# Estado del aviso de búsqueda

El aviso usa una intención de búsqueda manual en memoria. El código de emparejamiento, los requisitos y la sesión pertenecen a sus estados existentes. El aviso no copia el código ni guarda información del otro dispositivo.

| Estado | Evento | Transición |
| --- | --- | --- |
| Sin aviso | Acción manual admitida o permiso concedido para una intención manual pendiente | Aviso visible, sin arrancar escaneo. |
| Aviso visible | Cancelar o volver atrás | Sin aviso. Se conserva el flujo de origen. |
| Aviso visible | Confirmar con requisitos vigentes | Se consume la intención y se admite como máximo una búsqueda. |
| Aviso visible | Confirmar con requisitos que ya no se cumplen | Se consume la intención y se aplica la recuperación existente. La siguiente búsqueda manual lista para arrancar requiere un aviso nuevo. |
| Aviso visible | Salida definitiva, edición del código o inicio de otra sesión que invalida la búsqueda | Sin aviso ni búsqueda iniciada por la intención anterior. |
| Aviso visible | Recreación de la Activity con el mismo ViewModel | Se conserva el aviso. |
| Sin aviso | Restauración de seguimiento, retorno de ajustes o permiso sin intención manual pendiente | Sin aviso. Se aplica el flujo existente. |

Las pulsaciones repetidas se ignoran tras consumir o descartar la intención. Si el proceso termina, el estado del aviso se pierde y se requiere una nueva acción manual.
