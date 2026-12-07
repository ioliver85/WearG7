# Modelo de datos — Seguimiento recuperable

## Intención persistida

| Campo | Reglas |
|---|---|
| Versión | Registro de esquema conocido. Un registro ilegible o incompatible impide la recuperación automática. |
| Modo | Inactivo, Activo o Pausado. Ausencia inicial equivale a Inactivo. |
| Referencia de emparejamiento | Identidad opaca de la publicación de credenciales aceptadas. Obligatoria para Activo. Pausado heredado admite referencia ausente hasta que el usuario reanude y se valide el emparejamiento actual. |

Migrar `paused=true` a Pausado heredado y el valor ausente o falso a Inactivo. Si hay registro nuevo ilegible y una pausa heredada legible, prevalece la pausa. Evitar dos fuentes activas mediante escritura atómica de la migración. Nunca inferir intención activa de la mera presencia de credenciales. Validar la referencia contra el registro confirmado efectivamente seleccionado tras recuperar credenciales, incluido un eventual recurso al candidato anterior.

## Transiciones

| Evento | Cambio duradero y condición |
|---|---|
| Primera activación | Inactivo → Activo tras validar el destino confirmado y promover el servicio. Si no se guarda, terminar el arranque recuperable y mostrar el fallo. |
| Pausa | Bloquear admisiones en memoria, invalidar generación, cancelar recursos y guardar Pausado. Confirmar en UI tras escritura y limpieza. Ante fallo, mostrar el fallo y permitir reintento. |
| Reanudación explícita | Pausado → Activo tras promoción, validación y confirmación de escritura. Un fallo previo a la confirmación conserva Pausado. Si el proceso muere tras la confirmación duradera, restaurar Activo. |
| Recuperación automática | Activo se conserva. La promoción y adquisición vuelven a validar intención y asociación antes de BLE. |
| Bluetooth apagado con permisos concedidos | Activo se conserva. En memoria, el servicio promovido espera ON sin actividad BLE, alarmas de lectura ni bloqueos de CPU. Al recibir ON, revalida la admisión. |
| Otros impedimentos o pérdida del proceso | Se conserva el estado guardado. La recuperación futura vuelve a verificar las condiciones. |
| Retirada, sustitución o parada deliberada | Invalidar la sesión y eliminar la intención activa antes de permitir otra vinculación. Una referencia desfasada no habilita un nuevo sensor aunque coincida su dirección. |

Serializar las escrituras y las transiciones bajo el propietario de sesión. Tras cada espera asíncrona, comprobar identificador de entrega, generación e intención antes de escanear, cambiar la UI o publicar resultados. Una escritura de reanudación anterior no puede prevalecer sobre una pausa confirmada. Una renovación confirmada por el seguimiento propietario del mismo sensor actualiza la asociación bajo el mismo arbitraje. Si se interrumpe la actualización, la discrepancia impide la recuperación automática.

## Sesión y lecturas en memoria

La entrega distingue primera activación, reanudación explícita y recuperación automática. Las dos últimas usan exclusivamente credenciales aceptadas del mismo destino. La sesión mantiene generación, estado visible, propiedad del servicio y recursos. La recuperación en proceso nuevo empieza sin lectura ni tendencia. Las lecturas válidas conservan la marca del sensor y su antigüedad. Una lectura retenida alcanza el estado desactualizado a los diez minutos. Nightscout recibe únicamente lecturas nuevas que superan la admisión existente.
