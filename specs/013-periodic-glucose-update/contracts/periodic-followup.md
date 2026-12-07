# Contrato de seguimiento e interfaz

## Entrada y activación

El coordinador recibe semilla validada, reloj monotónico, runner dirigido y ámbito cancelable. Se activa una sola vez por generación después del doble hito descrito en plan.md. Hasta entonces UI, eventos y llamadas del recorrido inicial conservan comportamiento actual. El ack solo confirma presentación; no valida datos ni cambia autenticación.

## Puerto de sesión posterior

run(target, code, prerequisites, generation, remainingBudget) devuelve candidato o fallo una vez terminada limpieza. No expone GATT a UI. Adquiere/libera una reserva, busca únicamente target, ejecuta SessionAttempt existente en modo Recovery y respeta presupuesto exterior. No realiza recuperación interna ni selección libre. StoragePending conserva prioridad y no permite otro intento.

Candidate no equivale a lectura nueva: el coordinador exige Freshness.Current y avance de tiempo de sensor y secuencia respecto a latestReading. Una respuesta no admitida conserva último dato; se trata como sin avance y entra en recuperación acotada.

## Salida para usuario

Tras la activación, mostrar la glucosa en mg/dL, la [diferencia entre lecturas](../../017-tendencia-cinco-minutos/spec.md) o su ausencia, la antigüedad y el estado del seguimiento en español. Marcar la lectura como desactualizada desde diez minutos. Reservar «Recepción finalizada» para la pantalla de primera lectura.

Detener seguimiento conserva el último dato y cancela futuras adquisiciones. No reutiliza la acción actual stop que descarta lectura. Recuperación manual usa el recorrido actual cuando sea posible; permisos/Bluetooth se resuelven mediante acciones existentes. No cambia pantalla de código ni fases anteriores a primera medición.

La verificación de latencia de una actualización posterior empieza al admitir el candidato y publicar el nuevo estado periódico. Termina cuando la pantalla presenta esa misma lectura. La evidencia de aceptación conserva solo la duración relativa y el resultado por ciclo.

## Cancelación y seguridad

Generación y endpoint deben coincidir antes de aceptar resultados o señales UI. Invalidar generación antes de cancelar. Esperar cleanup antes de nueva reserva. No notificaciones, servicios, arranque automático, datos personales en logs ni protocolos externos nuevos. El intercambio G7 permanece el existente; esta funcionalidad solo modifica su invocación posterior.
