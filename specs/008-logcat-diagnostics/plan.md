# Plan de implementación: trazas de las fases importantes

**Rama real**: `main` | **Fecha**: 2026-11-03 | **Spec**: [spec.md](spec.md)

Entrada: `specs/008-logcat-diagnostics/spec.md`. El script devuelve
`BRANCH=008-logcat-diagnostics` como identificador derivado de la funcionalidad;
Git confirma `main`. No se crea una rama. Esta entrega termina en diseño.

## Resumen

Completar el diagnóstico del recorrido hasta la primera lectura y su recuperación,
reutilizando G7Logger y las trazas locales previas. Añadir eventos tipados,
correlación explícita y salida WearG7 solo debug. Instrumentar los propietarios
de acciones; no depender de observar StateFlow de UI, que puede omitir transiciones.
Conservar selección, protocolo, plazos, publicación, lecturas e interfaz.

## Contexto técnico

- Lenguaje: Kotlin; Compose plugin 2.3.21, AGP 9.1.1, Java 17. Conservar versiones.
- Dependencias: Android Log/Bluetooth, corrutinas 1.10.2 y bibliotecas actuales.
  Sin dependencias nuevas ni cambios de Gradle previstos.
- Almacenamiento: Logcat del dispositivo, sin archivo propio. El almacenamiento
  cifrado existente solo aporta resultados técnicos, nunca contenidos.
- Pruebas: JUnit 4, kotlinx-coroutines-test y dobles GATT/almacenamiento existentes.
- Plataforma: Android/Wear OS, minSdk 30, compileSdk/targetSdk 37.
- Rendimiento: eventos acotados, sin I/O de archivo/red; heartbeat cada 30 segundos;
  sin eventos por fragmento o anuncio repetido. Sin esperas diagnósticas de negocio.
- Restricciones: no-op release, reloj monotónico, ninguna retención de buffers,
  credenciales o lecturas en eventos, sin nuevos trabajos persistentes.
- Escala: un recorrido admitido por máquina; recuperación actual de hasta tres
  intentos en diez minutos; trabajadores de publicación con vida de proceso.
- Incertidumbres resueltas: propagación, publicación tardía, agregación y sink de
  pruebas; decisiones en [research.md](research.md).

## Comprobación constitucional

| Principio | Puerta anterior a investigación | Revisión posterior al diseño |
| --- | --- | --- |
| I. Evolución | Inspección de scanner, sesión, GATT, protocolo, almacenamiento y pruebas | Ampliar diferencias, sin reescritura ni dependencias nuevas |
| II. Estados explícitos | Autenticación y lectura son resultados distintos | Eventos separados de servicios, aceptación remota, publicación y lectura |
| III. Privacidad | Logger actual admite texto libre y Throwable | Contrato tipado, allowlist y revisión de llamadas previas; sin exportación |
| IV. Evidencia | Pruebas JVM no demuestran captura física | Pruebas de privacidad, carreras y correlación; guía física con pendientes |
| V. Mantenibilidad | Propietarios de recursos definidos | Contexto explícito, heartbeat hijo del escaneo y sin cambios visuales |

Puertas superadas antes de fase 0 y después de fase 1. Sin desviaciones constitucionales.

## Estructura del proyecto

### Documentación de esta funcionalidad

```text
specs/008-logcat-diagnostics/
├── spec.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/requirements.md
└── contracts/logcat-events.md
```

`tasks.md` corresponde a la fase siguiente y no se genera aquí.

### Código a modificar durante implementación

```text
app/src/main/java/com/example/wearg7/
├── MainViewModel.kt
├── logging/       # logger, contexto, eventos y sink
├── bluetooth/     # scanner, connector, GattSession, adaptadores Android y bonding
├── protocol/      # máquina, sesión, motor, receptor y router
├── glucose/       # motivos técnicos de admisión sin datos
└── storage/       # provider, stager y coordinator
app/src/test/java/com/example/wearg7/
├── logging/       # contrato, gating y privacidad
├── bluetooth/     # callbacks, operaciones, escaneo y cierre
├── protocol/      # correlación, cancelación, primera lectura y recuperación
└── storage/       # publicación y resolución tardía
```

Conservar módulos actuales. Nuevos tipos internos bajo logging; sin infraestructura remota.

## Fase 0: investigación

Investigación del código y revisión delegada completadas. Véase [research.md](research.md).
No hay aclaraciones pendientes. El diseño usa APIs ya presentes, sin cambiar versiones.

## Fase 1: diseño

### Emisor seguro

Añadir DiagnosticEvent, TraceContext y DiagnosticSink internos junto a G7Logger.
Evento con campos tipados permitidos; sin Any, mapas libres, Throwable u objetos de
sensor/lectura. Mantener etiqueta WearG7 y proteger también la salida Android con
BuildConfig.DEBUG. Inyectar sink y reloj para pruebas; no depender del stub de Log JVM.
Seleccionar no-op en release antes de construir mensajes o lanzar heartbeat diagnóstico.

