# Contrato de salida Logcat v1

Interfaz diagnóstica local para personas y herramientas de captura; sin API de red.
Los ejemplos son sintéticos. La implementación usa el esquema v1 descrito aquí;
su validación física en reloj y sensor se registra por separado en quickstart.md.

## Formato y severidad

Etiqueta `WearG7`. Una línea por evento, campos `clave=valor` separados por espacios;
sin espacios dentro de valores ni líneas múltiples. Campos comunes:

```text
v=1 event=SCAN_ACTIVE process=p-example seq=12 elapsedMs=60000 journey=1 attempt=1 phase=SEARCH count=0
```

`v,event,process,seq,elapsedMs,phase` obligatorios; contexto adicional según modelo.
DEBUG para actividad/resúmenes y descartes; INFO para inicios y resultados normales;
WARN para rechazos, cancelación, timeout y pendiente; ERROR para fallos técnicos.
La prioridad de Logcat expresa severidad. La línea no contiene Throwable ni stack trace.

Los nombres de evento son estables en esta versión. Campos opcionales permitidos:
`journey,attempt,operation,cycle,outcome,reason,status,channel,durationMs,waitMs,count,retry`.
Enums se representan como identificadores técnicos; documentación explicativa en español.
Agregar campos requiere actualizar contrato y prueba de privacidad. No se permiten
campos derivados de datos personales aunque su representación sea numérica.

## Catálogo y propietarios

| Eventos | Propietario | Significado |
| --- | --- | --- |
| JOURNEY_REQUEST / JOURNEY_ADMISSION / JOURNEY_END | ViewModel/máquina | Solicitud, decisión y único terminal global |
| ATTEMPT_START / ATTEMPT_END | SessionAttempt | Intento inicial o recuperación |
| SCAN_START / SCAN_ACTIVE / SCAN_CANDIDATE / SCAN_RESULT / SCAN_STOP | Scanner y selección | Solicitud abierta, actividad, candidato deduplicado y cierre |
| OPERATION_START / OPERATION_END | GATT/motor | Operación lógica con resultado y causa |
| PLATFORM_RESULT | Adaptador Android | Status original correlacionado a operación |
| PHASE_START / PHASE_END | Motor/protocolo | Preparación, ronda, verificación y aceptación |
| BOND_STATE | BondController | Estado observado, solicitud, resultado u omisión |
| STORAGE_STATE | Provider/stager/coordinator | Preparación, publicación, pendiente o resolución |
| READING_STATE | Router/receiver/política | Preparación, espera, recepción válida o rechazo técnico |
| RECOVERY_START / RECOVERY_WAIT / RECOVERY_END | Máquina | Ciclo, espera e intento, desenlace |
| RESOURCE_CLOSE | Propietario del recurso | Cierre solicitado, completado o fallido |
| CALLBACK_DISCARDED / DIAGNOSTIC_SUMMARY | Adaptadores/propietarios | Descartes y contadores resumidos |

Las rondas usan subfases AUTH_ROUND1, AUTH_ROUND2, AUTH_ROUND3; verificación,
confirmación y aceptación remota se distinguen explícitamente. Publicación confirmada
no equivale a lectura recibida. READING_STATE solo lleva motivos técnicos, sin datos.

## Orden, terminales y límites

`seq` define orden de observación dentro del proceso, no precedencia causal entre
operaciones concurrentes. Usar contexto y parentesco. Un resultado puede llegar tras
JOURNEY_END si pertenece a una publicación todavía viva; no emitir otro JOURNEY_END.
Los rechazos de admisión no crean ATTEMPT_START. Nunca sintetizar un resultado exitoso
de una fase no observada. Si la captura empieza tarde, no reconstruir sus eventos.

