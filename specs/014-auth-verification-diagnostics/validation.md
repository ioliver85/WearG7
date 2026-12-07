# Validación de diagnóstico de autenticación — 2026-11-03

## Alcance y resultado

Se han corregido dos imprecisiones demostradas de diagnóstico: discrepancia AES local etiquetada como rechazo remoto y callback coincidente procesado etiquetado como descartado. Se añaden trazas cerradas de petición, respuesta consumida y resultado de comprobación. No se ha demostrado ni reparado aún la causa de la discrepancia física de clave/token.

Autorización: instrucción actual del propietario de investigar/corregir y consultar Juggluco. Los cambios diagnósticos en G7PairingEngine, GattSession y evidencia de RemoteKeyProof pertenecen a este alcance 014; las comprobaciones de hashes intactos de 013 eran la evidencia de aquel punto temporal, no una afirmación de que estos archivos nunca se puedan editar. No se cambian cálculos criptográficos, PIN, payloads de comandos, orden, pausas, almacenamiento, parser o recepción de primera glucosa. Se conserva íntegro el seguimiento 013.

## Pruebas

- Cuatro pruebas nuevas compilaron y fallaron antes de implementar los cambios. Después pasan junto a las cuatro pruebas existentes de DiagnosticPlatformTest.
- LocalVerificationDiagnosticTest comprueba fallo con clave o token incorrectos, conservación de categoría y política existentes, distinción de rechazo remoto explícito, secuencia por intento y ausencia de respuesta 04/aceptación tras hash incorrecto.
- CallbackAttributionTest comprueba resolución de las dos escrituras reales, evento OBSERVED/COMPLETED para repetición coincidente, descarte tardío y callback de otro canal que no completa Pending.
- Suite final `:app:testDebugUnitTest`: PASS, 349 pruebas, cero fallos y errores. Incluye regresiones anteriores de autenticación, privacidad, variantes, almacenamiento y seguimiento 013.
- `:app:assembleDebug`: PASS. Ejecución conjunta BUILD SUCCESSFUL en 1m15s. JAVA_HOME temporal del jbr de Android Studio; no cambios en Gradle/JDK permanente.
- `git diff --check`: PASS. Se mantienen sin modificar las pruebas existentes. No se han añadido claves, códigos ni paquetes personales a artefactos de especificación, ejemplos o logs.

## Comprobación de referencia

Fuentes públicas de Juggluco fijadas al commit d8233ce3fe18ae57031a670c0c23677426733830, descargadas directamente por HTTPS a out/auth-reference (ignorado), porque el navegador devolvió cache miss. Fórmulas/flujo comparados en research.md. No se ha copiado código de referencia a producción ni se han instalado sus bibliotecas. No se declara equivalencia completa de interoperabilidad a partir de esta comparación.

## Instalación y validación física

APK identificada: app/build/outputs/apk/debug/WearG7-014-auth-diagnostic.apk.
SHA256: 433655BA9A0CD15109EEEFDC5B8EF05366B85D1888950BEEFB9A102D52742C3F

T007 parcialmente realizada: APK preparada, instalación pendiente. El reloj apareció offline. `adb reconnect offline` y `adb connect` al puerto previamente conocido terminaron sin conexión (timeout). mDNS anuncia el mismo servicio, pero no se ha verificado acceso ADB funcional. No se ha borrado almacenamiento, eliminado vínculos ni reiniciado Bluetooth. Se ha solicitado al propietario dirección/puerto actuales de depuración inalámbrica, sin pedir código del sensor.

T008 NO EJECUTADA: requiere conexión manual por el propietario después de instalar la APK. No se acredita primera glucosa ni corrección de autenticación por la suite JVM.

## Interpretación del próximo registro

- AUTH_REQUEST_STARTED y AUTH_REQUEST_COMPLETED: escritura del comando de petición 02 iniciada/completada, no procesamiento remoto demostrado.
- AUTH_CHALLENGE_RECEIVED: el motor consume una notificación; opcode/longitud no prueban correspondencia con la petición.
- AUTH_TOKEN_CHECK outcome=FAILED reason=LOCAL_TOKEN_HASH_MISMATCH evidence=TokenHashMismatch: comprobación criptográfica local no coincide; no distingue por sí sola PIN/clave distinta de respuesta ajena.
- AUTH_TOKEN_CHECK outcome=COMPLETED: prueba del token válida; todavía exige aceptación remota/vínculo/publicación y glucosa para acreditar recorrido completo.
- CALLBACK_OBSERVED outcome=COMPLETED reason=AMBIGUOUS_ORIGIN: callback repetido coincidente procesado; no atribuirle pérdida de paquete.
- CALLBACK_DISCARDED: no coincide con operación vigente o llega tarde. Contexto efímero y esquema cerrado; no exportar secretos.

Constitución I–V revisada: alcance limitado, integridad y rechazo mantenidos, privacidad, pruebas reproducibles y texto español. Ninguna excepción nueva. No existe extensions.yml; no hay hooks. No commit ni publicación remota.
## Registro físico aportado: 22:02:20–22:02:21

El registro del propietario confirma ejecución de la instrumentación 014 en hardware: petición 02/10 bytes iniciada y completada, respuesta consumida 03/17 bytes, comprobación fallida con LOCAL_TOKEN_HASH_MISMATCH/TokenHashMismatch. Diferencia observada entre completar escritura y consumir respuesta: aproximadamente 268 ms. Este intervalo no demuestra por sí solo que la respuesta corresponda al token actual. CALLBACK_OBSERVED/COMPLETED confirma que el callback repetido coincidente se procesó. No hubo aceptación, publicación ni glucosa.

Se detectó pérdida de evidencia en JOURNEY_END, que reconstruía el fallo sin evidence y volvía a REMOTE_REJECTED. Prueba terminalJourneyPreservesLocalEvidence falló antes de la corrección. Se conserva error.evidence exclusivamente al construir el motivo diagnóstico terminal, sin cambiar control de conexión, estados ni decisiones. Pruebas LocalVerificationDiagnosticTest, DiagnosticPhaseCoverageTest y DiagnosticRecoveryTest y assembleDebug PASS tras el cambio. La suite completa de 349 pruebas anterior a esta corrección ya pasó; esta corrección se verificó con regresiones pertinentes, no se anuncia una suite completa nueva.

Se observan UID de aplicación distintos entre registros: 10059 y 10147. Es compatible con reinstalación o cambio de entorno, pero no demuestra que se hayan borrado datos ni identifica la causa; preguntar al propietario antes de atribuirlo a estado perdido. No resetear datos/vínculos basándose únicamente en este indicio.

El registro acredita ejecución física del diagnóstico, no fingerprint exacto del APK instalado. T008 sigue pendiente por ausencia de autenticación y primera lectura válidas. La causa criptográfica sigue sin resolverse.