Capturar excepciones ordinarias del sink para que no cambien el flujo. No invocar
sinks arbitrarios dentro de cerrojos del protocolo; capturar observaciones inmutables
y emitir fuera. Secuencia atómica por proceso permite ordenar concurrencia sin
atribuir al logger decisiones de negocio. No añadir colas o trabajadores persistentes.

Cada contexto tendrá un punto de emisión con sincronización diagnóstica propia,
independiente de los cerrojos de negocio. Comprobar vigencia y emitir actividad
será una única sección serializada respecto al cierre diagnóstico. Una actividad
preparada antes del cierre pero presentada después se descarta, sin consumir una
emisión de actividad válida. No basta con comprobar un booleano y emitir después
fuera de esa sincronización. El sink de producción será acotado y no reentrante;
no esperará eventos del protocolo. Tras el cierre se permiten únicamente limpieza,
descartes acotados y resultados de operaciones de publicación que sigan vivas.

### Correlación explícita

Contexto inmutable con referencia efímera de proceso, solicitud/recorrido, intento
y operación. El ViewModel registra rechazos propios y la máquina crea recorrido
antes de validar entrada o adquirir almacenamiento. SessionAttempt deriva un hijo.
Nunca usar direcciones, PIN, hashes, slots o UUID durables de publicación como IDs.

Extender CandidateScanner/GattConnector con sobrecargas de diagnóstico que deleguen
por defecto al contrato actual. Producción propaga contexto por llamada antes de
buscar/conectar; scanner, GattSession, callbacks Android y bond lo capturan en instancias.
Motor, receiver y router reciben contexto opcional no-op en pruebas antiguas.
No usar ThreadLocal ni contexto global mutable; tampoco un setter en scanner compartido.

CredentialWriter conserva su naturaleza de interfaz funcional. Añadir sobrecargas
para acquire con contexto; ConfirmedPublication incorpora contexto opcional efímero
que viaja hasta stager/coordinator. El wrapper reservado de G7StateMachine reenvía
contexto y publicación. El trabajador final captura referencia diagnóstica antes
de scope.launch; su resultado posterior no reabre ni cambia el terminal del recorrido.
Recuperación inicial usa contexto de proceso/operación, sin inventar recorrido.

### Cobertura y diferencias respecto al código actual

| Propietario | Diferencia a implementar | Requisitos |
| --- | --- | --- |
| MainViewModel/G7StateMachine | Solicitud, rechazos, admisión, recorrido, recuperación y terminal único | FR-002/003/009/010 |
| G7Scanner | Correlación, deduplicación diagnóstica, heartbeat y motivo de cierre | FR-004/011 |
| G7GattClient/GattSession | Operaciones, códigos Android, rechazo/callback/timeout y cierre real | FR-005/010/011 |
| BondController/AndroidBondPlatform | Estado previo, solicitud, resultado observado u omisión | FR-006 |
| G7PairingEngine | Inicio y fin efectivo de preparación, rondas, verificación y aceptación | FR-006 |
| Provider/stager/coordinator | Preparación, publicación, pendiente y resolución incluso tardía | FR-007 |
| Router/receiver/admission policy | Ventana, espera, resultado validado o rechazo técnico | FR-008 |
| Logger/guía | Contrato, filtro, allowlist, release e independencia del flujo | FR-001/012/013/014 |

Reutilizar eventos previos al normalizarlos; retirar duplicados sin contexto.
Instrumentar acciones reales en vez de inferirlas por estados de UI.

En adaptadores Android registrar status original mediante observador técnico interno
opcional; mantener semántica booleana de GattEvents y políticas ConnectionFailure.
La observación no cambia selección o reconexión. Instrumentar también excepciones
absorbidas durante liberación de GattHandleOwner para distinguir cierre solicitado
de completado/fallido sin impedir la limpieza restante.

No registrar cada write físico: motor/intercambio lógico produce inicio y resultado;
GattSession acumula contadores y causa/código de fallo para ese intercambio. Conexión,
servicios y suscripción sí son operaciones individuales. UUID se mapea a un canal
permitido; nunca se imprime el UUID ni contenido de un paquete.

Crear el identificador efímero del intercambio lógico antes de su primera escritura.
Cada operación física pendiente conserva una referencia inmutable a ese contexto
hasta completarse o cerrarse. La observación de callbacks usa esa referencia,
capturada al resolver la operación pendiente, nunca un «intercambio actual» global.
Los fragmentos comparten el identificador lógico y solo aportan contadores y fallos.

Android puede entregar callbacks sin identificador de solicitud. Si la procedencia
es demostrable, conservar el contexto de la operación original incluso tras su
cierre; si un callback puede corresponder tanto a una operación anterior como a la
pendiente, emitir CALLBACK_DISCARDED con reason=AMBIGUOUS_ORIGIN y únicamente el
contexto de intento/sesión demostrado, omitiendo operation. No afirmar que pertenece
a la operación nueva ni inventar un resultado para ella. El descarte es diagnóstico:
no cambia el enrutamiento, la aceptación ni las decisiones del protocolo existente.