SCAN_ACTIVE cada 30 segundos mientras la solicitud sigue abierta; no demuestra
recepción de anuncios. SCAN_STOP termina actividad incluso si RESOURCE_CLOSE refleja
fallo de liberación. Máximo 32 detecciones deduplicadas por escaneo; al alcanzar cota
solo resumen. Rechazos/descarte repetidos se agrupan por enum y resumen al cerrar.
No eventos por fragmento de escritura ni por cada notificación recibida.

La comprobación de vigencia y emisión de actividad comparte un punto serializado
con el cierre diagnóstico. Ninguna actividad preparada antes puede aparecer después
de SCAN_STOP. Los eventos posteriores de limpieza o publicación viva son distintos.

Un callback usa operation solo si su procedencia está demostrada por el contexto
capturado en la operación pendiente. Si Android no permite distinguir la operación
original de una posterior, emitir CALLBACK_DISCARDED con reason=AMBIGUOUS_ORIGIN,
contexto demostrado y sin operation. Ese nombre expresa descarte de la atribución
diagnóstica; no implica cambiar el tratamiento del callback por el protocolo.

No imprimir certificados, claves, PIN, direcciones, nombres de dispositivo, hashes
identificadores, paquetes, valores/tendencias/fechas de lectura o mensajes libres.
Código de plataforma y códigos de causa son observaciones técnicas, no payloads.

## Compatibilidad y activación

Conservar etiqueta WearG7. Normalizar eventos locales existentes al contrato y retirar
duplicados sin correlación; sus textos previos no son una API estable. En release
esta cobertura produce cero eventos. No filtrar por PID exclusivamente al validar
reinicios, pues se perdería la relación entre capturas de procesos distintos.

Consulta: `adb logcat -s WearG7:D '*:S'`; Android Studio: `tag:WearG7`.

## Extensión aditiva: AUTH_FAILURE

Se permiten los campos opcionales `evidence`, `expectedChannel` y `receivedChannel`.
AUTH_FAILURE identifica el primer rechazo observado por AuthenticationInbox o la
evidencia de ConnectionFailure si no hay snapshot. evidence pertenece al enum
FailureEvidence existente; canales son AUTHENTICATION, CRYPTO_DATA, CONTROL_DATA,
NONE (ventana cerrada) o UNKNOWN (canal no reconocido, sin imprimir UUID).
Un campo ausente indica información no observada, no un canal supuesto.
La etapa es la original del rechazo, aunque el motor ya haya anunciado otra fase.

Ejemplo sintético:
`event=AUTH_FAILURE phase=AUTH_ROUND1 outcome=FAILED reason=UNEXPECTED_MESSAGE evidence=WrongChannel expectedChannel=CRYPTO_DATA receivedChannel=AUTHENTICATION`

## Catálogo implementado y notas de interpretación

Los enums cerrados están definidos en
`app/src/main/java/com/example/wearg7/logging/DiagnosticEvent.kt` y las correspondencias
con etapas/categorías existentes en `logging/DiagnosticMapping.kt`. Phase distingue
ADMISSION, SEARCH, CONNECTING, SERVICES, PREPARING, AUTHENTICATION, AUTH_ROUND1/2/3,
DERIVING, VERIFYING, CONFIRMING, REMOTE_ACCEPTED, BONDING, STORAGE, READING,
RECOVERY y CLEANUP. Los resultados son STARTED, COMPLETED, REJECTED, FAILED,
TIMEOUT, CANCELLED, PENDING, UNRESOLVED, DISCARDED y SKIPPED.

Los motivos distinguen entrada, permisos, Bluetooth, ubicación, actividad previa,
almacenamiento bloqueado, candidato ausente/ambiguo, desconexión, timeout, mensajes,
pruebas criptográficas, rechazo remoto, rutas no soportadas, bonding y almacenamiento.
La política de lectura añade INVALID_READING, MISSING_TIME, REPEATED_READING y
SENSOR_NOT_READY sin exponer el valor que motivó el rechazo.

