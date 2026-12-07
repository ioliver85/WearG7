# Implementation Plan: NEXT-01 — Conexión inicial utilizable

**Branch**: `main` (Git real, sin cambio de rama) | **Date**: 2026-10-29 | **Spec**: [spec.md](spec.md)

**Input**: `specs/003-initial-connection/spec.md`

## Summary

Corregir el recorrido existente desde el código de cuatro cifras hasta la entrada efectiva en autenticación o error acotado. Mantener Compose → ViewModel → G7StateMachine → scanner/GATT → motor de autenticación. Añadir propiedad explícita de una sesión por intento, prerrequisitos tipados, selección conservadora, límites y cierre único. No modificar UUID, contenido de mensajes, matemáticas ni almacenamiento cifrado existente.

El script setup-plan resolvió FEATURE_DIR a esta carpeta y devolvió BRANCH=003-initial-connection, un identificador lógico de feature; `git branch --show-current` devuelve `main`. No se ha creado rama, remoto ni publicación.

## Technical Context

**Language/Version**: Kotlin integrado con Android Gradle Plugin 9.1.1; plugin Compose 2.3.21; compatibilidad Java 17. Gradle wrapper 9.3.1. No actualizar versiones.

**Primary Dependencies**: Wear Compose 1.6.1; Activity Compose 1.11.0; Lifecycle 2.10.0; coroutines Android/test 1.10.2; security-crypto 1.1.0; Bouncy Castle 1.85.2. Reutilizar dependencias, sin framework de inyección ni biblioteca BLE nueva.

**Storage**: Mantener CredentialStore y su cifrado. Código, candidatos, resultado inicial e identificadores de intento solo en memoria. Estado mínimo de solicitud de permisos puede conservarse mediante estado de Activity sin códigos ni identificadores de sensor.

**Testing**: JUnit 4.13.2 y kotlinx-coroutines-test existentes; dobles Kotlin para políticas, sesión y límites. Android callbacks mediante adaptador estrecho con núcleo comprobable sin framework Android. Verificación manual en reloj para teclado, permisos y Bluetooth; compilación y pruebas tras implementación.

**Target Platform**: Android/Wear OS; minSdk 30, compileSdk/targetSdk 37. Probar rama API 30 y API 31+ de permisos. JBR local comprobado en `C:/Program Files/Android/Android Studio/jbr`.

**Project Type**: Aplicación Wear OS existente, un módulo `app`.

**Performance Goals**: Búsqueda 12 s; enlace 15 s; descubrimiento 10 s; cada escritura de característica o descriptor 5 s; respuesta del motor existente 20 s; presupuesto inicial global 60 s; cancelación/desconexión detectada recuperable en 2 s.

**Constraints**: Un intento activo, sin cola ni reconexión automática. UUID y arquitectura conservados. Datos reales excluidos de pruebas, interfaz de diagnóstico y documentación. No confundir clave local con aceptación remota.

**Scale/Scope**: Un usuario y una sesión de reloj, cuatro historias P1. Sin selección multisensor interactiva: más de un candidato distinto produce ambigüedad recuperable.

## Constitution Check

*GATE previo a fase 0 y reevaluado tras diseño de fase 1.*

| Principio | Antes de investigación | Después del diseño |
| --- | --- | --- |
| I. Evolución desde código | PASS: inspeccionados entrada, Activity, ViewModel, scanner, GATT, máquina, motor, UI, almacenamiento, Gradle y pruebas | PASS: cambios acotados y puertos internos pequeños, sin sustitución de capas ni cambios de versiones |
| II. Datos y estados explícitos | PASS: código de cuatro cifras y hitos diferenciados en spec | PASS: modelo y contrato distinguen prerrequisito, etapa, error, cancelación, hito inicial y clave local |
| III. Privacidad | PASS: no datos personales necesarios | PASS: dirección solo interna y transitoria durante búsqueda; quitar identificadores de mensajes/logs afectados, sin nueva persistencia |
| IV. Evidencia | PASS: pruebas existentes no equivalen a interoperabilidad | PASS: matriz automatizada de fallos/carreras más guía física separada; no se afirma ejecución futura |
| V. Reloj y mantenibilidad | PASS: español y capas actuales | PASS: área de entrada visible, pantallas desplazables, recuperación tipada, cancelación y cierre finitos |

