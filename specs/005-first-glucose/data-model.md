# Modelo de datos — Primera lectura

## Entidades

| Entidad | Campos | Invariantes |
| --- | --- | --- |
| FirstGlucoseAttempt | generation, sessionToken local opaco, startedElapsedMs, deadlineElapsedMs, terminal | No contiene nombre/MAC/PIN; deadline=start+120000; now>=deadline vence; terminal único |
| RawEgv | status, sensorSeconds, sequence, ageSeconds, glucoseBits, state, trendRaw, info | Solo mensaje de control completo admitido; no confundir decodificación estructural con validez |
| ValidatedReading | attemptId, glucoseMgDl, measuredAtEstimate, receivedAt, receivedElapsedMs, ageAtReceptionMs, trendRate opcional, sequence/sensorSeconds para orden local | Solo creada por política de admisión; edad no negativa, procedencia de sesión actual, sin predicción; representación textual redactada |
| FirstGlucosePresentation | phase, latestReading opcional, sensorAvailability, freshness, recovery | Resultado y vigencia separados; éxito no vuelve a espera; error no implica dato cero |

RawEgv es temporal y no se registra. Los valores reservados se conservan solo para validar el perfil y después se descartan. sessionToken identifica la instancia local, no la identidad remota. No persistir ninguna entidad de esta feature.

## Tiempo y orden

- Capturar elapsedRealtime y hora civil al ingresar el callback de control, no cuando el consumidor termine de procesarlo. Así una cola no rejuvenece datos.
- ageAtReceptionMs=ageSeconds*1000; estimatedMeasurement=receivedAt-ageSeconds. ageNow=ageAtReceptionMs+(elapsedNow-receivedElapsedMs).
- Vigencia: ageNow<600000 actual; igualdad desactualizada. Hora civil solo etiqueta estimada; un cambio de hora no altera edad ni deadline. Regresión monotónica/imposibilidad de estimar edad produce vigencia desconocida y no éxito.
- Aplicar la tabla de orden de contracts/first-glucose.md: m=sensorSeconds-ageSeconds; primer candidato válido fija (m,sequence). Solo m mayor Y sequence mayor avanzan; igualdad de ambos es duplicado; ambos no mayores con alguno menor son antiguos; signos opuestos o solo un componente mayor con el otro igual son contradicción no interpretable. No interpretar wrap/reset como avance ni actualizar referencia con descartes. SensorSeconds menor que edad o fuera del dominio respaldado se rechaza.
- Retener solo el candidato válido más reciente durante espera; nunca sustituir por uno anterior ni resetear su receivedElapsedMs por duplicado.

## Transiciones

Autenticación existente -> guardado confirmado -> PreparingGlucose -> WaitingForGlucose -> ReadingReceived.

PreparingGlucose y WaitingForGlucose comparten el mismo deadline. Waiting puede incluir un candidato antiguo o aviso de estado sin lectura. No son terminales ni renuevan plazo.

Terminales de FirstGlucoseAttempt: Received, TimedOut, Cancelled, Failed. Error/Cancel no altera el AuthenticationTerminal.Succeeded ya acreditado. Error posterior a Received no modifica ese resultado. La vigencia del resultado sigue envejeciendo, sin activar recepción.

Al iniciar otro intento se limpia presentación previa. Al abandonar pantalla o destruir proceso se descarta lectura. onStop cancela un intento activo; al volver no se reanuda automáticamente. Toda actualización comprueba generación y terminal bajo la misma exclusión que decide cancelación/éxito.

## Relaciones y capacidad

Una sesión -> un router -> una fase consumidora -> un intento de primera lectura -> como máximo un resultado final. Cola de sesión limitada a 32 notificaciones con límite de payload por canal; overflow es fallo terminal, sin cola secundaria ilimitada. No concatenar arbitrariamente mensajes control ni reutilizar PacketAssembler criptográfico.
