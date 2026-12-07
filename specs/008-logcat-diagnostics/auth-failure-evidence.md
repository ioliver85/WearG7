# Ampliación: evidencia del rechazo de autenticación

## Especificación
Mostrar FailureEvidence y canales esperado/recibido al rechazar un mensaje, para
distinguir WrongChannel, OutsideReceiveWindow, ExcessRoundData, RepeatedRound y
ReceiveQueueFull sin volcar datos. NONE significa ventana sin canal esperado;
UNKNOWN significa canal no reconocido, nunca su UUID. Ausencia de campo significa
que no existe evidencia de ese canal. Mantener todas las decisiones del protocolo.

## Plan
Añadir AUTH_FAILURE y campos tipados evidence/expectedChannel/receivedChannel al
contrato de diagnóstico. AuthenticationInbox conserva un snapshot de enums del
primer rechazo bajo su cerrojo, sin paquetes ni excepciones nuevas. El motor emite
el snapshot desde el catch de exchange, fuera del cerrojo y antes de la limpieza.
Para fallos sin snapshot emitir FailureEvidence disponible sin inventar canales.
Conservar etapa original de ConnectionFailure, que puede preceder a AUTH_ROUND1.
Sin dependencias ni cambios en recepción, selección, criptografía o almacenamiento.

## Verificación
Pruebas de canal incorrecto, ventana cerrada, exceso y cola llena; comprobar fallo
y evidencia existentes, snapshot y campos de salida, sin UUID/payload. Reejecutar
ambas suites y ensamblados. Validación física de la primera ronda pendiente de reloj.
Se mantienen los cinco principios constitucionales y la barrera debug.
