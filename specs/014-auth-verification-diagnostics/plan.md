# Plan: diagnóstico de verificación G7

## Resumen y contexto

Cambios acotados de evidencia y trazas; mismo Kotlin/JVM17, Android/Wear OS y dependencias Gradle. No alterar AES/JPAKE, petición, selección, tiempos o admisión. Preservar cambios 013 y pruebas existentes. Primero se escriben regresiones de distinción y callbacks; después implementación, suite/build y APK diagnóstica.

## Investigación resuelta

Referencias fijadas consultadas directamente mediante HTTPS: DexGattCallback.java, ecJPake.cpp y java.cpp de Juggluco d8233ce3fe18ae57031a670c0c23677426733830. Ver research.md. El navegador no pudo obtener las páginas; descarga directa verificada. Fórmulas de ronda3, punto compartido, PIN de cuatro bytes y AES de token duplicado coinciden en forma con WearG7. Existe diferencia de serialización de X con cero inicial en referencia; no reproducirla sin evidencia y mantener vector independiente de padding de WearG7. Ninguna diferencia examinada demuestra la causa de estos intentos físicos.

## Diseño

Añadir FailureEvidence.TokenHashMismatch y Reason.LOCAL_TOKEN_HASH_MISMATCH, conservando FailureCategory.RemoteRejected por compatibilidad de estado/recuperación. Solo RemoteKeyProof.verify asigna esa evidencia cuando AES no coincide. RemoteAcceptance y RoundControl conservan rechazo explícito remoto.

En G7PairingEngine añadir eventos AUTH_REQUEST_STARTED, AUTH_REQUEST_COMPLETED, AUTH_CHALLENGE_RECEIVED y AUTH_TOKEN_CHECK alrededor de operaciones existentes, sin nuevas escrituras ni cambios de esperas. Metadatos: opcode, longitud, canal y contexto de intento. No añadir payload, hash, fingerprint o código. Una respuesta recibida no acredita correspondencia criptográfica hasta comprobar el token. Errores previos no inventan token check completado.

En GattSession corregir únicamente semántica de eventos: la variable que actualmente decide el mensaje no decide el completado. Calcular coincidencia de pending y reportar CALLBACK_OBSERVED/COMPLETED para callback repetido que sigue procesándose; para callback realmente sin operación coincidente reportar CALLBACK_DISCARDED/DISCARDED. No cambiar Pending, secuencia, resolución, mutex ni liberación. Pruebas comparan resultados, no solo texto.

Actualizar mensaje de usuario solo para evidencia local. Se mantiene Retry y se evita atribuir causa concreta a PIN, clave o respuesta atrasada sin demostrarla. No reintentar automáticamente ni resetear vínculos.

## Constitución

I PASS: inspección de código/pruebas y referencia antes de cambiar; alcance nuevo diagnóstico. II PASS: no inventar aceptación/lectura. III PASS: campos cerrados sin datos sensibles. IV PASS: regresión sintética, suite/build y físico separados. V PASS: texto español y lógica fuera de Compose; sin nuevo flujo visual. Reevaluar tras implementación. Sin excepciones.

## Estructura

Documentos: spec.md, plan.md, research.md, tasks.md, validation.md. Cambios: protocolo/AuthenticatedSessionResult.kt, ConnectionFailure.kt, G7PairingEngine.kt; logging/DiagnosticEvent.kt, DiagnosticMapping.kt, TraceContext.kt; bluetooth/GattSession.kt. Nuevas pruebas de diagnóstico y callbacks en app/src/test/java/com/example/wearg7. No dependencias nuevas ni API externa nueva: contrato de salida son logs con campos cerrados existentes.

## Validación y entrega

JAVA_HOME temporal de Android Studio jbr. Ejecutar :app:testDebugUnitTest y :app:assembleDebug. Copiar APK a WearG7-014-auth-diagnostic.apk, calcular SHA256 e instalar por adb install -r preservando datos si el reloj sigue accesible. No introducir ni extraer código del usuario. La conexión manual posterior requiere acción del propietario; observar solo logs WearG7 filtrados y sin secretos. No dar por resuelto el fallo hasta autenticación y primera medición reales.

## Ajuste tras registro físico de las 22:02

El registro del propietario confirma AUTH_TOKEN_CHECK fallido con TokenHashMismatch, respuesta consumida 03/17 bytes y callback procesado. JOURNEY_END reconstruye ConnectionFailure desde stage/category sin evidence, y vuelve a REMOTE_REJECTED. Conservar error.evidence al reconstruir exclusivamente el motivo diagnóstico del resumen. No cambiar estado ni flujo del motor. Añadir prueba que reproduce la pérdida y exige motivo terminal local.