GlucoseAdmissionPolicy puede incorporar observador opcional de motivos tipados sin
cambiar resultado ni reglas de accept. No usar availability como payload libre.
Rechazos repetidos y callbacks tardíos se resumen por categoría y contador.

### Volumen y ciclo de vida

Heartbeat hijo de callbackFlow, activado solo en debug. Serializar decisión de
actividad/cierre del contexto para impedir actividad posterior al terminal.
Cancelar y completar su limpieza sin ampliar plazos de negocio ni esperar operaciones
remotas. Registrar limpieza separada del terminal y permitir resolución de una
operación de publicación que siga viva.

Deduplicación diagnóstica del scanner en memoria, máximo 32 claves por escaneo:
al llenar el conjunto, suprimir detecciones adicionales y resumir contador.
No modificar trySend, selección ni aceptación; eliminar claves al cerrar y no
serializarlas. Los motivos repetidos de rechazo/descarte se emiten una vez por tipo
y se resumen al finalizar. Sin trazas por fragmento.

## Estrategia de verificación

Ampliar pruebas existentes; sink capturador y reloj falso para comprobar orden y
parentesco, único terminal, rechazos previos a sesión, códigos, cese de heartbeat,
callbacks tardíos y publicación tras cancelación. Dos recorridos consecutivos y
recuperación deben conservar contexto sin mezclar intentos.

Añadir dos carreras deterministas: pausar un heartbeat antes de entrar al punto
de emisión, cerrar escaneo y reanudarlo (sin actividad posterior); y entregar un
callback de una operación terminada después de iniciar otra del mismo tipo/canal.
En este último caso comprobar atribución original solo si existe evidencia suficiente,
y AMBIGUOUS_ORIGIN sin operation si la plataforma no permite distinguirlas.

Sentinelas sensibles sintéticos en entradas y excepciones; comprobar que ningún
campo serializado contiene datos prohibidos. Sink que falla no cambia desenlaces.
Probar selector debug/no-op y wiring BuildConfig de ambas variantes; el stub Log JVM
no es evidencia de Logcat. Revisión estática de todas las llamadas Log/G7Logger para
cerrar rutas libres en esta cobertura. Probar volumen acotado con repeticiones.

En implementación ejecutar :app:testDebugUnitTest, :app:assembleDebug y
:app:assembleRelease. Si las pruebas del gating dependen de BuildConfig ejecutar
también :app:testReleaseUnitTest. Comparar fixtures con diagnóstico activo/inactivo.
[quickstart.md](quickstart.md) define matriz de aceptación y captura física.
En esta fase documental no se ejecuta compilación ni se afirma validación de sensor.

## Riesgos y límites

- Contexto perdido en wrappers o trabajadores: pruebas de parentesco extremo a extremo.
- Eventos concurrentes: secuencia explícita y resultado decidido solo por propietario.
- Ruido o fuga: tipos cerrados, agregación y barrera release.
- Logcat puede rotar/truncar capturas; no reconstruir eventos perdidos como si existieran.
- Cobertura física pendiente hasta disponer de dispositivo autorizado y alcanzar fases.

## Seguimiento de complejidad

Sin excepciones constitucionales. Contextos y sobrecargas internas se justifican por
callbacks y trabajadores que sobreviven a corrutinas. Sin capas de negocio adicionales.

## Ampliación autorizada: evidencia de autenticación

El diseño adicional de FailureEvidence y canales de rechazo está documentado en
[auth-failure-evidence.md](auth-failure-evidence.md). Extiende los campos tipados del
emisor y captura solo enums del primer rechazo en AuthenticationInbox. G7PairingEngine
emite AUTH_FAILURE antes de limpiar el inbox y relanza el mismo ConnectionFailure.
No cambia aceptación, plazos, ventanas, criptografía o decisiones de recuperación.

## Corrección autorizada: control durante J-PAKE

La política de enrutamiento y su evidencia se detallan en [round-control.md](round-control.md).
AuthenticationInbox admite únicamente el control auxiliar de información validado
para la ronda activa, separado de la cola criptográfica. Conserva restricciones
de ventanas, pruebas criptográficas, bonding y publicación de credenciales.

La corrección posterior de UNKNOWN corto está en
[unknown-round-control.md](unknown-round-control.md): observación pendiente de una
respuesta corta por ronda, con opcode técnico visible. Conserva timeout y verificación;
no copia el callback de Juggluco ni considera reconocido el mensaje aún desconocido.

## Diagnóstico de datos inválidos

Separar las cuatro condiciones en la política de admisión y usar las categorías del evento `READING_STATE`. Conservar orden, descarte y deduplicación por categoría y sesión. Verificar con datos sintéticos y generar la APK debug.

Para la ausencia de lectura, comparar la palabra completa antes de usar la máscara de glucosa o el indicador de solo visualización. Conservar el estado de disponibilidad para la interfaz. Verificar ausencia, fuera de rango, solo visualización y coincidencia con un estado de calentamiento.
