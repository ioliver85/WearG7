# Modelo de datos y estados — NEXT-01

Diseño previsto; no describe nuevas capacidades ya implementadas. Relación normativa: [spec.md](spec.md), FR-001 a FR-015.

## Entidades en memoria

| Entidad | Campos conceptuales | Validación y ciclo de vida |
| --- | --- | --- |
| PairingCode | value: String | Edición admite vacío a cuatro cifras ASCII; conectar exige cuatro. Conservar ceros; no persistir ni registrar. Capturar copia por intento |
| Prerequisites | permiso por nombre, solicitudPrevia, rationale, bluetoothDisponible, bleDisponible, bluetoothActivado, ubicaciónAPI30 | Granted/Requestable/SettingsRequired; adapter ausente distinto de apagado. Reevaluar antes de operaciones y al volver |
| ConnectionAttempt | id: Long, phase, job, startedAtMonotonic, deadline, initialOutcome?, session? | Solo uno; plazo inicial 60 s; id no identifica sensor. No sobreviven proceso ni se serializan |
| SensorCandidate | deviceHandle, transientAddressKey, advertisedServices | Servicio anunciado esperado, deduplicación por clave solo durante ventana; ni nombre ni RSSI ni PIN prueban identidad. Borrar al terminar |
| ScanOutcome | NotFound / Unique(candidate) / Ambiguous / Failed(error) | Ventana máxima 12 s; dos claves distintas bastan para Ambiguous |
| GattSession | attemptId, gattHandle, state, pending?, closeCause?, disconnectSignal | Connecting/Discovering/Ready/Closed. Closed irreversible. Poseer GATT desde adquisición y cerrar incluso antes de Ready |
| PendingOperation | kind, characteristicUuid?, descriptorUuid?, continuation, deadline | Un solo pendiente entre escritura y CCCD. Retirar atómicamente antes de completar; no conservar tras cierre |
| ConnectionFailure | stage, category, recovery, safeStatus? | Mensaje se deriva de tipos, nunca se analiza texto ni se muestra excepción cruda |
| InitialOutcome | AuthenticationStarted / Failed / Cancelled | Se fija una sola vez por intento. AuthenticationStarted es hito; el Job y la sesión pueden seguir vivos |
| AttemptCompletion | LocalKeyReady / Failed / Cancelled | Resultado final del Job, separado del hito inicial; LocalKeyReady no afirma aceptación remota |

## Categorías y recuperación

InvalidCode → EditCode; PermissionsMissing → RequestPermissions o ApplicationSettings; BluetoothOff → BluetoothSettings; BluetoothUnavailable → explicación y volver; LocationDisabledAPI30 → LocationSettings; SensorNotFound/Ambiguous → orientar y Retry; IncompatibleServices/Capabilities → revisar sensor y Retry; ConnectionTimeout/DiscoveryTimeout/OperationTimeout/InitialDeadline → Retry; Disconnected/PlatformFailure → Retry. La recuperación se reevalúa con prerrequisitos actuales y nunca conecta sin código válido.

## Transiciones

```text
Idle/EditCode
  → WaitingForUserAction (permisos o ajustes; sin Job BLE)
  → Scanning → Connecting → DiscoveringServices
  → PreparingAuthentication → StartingJPake → rondas existentes
  → DerivingSharedKey → LocalKeyReady
```

- StartingJPake emitido desde entrada real al motor preparado fija AuthenticationStarted solo si el plazo global sigue vigente. La comprobación monotónica, fijación única del hito y competencia con vencimiento comparten exclusión; si el plazo ya venció, prevalece InitialDeadline. El supervisor permanece activo incluso entre preparación y este evento y se desarma únicamente al aceptar el hito, sin cancelar las rondas. Antes del hito, error o cancelación fija el resultado inicial correspondiente.
- Desde cada etapa activa: fallo → limpieza → Failed; cancelar/onStop/destrucción → limpieza → Cancelled/listo para editar. Desconexión durante rondas produce Failed final aunque el hito inicial ya fuera AuthenticationStarted.
- Estados de espera humana no muestran carga de conexión ni mantienen búsqueda/sesión. Volver de ajustes solo actualiza; permiso recién concedido puede consumir intención de conexión pendiente una vez.
- No transición Closed → Ready, ni Failed/Cancelled → activo sin acción explícita nueva. Eventos con id antiguo no publican estados.
- Error de operación invalida toda sesión; sesión nueva usa callback y GATT nuevos. La finalización es única aun con callback y cancelación concurrentes.

## Propiedad y persistencia

Activity es propietaria de permisos, ajustes y observación del ciclo visible; ViewModel del Job; máquina del recorrido; sesión del GATT y operaciones. El recurso entregado al orquestador sigue protegido ante cancelación durante la entrega. Los cierres delegan en una única función idempotente.

CredentialStore sigue almacenando el resultado local existente de forma cifrada al completar el motor, no al encontrar candidato ni al iniciar autenticación. Comprobar cancelación e id vigente antes de guardar; no introducir nuevos campos persistidos. No se redefine la aceptación remota ni se borra una credencial previa por un fallo inicial.

