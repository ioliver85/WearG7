# Modelo de datos del seguimiento periódico

## Lectura validada

Reutiliza `ValidatedReading`. Contiene glucosa en mg/dL, tendencia opcional, tiempo de medición y secuencia del sensor, tiempo monotónico de recepción y antigüedad calculada al recibir. La sesión mantiene una lectura, reemplazada solo si el objetivo coincide y la política vigente admite una medición posterior y vigente. Se descartan duplicados, retrocesos y respuestas inválidas. La vista marca desactualizada a partir de 600 000 ms y muestra antigüedad desconocida si el cálculo no es válido.

## Entrega inicial

Registro de un solo uso en memoria del proceso. Contiene identificador opaco único en el proceso, generación de origen, `FollowupSeed` (objetivo y primera lectura) y el contexto de autenticación ya usado por el runner. Solo se crea tras confirmación de dibujo, recepción válida y limpieza inicial. Se invalida si falla el arranque, el usuario cancela o se sustituye la generación. El contexto de autenticación se mantiene en memoria hasta detener o descartar la entrega.

## Sesión de seguimiento

| Campo | Regla |
| --- | --- |
| Identificador opaco | Único en el proceso. Una orden antigua solo afecta a su propia sesión. |
| Objetivo | `RecoveryTarget` asociado a la generación inicial. Se usa internamente para rechazar otro sensor. |
| Última lectura | Primera lectura o última posterior admitida. La instantánea detenida puede conservarla en memoria. |
| Fase | Pendiente de promoción, espera, adquisición, recuperación, detención en curso o detenida. |
| Agenda | Siguiente vencimiento monotónico. A lo sumo una alarma pendiente para la sesión. |
| Presupuesto de recuperación | Momento del fallo, plazo absoluto, intentos iniciados y próximo vencimiento. Se reinicia tras admitir una lectura válida. |
| Motivo y acción | Estado público de la sesión, sin revelar identificadores ni material de emparejamiento. |

### Transiciones

- Una entrega válida pasa de pendiente a espera solo al promocionar el servicio y confirmar los requisitos. Un fallo de arranque muestra detención y conserva la lectura.
- Espera pasa a adquisición al vencer la agenda. Una lectura admitida vuelve a espera con un vencimiento calculado desde esa medición.
- Un fallo recuperable pasa a recuperación. Una lectura admitida vuelve a espera. Agotar presupuesto o detectar un impedimento terminal inicia la detención.
- Detener invalida la sesión para publicar y cancela su trabajo. Al terminar la limpieza se permite una nueva entrega. El estado detenido conserva la última lectura sin credenciales hasta sustituirlo o finalizar el proceso.
- Recrear la actividad conserva el estado. Muerte del proceso implica perder el estado y las entregas; una acción o alarma residual no puede iniciar BLE.
