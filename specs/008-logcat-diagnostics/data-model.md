# Modelo de diagnóstico

Modelo interno efímero. No tablas, migraciones ni nuevas preferencias persistentes.
Los nombres siguientes son de diseño; el contrato de salida está en
[contracts/logcat-events.md](contracts/logcat-events.md).

## TraceContext

| Campo | Tipo | Regla |
| --- | --- | --- |
| process | Token aleatorio efímero | Nuevo al arrancar; sin procedencia de sensor/usuario |
| journey | Contador opcional | Creado antes de validar admisión; único dentro de proceso |
| attempt | Contador opcional | Hijo de recorrido; nuevo para cada intento |
| operation | Contador opcional | Hijo de intento o proceso para recuperación inicial |
| cycle | Contador opcional | Une recuperación y sus intentos |

Contextos inmutables, sin referencia a Activity, BluetoothDevice, candidatos,
publicaciones o lecturas. La deduplicación del scanner conserva claves solo en su
estructura privada acotada, nunca dentro del evento. La solicitud del ViewModel
puede usar journey antes de admisión para relacionar rechazos previos.

## DiagnosticEvent

| Campo | Tipo | Validación |
| --- | --- | --- |
| version | Entero | 1 para este contrato |
| sequence | Entero creciente | Secuencia atómica dentro del proceso |
| elapsedMs | Long | Reloj monotónico local, no tiempo de una lectura |
| context | TraceContext | Parentesco conservado al cambiar hilos/scope |
| event | Enum cerrado | Catálogo del contrato |
| phase | Enum cerrado | Admisión, búsqueda, conexión, servicios, preparación, autenticación, bonding, almacenamiento, lectura, recuperación, limpieza |
| outcome | Enum opcional | Inicio, completado, rechazado, fallido, timeout, cancelado, pendiente, no resuelto, descartado, omitido |
| severity | Enum | DEBUG, INFO, WARN o ERROR |
| reason | Enum opcional | Categoría técnica; nunca texto de excepción |
| status | Entero opcional | Código Android conocido, sin convertir payloads arbitrarios |
| channel | Enum opcional | AUTHENTICATION, CRYPTO_DATA o CONTROL_DATA |
| durationMs / waitMs | Long opcional | No negativos |
| count / retry | Entero opcional | No negativos; retry respeta límites existentes |
| evidence | FailureEvidence opcional | Enum técnico existente; sin texto o contenido de mensajes |
| expectedChannel / receivedChannel | DiagnosticChannel opcional | AUTHENTICATION, CRYPTO_DATA, CONTROL_DATA, NONE o UNKNOWN; ausente si no se observó |
| controlType | ControlType opcional | Enum ROUND_INFO, AUTH_STATUS, BOND_READY, CHALLENGE, UNKNOWN o EMPTY |
| opcode | Entero opcional | 0..255; en AUTH_CONTROL solo para tipos reconocidos, sin bytes desconocidos |
| messageLength | Entero opcional | Longitud total no negativa, nunca contenido |

No campos String libres para detalles ni serialización de objetos. Valores ausentes
se omiten. No almacenar payloads o excepciones aunque luego se pretendan redactar.

La ampliación AUTH_FAILURE usa un snapshot del primer rechazo. NONE indica que no
existía canal esperado por estar cerrada la ventana; UNKNOWN representa un canal
no reconocido sin conservar su UUID en el snapshot. FailureEvidence sin snapshot
de canales no autoriza a inventar expectedChannel o receivedChannel.

AUTH_CONTROL es una observación sin buffers. La política RoundControlPolicy conserva
solo tres booleanos de anuncio, uno por ronda; se destruye con AuthenticationInbox.
Un control válido no se encola como crypto, no renueva deadlines ni cambia aceptación.

RoundControlObservation añade deferred como booleano interno, sin campo libre en
Logcat: se representa por outcome=PENDING. La política mantiene otros tres booleanos
para limitar a un UNKNOWN corto diferido por ronda. Para UNKNOWN de longitud 3 se
permite opcode unsigned; no se conservan o serializan los dos bytes restantes.
Fuera de ese caso el primer byte desconocido sigue oculto. Esta regla prevalece
sobre la limitación inicial de opcode solo para tipos conocidos.

## DiagnosticSink y reloj

Sink recibe eventos ya validados. Implementaciones: salida Android debug con etiqueta
WearG7, no-op release y capturador en memoria de pruebas. Selector inyectable permite
probar desactivación sin depender de stubs Android. El adaptador final verifica debug.
Reloj inyectable usa SystemClock.elapsedRealtime en producción, falso en pruebas.

## Ciclos de vida

- Recorrido: solicitado → rechazado, o admitido → intentos → un terminal global.
- Intento: creado → fases/operaciones → terminal único → limpieza observable.
- Búsqueda: inicio → actividad/detección → resultado → cierre. Sin actividad tras cierre.
- Operación: inicio → un resultado; descartes tardíos acotados no reabren la operación.
- Publicación: preparación → en curso → confirmada/no resuelta. El retorno al llamante
  puede ser pendiente o cancelado mientras su operación sigue viva; su resultado
  posterior conserva contexto y no cambia el terminal del recorrido.
- Recuperación de proceso: operación sin journey, con resultado del almacenamiento.

No crear una máquina de negocio paralela: los terminales reflejan las decisiones
idempotentes existentes; las marcas diagnósticas sirven solo para suprimir duplicados.

La vigencia y emisión de actividad se serializan con el cierre mediante sincronización
diagnóstica propia, sin adquirir cerrojos de negocio durante la emisión. Una actividad
ya preparada se descarta si llega a ese punto después del cierre. Limpieza y resolución
de publicaciones todavía vivas son eventos distintos y permanecen permitidos.

Cada operación física pendiente captura el contexto de su intercambio lógico antes
de iniciarse. Los callbacks no consultan un contexto global mutable. Cuando Android
no permita distinguir una respuesta antigua de otra actual, reason=AMBIGUOUS_ORIGIN
solo admite el contexto de intento/sesión demostrado y operation ausente. La operación
de negocio puede seguir su tratamiento vigente; esta incertidumbre describe únicamente
la procedencia del callback y no altera decisiones del protocolo.

## Reglas de validación

Un evento de intento requiere journey; una operación de arranque puede carecer de ambos.
No usar UUID de PublicationControl ni secuencias del sensor como IDs diagnósticos.
Validar asociaciones y campos permitidos antes de formatear. Tratar timestamps de
Logcat como tiempo de emisión, separado de elapsedMs. Tras reiniciar, un nuevo process
evita confundir contadores reiniciados. Nunca persistir process ni su jerarquía.