Una fase completada solo significa que terminó esa fase. El resultado global se
consulta en JOURNEY_END. Los estados de almacenamiento se observan en sus operaciones,
que pueden seguir vivas después del recorrido. SCAN_RESULT de selección puede
aparecer después de SCAN_STOP porque la fuente se libera antes de devolver el candidato.

Los status Android se registran en el contexto de intento y fase que puede demostrarse;
no se inventa operation para callbacks sin identidad de solicitud. Las escrituras
correctas no generan un evento por callback: se observan fases e intercambios lógicos.
Una repetición del mismo tipo/canal puede ser indistinguible de un callback tardío;
CALLBACK_DISCARDED con AMBIGUOUS_ORIGIN expresa esa limitación de atribución y no
un cambio en el tratamiento de negocio. Se limita a un aviso por tipo de callback.

DIAGNOSTIC_SUMMARY de limpieza incluye el contador de escrituras físicas de la sesión;
el de búsqueda incluye anuncios compatibles observados, no sensores únicos ni señales
de radio garantizadas. Los rechazos de lectura se limitan por categoría. La correlación
por proceso es aleatoria y se reinicia al arrancar, sin persistencia ni relación con
el UUID durable de una publicación.

## Extensión aditiva: AUTH_CONTROL durante rondas

Campos opcionales permitidos: `controlType`, `opcode` y `messageLength`.
controlType pertenece a ROUND_INFO, AUTH_STATUS, BOND_READY, CHALLENGE, UNKNOWN o
EMPTY. messageLength es longitud total no negativa. opcode se muestra en decimal
solo para tipos reconocidos (3, 5, 6, 11 o 255), nunca el primer byte de un mensaje
desconocido. No se imprime ningún fragmento, token, desafío o respuesta criptográfica.
En AUTH_CONTROL, status es el estado remoto de ROUND_INFO; en PLATFORM_RESULT
mantiene el significado de código Android. No interpretar uno como el otro.

Solo ROUND_INFO con opcode 11, longitud 7, estado 0, índice de ronda coincidente
y tamaño completo little endian de 160 bytes se acepta como información auxiliar,
una vez por ronda. Un AUTH_CONTROL COMPLETED significa «control auxiliar admitido»,
no prueba de conocimiento válida ni aceptación remota. Los datos criptográficos
siguen pendientes y deben completar las verificaciones de siempre.

Ejemplo sintético:
`event=AUTH_CONTROL phase=AUTH_ROUND1 outcome=COMPLETED status=0 channel=AUTHENTICATION controlType=ROUND_INFO opcode=11 messageLength=7`

Las respuestas prematuras de estado/desafío, solicitudes de vínculo durante ronda,
duplicados o desconocidos no se ignoran: AUTH_CONTROL REJECTED con causa técnica,
seguido por AUTH_FAILURE. La correlación usa el intento activo; no revela identidad
de sensor. Véase round-control.md para fuentes, hipótesis y límites físicos.

### Excepción limitada para UNKNOWN de 3 bytes

La política detallada en unknown-round-control.md prevalece para el caso físico
observado: el primer UNKNOWN de exactamente 3 bytes durante una ronda se consume
como observación pendiente (outcome=PENDING), nunca como control reconocido o éxito.
Solo se publica su opcode unsigned (primer byte) para identificar la cabecera técnica;
se omiten los otros dos bytes, status y cualquier contenido. UNKNOWN de otra longitud
no publica opcode y sigue fallando. El segundo desconocido corto de una misma ronda
falla, incluso si el opcode cambia. No se reinician plazos ni se adelanta la ronda.
Los controles conocidos inválidos o prematuros conservan su rechazo estricto.

La excepción amplía la regla anterior de opcode: se permite también el opcode de
UNKNOWN corto de longitud 3, por autorización expresa del diagnóstico de esta respuesta.
No habilita el volcado de otros paquetes ni la persistencia de credenciales sin
pruebas válidas y aceptación remota. Un timeout después de UNKNOWN/PENDING significa
que no llegaron datos criptográficos válidos suficientes dentro del plazo.
