# Investigación y fuentes

Revisión fijada: d8233ce3fe18ae57031a670c0c23677426733830, consultada 2026-11-03.

- DexGattCallback.java: flujo de rondas, pausas, requestAuth y authenticate. Solicita token aleatorio de ocho bytes, compara AES en respuesta y no continúa si difiere. Recuperación de referencia puede retirar vínculo: NO trasladar esa acción al reloj sin necesidad demostrada y autorización específica.
- ecJPake.cpp: makeRound3Cert, mkSharedKey y encrypt8AES. Fórmula del punto y bloque token+token equivalentes a WearG7; no se modifican matemáticas. La referencia hace BN_bn2bin en buffer inicializado de 32 bytes, mientras WearG7 usa X de ancho fijo. Difieren para coordenadas con cero inicial; la referencia no demuestra que el sensor requiera ese comportamiento. No adoptar esa particularidad ni reintentar claves alternativas.
- java.cpp: dexPutPubKey valida rondas y guarda primeros 16 bytes de SHA256; DexContext toma cuatro bytes del PIN. No se ha copiado implementación al producto.
- Código local: GattSession.completed registra AMBIGUOUS_ORIGIN cuando se repite tipo/canal, pero después resuelve Pending coincidente. Es una imprecisión demostrable del diagnóstico, no prueba de pérdida de paquete.
- Código local: RemoteKeyProof.verify usa RemoteRejected ante AES distinto sin evidencia específica; esa etiqueta no distingue rechazo remoto de fallo local. La corrección propuesta mejora atribución y correlación, no pretende reparar por sí sola la discrepancia real.

Fuentes:
https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/dex/java/tk/glucodata/DexGattCallback.java
https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/ecJPake.cpp
https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/java.cpp

Verificación adicional de PIN: SensorGlucoseData.hpp:getDexPin devuelve los cuatro caracteres finales del nombre interno del sensor; DexContext los interpreta como cuatro bytes big-endian. Esto respalda PinCodec ASCII, sin introducir PIN numérico decimal. Se mantiene la representación actual. Fuente: https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/SensorGlucoseData.hpp

Límite de las nuevas trazas: AUTH_CHALLENGE_RECEIVED marca cuándo el motor consume la notificación de su inbox, no una prueba independiente de su correspondencia temporal. Solo la comprobación criptográfica vincula la respuesta al token y clave actuales. Sin paquetes/secretos de sensor ni acceso a un segundo oráculo físico no se puede distinguir una clave distinta de una respuesta ajena únicamente por ese resultado.
