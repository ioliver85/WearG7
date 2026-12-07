# Modelo de datos y estados

## JourneyContext (en memoria)

- journeyId: generación única del recorrido.
- target: RecoveryTarget opcional, fijado una sola vez al seleccionar Unique.
- pairingCode: código temporal, no serializable, no incluido en toString/logs. Su copia para ejecución se descarta al terminar; no se promete borrado físico de String JVM. La edición existente solo queda disponible fuera del recorrido.
- prerequisites: estado actualizado de permisos/Bluetooth/ubicación.
- reservationOwned: una reserva CredentialWriter desde admisión hasta terminal.
- activeSessionGeneration: cambia por intento y se invalida al cancelar.
- recovery: ciclo opcional; no se crea antes de un corte elegible.

## RecoveryTarget

- endpointKey: dirección BLE observada, solo memoria y presentación redactada.
- createdInJourney: recorrido al que pertenece.

Inmutable durante el recorrido. No usa nombre, código ni RSSI. Cada conexión requiere una observación nueva con la misma key y handle coherente. Dirección distinta nunca es actualización del objetivo. No proporciona identidad física criptográfica.

## RecoveryCycle

- cycleId / journeyId / target.
- disconnectedAtElapsedMs: primer corte involuntario observado.
- deadlineElapsedMs = corte + 600000.
- attemptsStarted: entero 0..3; no incluye intento inicial del usuario.
- nextAttemptAtElapsedMs: corte+5000 para el primero; finalización con limpieza del intento previo +15000/+30000 para los siguientes.
- phase: Waiting, Attempting, WaitingReading o terminal.
- terminal: Recovered, Exhausted, Cancelled, InterventionRequired; inicialmente ausente.
- lastFailure: diagnóstico cerrado de fase/categoría, sin texto remoto ni datos personales.

Un terminal se fija una vez. now >= deadline prohíbe iniciar o admitir éxito. Una sesión cuyo callback de corte coincide con éxito ya admitido no crea ciclo. Si compiten eventos, el árbitro de recorrido comprueba cancelación/terminal/tiempo antes de publicar; un terminal ya asentado no se reemplaza.

## SessionAttemptResult

Unión implementada: ReadingReceived(presentation), Failed(failure,observedElapsedMs), Cancelled, StoragePending, AdmissionBlocked. El objetivo conocido permanece en el contexto propietario, y la publicación incierta es la variante explícita StoragePending, sin duplicar ambos campos en Failed. AuthenticationOnly conserva únicamente la regresión de autenticación aislada cuando receiveGlucose=false; no acredita recuperación.

No se infiere resultado por pantalla ni por AttemptCompletion.AuthenticationAccepted. El fallo conserva fase original y momento del corte antes de cleanup. ReadingReceived requiere confirmación de solicitud y mensaje actual válido de la sesión, además de aceptación/guardado.

## RecoveryPresentation

Fase, índice siguiente/actual 1..3, máximo 3, instante del próximo intento, causa y acción. Durante una pausa se muestra el índice del próximo intento, no un intento ya consumido. No contiene dirección ni claves. Lectura exitosa usa FirstGlucosePresentation existente; candidatos del intento cortado se descartan.

## Transiciones

| Origen | Evento | Destino / efecto |
| --- | --- | --- |
| Inicial | Unique | Fijar objetivo; continuar sesión |
| Inicial con objetivo | Corte involuntario y almacén resuelto | Waiting 1, plazo desde corte |
| Waiting n | Instante debido, requisitos válidos, restante >0 | Incrementar contador; Attempting n |
| Attempting n | Aceptación y publicación confirmadas | WaitingReading n |
| Sesión del ciclo | Lectura válida antes de deadline | Recovered, cerrar sesión y liberar recorrido |
| Sesión del ciclo | Fallo recuperable, n<3 y tiempo disponible | Limpiar sesión; Waiting n+1 |
| Sesión del ciclo | Tercer intento con fallo recuperable, sin otro terminal ni guardado incierto | Exhausted |
| Cualquier fase del ciclo | Deadline sin terminal previo ni publicación incierta | Exhausted |
| Cualquier fase | Cancelación / onStop / onCleared | Cancelled; sin reanudación |
| Cualquier fase | Fallo no elegible, incluso en intento 3 | InterventionRequired |
| Cualquier fase | Guardado pendiente o incierto, incluso en intento 3 o al vencer | InterventionRequired en ciclo; conservar StoragePending y bloqueo de almacenamiento en presentación |
| Terminal | Evento tardío | Ignorar para recorrido/lectura; publicación final puede resolver históricamente |

El contador nunca transforma un rechazo o fallo no recuperable en agotamiento. Antes de asignar Exhausted se comprueba terminal previo y estado de publicación; StoragePending conserva su diagnóstico y bloqueo aunque la causa de salida sea cancelación o vencimiento. Esto no reanuda el ciclo ni cambia un terminal ya asentado.

## Persistencia

Sin entidades persistentes nuevas ni migraciones. La publicación cifrada existente sigue conservando material aceptado según su contrato. Liberar recorrido no cancela un trabajador final ya iniciado ni elimina su bloqueo. Ningún ciclo sobrevive a reinicio de proceso.
