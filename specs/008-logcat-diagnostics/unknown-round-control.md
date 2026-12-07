# Control corto no clasificado durante las rondas

## Especificación
La captura física muestra dos rechazos UNKNOWN de longitud 3 en ronda 1. El opcode
se ocultaba: todavía no se puede identificar la respuesta del sensor. Observar y
diferir una única respuesta desconocida de exactamente 3 bytes por ronda activa
mientras llegan datos criptográficos. No acepta el control ni adelanta la ronda:
solo el paquete válido y su prueba permiten avanzar. Sin crypto, timeout original.
Un segundo desconocido en la misma ronda falla, aunque tenga distinto opcode.

Registrar el primer byte como opcode técnico unsigned, tipo y longitud. Nunca
los otros dos bytes, paquetes completos, claves, PIN o desafíos. Desconocidos de
otras longitudes siguen fallando sin publicar su primer byte. Controles conocidos
inválidos o prematuros mantienen su rechazo actual.

## Evidencia y reutilización de Juggluco
Releída por HTTPS el 2026-11-03 la revisión
d8233ce3fe18ae57031a670c0c23677426733830 de DexGattCallback.java:
onCharacteristicChanged:746–766 despacha canales separados; authenticate:498–618
procesa fases específicas y en su rama por defecto deja ciertos controles sin acción;
cmd:908–911 envía el mismo comando 0A/índice. Sustenta esperar crypto sin rechazar
todo control por canal, pero no identifica nuestro mensaje ni prueba interoperabilidad.

Fuente:
https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/dex/java/tk/glucodata/DexGattCallback.java

Se leyó Common/src/main/cpp/LICENSE.txt (GPLv3); los avisos se evalúan en
specs/002-g7-protocol-reference/reuse-assessment.md. Copiar el callback completo
introduciría dependencias, fases y condiciones de licencia innecesarias para esta
corrección. No se copia código, material de firma ni runtime nativo: implementación
Kotlin propia y acotada, sin cambiar licencia, arquitectura o dependencias.

## Plan
RoundControlObservation añade deferred sin retener bytes. RoundControlPolicy mantiene
tres booleanos adicionales: máximo uno por ronda. UNKNOWN de 3 bytes obtiene opcode
observable y deferred=true la primera vez; repeticiones fallan. Inbox no introduce
el control en la cola crypto y emite AUTH_CONTROL outcome=PENDING, nunca COMPLETED.
Conservar primer error, ventanas, cola, pruebas y timeout externos.

## Verificación
Diferido seguido de crypto; diferido sin crypto termina en timeout; segundo
desconocido falla; conocidos inválidos no se difieren; opcode unsigned visible solo
para desconocido corto; sin payload en trazas; integración con tres rondas y rechazo
de prueba criptográfica inválida. Ambas suites y APK; sensor físico pendiente.