Sin desviaciones que requieran enmienda. La conformidad del diseño no certifica el código previo ni su interoperabilidad.

## Project Structure

### Documentation (this feature)

```text
specs/003-initial-connection/
├── spec.md
├── checklists/requirements.md
├── plan.md
├── research.md
├── data-model.md
├── contracts/initial-connection.md
└── quickstart.md
```

`tasks.md` corresponde a `$speckit-tasks`; no se genera ahora.

### Source Code (repository root)

```text
app/src/main/java/com/example/wearg7/
├── MainActivity.kt
├── MainViewModel.kt
├── bluetooth/        # G7Scanner, G7GattClient, G7GattConnection y UUID actuales
├── protocol/         # G7StateMachine, G7ConnectionState, G7Transport y motor existentes
├── ui/               # PairingScreen, ConnectionScreen, G7UiState y G7App
├── logging/          # sanear llamadas del recorrido afectado
└── storage/          # conservar CredentialStore
app/src/main/res/values/strings.xml
app/src/test/java/com/example/wearg7/
├── bluetooth/
├── protocol/
└── ui/
```

**Structure Decision**: Mantener módulo y paquetes. Extraer interfaces internas mínimas de búsqueda, conexión/sesión y escritura de credenciales solo para sustituir Android en pruebas de orquestación; adaptar clases actuales en su mismo paquete. El núcleo de finalización y registro de operaciones GATT será Kotlin puro detrás de una fachada Android estrecha. No crear repositorio genérico, servicio ni nueva capa de arquitectura.

## Diseño de integración

### Entrada, prerrequisitos y ciclo de vida

- PairingScreen: reemplazar entrada transparente de 1 dp por un BasicTextField visible de altura táctil mínima de 48 dp, etiqueta accesible y teclado numérico; validar caracteres ASCII sin convertir a entero. Permitir borrado/selección y cierre del teclado. Usar contenedor desplazable para entrada y acciones en pantallas redondas.
- MainActivity: solicitar en contexto mediante ActivityResult, comprobar el conjunto real de permisos con checkSelfPermission, usar shouldShowRequestPermissionRationale junto con historial de solicitud para no confundir primera petición con denegación permanente. Reevaluar en onResume; no lanzar solicitudes desde recomposición.
- Mantener permisos de manifiesto: API 30 ubicación precisa; API 31+ SCAN y CONNECT. Distinguir adaptador ausente, sin BLE y apagado antes de acceder a propiedades protegidas. En API 30 comprobar también ubicación del sistema como prerrequisito de búsqueda y orientar a ajustes si impide escanear.
- Solicitud de permisos por «Conectar sensor» conserva una intención pendiente de un solo uso: al concederse todos se puede continuar con código aún válido. Denegar o abandonar elimina esa intención. Volver de ajustes solo actualiza estado; el usuario pulsa de nuevo. El intento activo se crea después de resolver prerrequisitos, por lo que esos diálogos no consumen presupuesto ni dejan BLE activo.
- Registrar cambios de estado Bluetooth mientras la pantalla está activa; reevaluar permisos al reanudar y antes de operaciones protegidas, traduciendo SecurityException si se revocan. No hay callback universal que garantice detección instantánea de toda revocación; los límites cierran el caso de ausencia de señal.
- Cancelar intento activo al salir a segundo plano (onStop) y al destruir su propietario. La recreación simple no debe reiniciar trabajo; el retorno actualiza prerrequisitos y deja conectar explícitamente. Un diálogo sin intento activo no se trata como fallo de conexión.

