# Separación de control durante J-PAKE

## Especificación
Durante la recepción criptográfica de rondas 1–3, distinguir los controles que
llegan por AUTHENTICATION. Una información de ronda válida no alimenta el ensamblador
de 160 bytes ni acredita autenticación. Mantener verificación de pruebas, deadlines,
ventanas, colas y aceptación remota. Mensajes prematuros o desconocidos fallan de
forma explícita. Sin cambios de bonding automático o persistencia.

## Evidencia y límites
Juggluco d8233ce3fe18ae57031a670c0c23677426733830, DexGattCallback.java:746–766
despacha crypto y autenticación por separado; authenticate:498–618 no impone el
rechazo universal de canal de nuestra implementación. No se copia su política de
ignorar controles ni su implementación criptográfica.
Fuente: https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/dex/java/tk/glucodata/DexGattCallback.java

xDrip c42cf55c6b972215654bc2a34ce563c87a7aa594, CertInfoRxMessage.java define opcode
0x0B, longitud 7, estado, índice y tamaño little endian. Su validez exige estado 0,
tamaño positivo e índice no negativo. El uso como información de ronda es una
hipótesis acotada que se debe comprobar en sensor: solo aceptar índice 0/1/2 de
la ronda activa y tamaño nominal completo de 160, nunca cualquier respuesta 0x0B.
Se interpretan los cuatro bytes de tamaño como unsigned little endian, exigiendo
que todo el valor sea 160; no se aceptan bits altos no interpretados.
Fuente: https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/libkeks/src/main/java/jamorham/keks/message/CertInfoRxMessage.java

La captura física actual solo prueba canal erróneo, no opcode ni contenido de la
respuesta concreta. No se promete que esa respuesta sea 0x0B ni que se resuelva el
emparejamiento completo con este cambio.

## Plan
Codec/política de control independiente y original: resultados tipados, sin retener
bytes. Permitir un único anuncio válido por ronda y únicamente con ventana crypto
abierta. Repeticiones, índice distinto y status prematuro: UnexpectedMessage;
estado no cero: RemoteRejected; tamaño/longitud incorrectos: InvalidMessage;
solicitud de vínculo en ronda: UnsupportedAuthenticationPath; desconocido:
UnsupportedRemoteStatus. No reiniciar plazos al recibir controles.

AuthenticationInbox enruta control antes de ensamblado y conserva el primer fallo.
Emitir AUTH_CONTROL fuera del cerrojo con controlType, opcode, messageLength y status
solo cuando sea un campo de control conocido. Los canales y FailureEvidence
permanecen disponibles. No bytes de desafío, hashes, certificados, claves o PIN.

## Tareas y verificación
Pruebas de codec y enrutamiento: información antes/después de fragmentos y junto a
callbacks síncronos, duplicados, rondas incorrectas, rechazos, canal inválido y
mensajes desconocidos. Integración con motor/vector sintético que cubre las tres
rondas, rechazo de prueba inválida y timeout sin crypto aunque haya controles.
Verificar schemas, ambas suites y APK debug/release. Validación física pendiente.
