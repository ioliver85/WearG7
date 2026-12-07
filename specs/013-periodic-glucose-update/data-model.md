# Modelo de datos

Todo es efímero en memoria; no hay migraciones.

| Entidad | Campos | Reglas |
| --- | --- | --- |
| FollowupSeed | generation, target: RecoveryTarget, firstReading: ValidatedReading | Solo del recorrido completado; endpoint capturado, sin identificadores en toString/logs |
| PresentationAck | generation, attemptId, sensorMeasurementSeconds, sequence | Coincide exactamente con primera lectura dibujada; idempotente; no inicia sin cleanup inicial |
| PeriodicGlucosePresentation | generation, phase, latestReading, nextDueElapsedMs, detail/recovery | latestReading obligatorio; se cambia atómicamente solo por lectura admitida |
| ReadingIdentity | endpoint, sensorMeasurementSeconds, sequence | Igualdad/retroceso rechaza; ambos contadores estrictamente crecientes según política actual |
| RecoveryCycle | deadlineElapsedMs, attemptsStarted, nextAttemptAtElapsedMs | deadline = inicio de incidencia + 600000; máximo 3 intentos adicionales; mensajes no renuevan |
| FollowupResult | Candidate / NoProgress / Failed / StoragePending / Cancelled | Candidate pasa filtro externo antes de publicarse; no se imprime payload |

ValidatedReading existente conserva attemptId, glucoseMgDl, trendRate opcional, measuredAtEstimate, receivedAt, receivedElapsedMs, ageAtReceptionMs, sensorMeasurementSeconds y sequence. No cambiar su constructor ni admisión inicial. El tiempo civil es informativo; agenda y antigüedad usan reloj monotónico común.

## Transiciones

Inactivo → Esperando solo tras job inicial finalizado + ack válido + host visible.
Esperando → Adquiriendo cuando vence nextDueElapsedMs.
Adquiriendo → Esperando al recibir candidato válido posterior, recalculando agenda.
Adquiriendo → Recuperando por fallo recuperable, silencio o sin avance.
Recuperando → Esperando solo por lectura posterior; → Detenido al agotar presupuesto o por fallo no recuperable.
Cualquier estado posterior → Detenido al cancelar, ocultar, revocar permisos o finalizar propietario; invalidar generación antes de cancelar jobs.
Detenido no transiciona por callbacks tardíos ni por volver a pantalla. Un nuevo inicio manual crea otra generación y sigue el recorrido inicial existente.

La lectura permanece con sus tiempos originales en todas las transiciones sin nuevo dato. Stale desde age >= 600000; si no es calculable, vigencia desconocida. La tendencia ausente no hereda la anterior. No se extrapolan mediciones ni se recuperan huecos históricos.