### Un intento y selección

- MainViewModel conserva un Job activo, id de generación monotónico y código capturado al inicio. Rechazar pulsaciones mientras el Job o su limpieza estén activos, en vez de esperar el Mutex actual y ejecutar después.
- G7StateMachine controla etapas y captura errores de todo el recorrido, también búsqueda/conexión. El paso Connecting dura hasta callback real de enlace; DiscoveringServices comienza al iniciar realmente descubrimiento. DexcomServicesReady es intermedio ocupado.
- G7Scanner conserva filtro de servicio anunciado; recoge toda la ventana de 12 s y agrupa por dirección solo en memoria del intento. Incluye resultados individuales y por lotes. Cero candidatos: no encontrado; uno: conectar; dos distintos: cerrar búsqueda y error de ambigüedad. No usa nombre, RSSI ni código para atribuir identidad. No garantiza detectar sensores que no anunciaron en esa ventana.
- Mantener G7GattUuids.validateDexcomServices y RequiredCharacteristics. Comprobar además características de autenticación/cripto escribibles y con notificación o indicación y CCCD presentes antes de preparar el canal, sin ampliar ni reducir UUID requeridos.

### Presupuesto y frontera de autenticación

- Política de tiempos inyectable para pruebas; producción usa 12/15/10/5/20/60 s. Plazo monotónico y withTimeout para cada espera. Antes de autenticar, cada operación consume como máximo el menor entre su límite y el remanente global; error conserva etapa específica, incluido agotamiento global.
- Un supervisor del plazo global de 60 s permanece activo desde búsqueda, pasando por enlace, servicios y ambas suscripciones, hasta recibir StartingJPake desde el motor preparado. La finalización de la preparación no desarma ese supervisor. El propietario externo registra inmediatamente la sesión adquirida y la cierra en finally, incluso si cancelar gana al entregar el resultado de preparación. La transición que procesa StartingJPake comprueba el plazo monotónico y fija AuthenticationStarted una sola vez mediante la misma exclusión que procesa el vencimiento; si el plazo ya venció, prevalece InitialDeadline. Después de aceptar el hito desarma solo el temporizador inicial, sin cancelar el Job del motor. Si vence antes, cancela el intento y libera recursos. No basta publicar esa etiqueta fuera del motor. La preparación criptográfica previa se ejecuta fuera del hilo de interfaz y su integración comprueba cancelación antes de aceptar o publicar resultados, sin esperar un cálculo no cooperativo para cerrar la sesión.
- Al alcanzar el hito se desactiva solo el plazo global inicial; no se cancela el motor. Después del hito permanecen los límites de 5 segundos por escritura de característica o descriptor y de 20 segundos por recepción de paquete. El motor tiene tres rondas y fragmentos de tamaño finito; no se introducen bucles de reintento ni esperas nuevas. Desconexión cancela también la espera de notificaciones, sin esperar su timeout.

### Sesión GATT y cierre

- El callback es propio de cada sesión y conserva referencia al GATT desde su adquisición, no solo tras descubrir servicios. Manejar resultado nulo, excepciones de inicio, callback adelantado y carrera cancelación/entrega.
- Finalización atómica de sesión: marca terminal, extrae pendientes una sola vez, retira timers, invalida callbacks, notifica fallo/desconexión y libera GATT. Ejecutar llamadas Android fuera del bloqueo; disconnect en best effort y close en finally aunque revocación impida disconnect. No esperar callback de desconexión para cerrar.
- Una exclusión breve protege estado y pendientes frente a callback/timer/cancelación; serializar escrituras y CCCD mediante un único registro de operación. Registrar pendiente antes de iniciar Android. Validar sesión, referencia GATT, tipo, característica y descriptor; extraer pendiente antes de reanudar y usar entrega segura frente a cancelación. No usar isActive como único guardia de exclusión.
- Error, cancelación o timeout de operación cierran toda la sesión, sin reutilizarla: callbacks tardíos de una operación agotada no pueden completar otra escritura al mismo UUID. Un segundo callback sin pendiente se descarta. Android no proporciona id de operación para demostrar correlación de duplicados arbitrarios con igual UUID; cubrir esta limitación con serialización, cierre tras fallo y prueba física, sin prometer una garantía inexistente.
- Desconexión tras descubrimiento resuelve cualquier pendiente y finaliza un flujo de eventos de sesión observable por el orquestador. Esa señal cancela el motor si espera una notificación. Mantener G7Transport para paquetes; no cambiar el protocolo para propagar errores de plataforma.
- Capturar CancellationException separada y propagarla tras limpieza; traducir TimeoutCancellationException en el ámbito que la origina. Capturar fallos esperados como errores tipados; no usar catch(Throwable) para convertir cancelación en fallo. Publicar resultado solo si el id sigue vigente. Limpiar antes de habilitar otro intento.

### Presentación y privacidad

- G7ConnectionState/G7UiState incorporan prerrequisito, etapa y recuperación como tipos; eliminar decisiones por message.contains("Bluetooth"). Acciones: solicitar permisos, ajustes aplicación, Bluetooth/ubicación, editar código, reintentar y cancelar.
- Error y cancelación permiten volver a editar. Cancelación muestra estado listo, sin error genérico. «Servicios encontrados» permanece ocupado mientras prepara. SharedKeyReady conserva su significado interno y almacenamiento existente, pero texto «Clave local guardada; autenticación del sensor no confirmada», sin nombre/dirección ni «Emparejado».
- Sanear llamadas de G7Scanner/G7GattClient/G7StateMachine: eventos de etapa y código de error permitido, sin dirección, nombre, PIN, paquetes, claves ni Throwable crudo potencialmente identificativo. Los fixtures usan únicamente valores sintéticos. No cambiar finalidad ni formato de CredentialStore.

## Verificación y trazabilidad

| Requisitos | Cambios previstos | Evidencia necesaria |
| --- | --- | --- |
| FR-001/002/013 | Entrada, validación ASCII, edición, Job único | Pruebas de política/ViewModel y prueba táctil MAN-01 |
| FR-003/004/008 | Prerrequisitos y Activity/lifecycle | Matriz de permisos sintética y MAN-02 |
| FR-005/006 | Ventana y deduplicación | Pruebas de candidatos 0/1/2, ajenos y lotes; MAN-03 |
| FR-007/009 | Plazos y etapas reales | Tiempo virtual por etapa/global y MAN-04 |
| FR-010/014/015 | Errores tipados, mensajes, logs | Pruebas de mapeo, revisión de logs y MAN-05 |
| FR-011/012 | Sesión terminal, pendientes y propietario | Carreras, entrega cancelada, cierre repetido y MAN-06 |

Pruebas JVM propuestas: CandidateSelectionTest, ConnectionAttemptTest, GattSessionTest, ConnectionPrerequisitesTest; ampliar G7UiStateTest y G7PairingEngineTest sin rehacer parsers/criptografía. Inyectar reloj, ámbitos y adaptador Android para no depender de los valores vacíos de unitTests.isReturnDefaultValues. Conservar regresiones existentes de UUID y rondas.

Ejecutar tras implementación `:app:testDebugUnitTest` y `:app:assembleDebug`; casos y evidencia física en [quickstart.md](quickstart.md). No se ejecutan ahora por tratarse solo de diseño documental. Decisiones resueltas en [research.md](research.md); entidades en [data-model.md](data-model.md); contrato en [initial-connection.md](contracts/initial-connection.md).

## Complexity Tracking

Sin violaciones constitucionales. Los puertos internos y la sesión con cierre único se justifican por las carreras observadas y la imposibilidad de acreditar limpieza con mocks vacíos de Android; no añaden arquitectura ni dependencias externas.

