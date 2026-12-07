# Investigación: diagnóstico de conexión

Fecha: 2026-11-03. Investigación local sobre las versiones instaladas; sin nuevas
dependencias. Revisión adicional de solo lectura mediante agente de investigación
prevista por speckit-plan. Todas las incógnitas de diseño quedan resueltas.

## 1. Fuente de eventos

**Decisión**: instrumentar los puntos efectivos en máquina, sesión, adaptadores,
motor, receptor y almacenamiento, reutilizando G7Logger.

**Motivo**: SessionAttempt asigna estados rápidamente y G7StateMachine los reenvía
mediante StateFlow; ese mecanismo sirve a UI, no garantiza registrar cada transición.
G7Logger ya aporta etiqueta WearG7 y barrera BuildConfig.DEBUG.

**Alternativas**: observar solo UI pierde operaciones y rechazos; otra biblioteca
introduce dependencia sin aportar una capacidad necesaria.

## 2. Contexto explícito

**Decisión**: contexto inmutable por proceso/recorrido/intento/operación, pasado antes
de escanear o conectar y capturado en callbacks. Sobrecargas internas delegadas
preservan fixtures y contratos funcionales existentes.

**Motivo**: G7GattClient conecta y descubre antes de devolver SessionConnection;
adjuntar contexto después perdería esas fases. AndroidGattPlatform usa callbacks
y no hereda necesariamente una corrutina. La máquina también rechaza inicios
antes de crear SessionAttempt.

**Alternativas**: ThreadLocal o contexto global mutable mezclan sesiones; setter
en scanner compartido puede sobrescribir referencias; identidad de sensor o IDs
durables añaden correlación personal innecesaria.

## 3. Almacenamiento con vida independiente

**Decisión**: ConfirmedPublication lleva contexto opcional; stager/coordinator lo
propagan y el trabajador final lo captura antes de scope.launch. Recuperación de
arranque usa contexto de proceso, sin recorrido. Un terminal tardío de operación
no modifica el terminal global ya emitido.

**Motivo**: CredentialPublicationCoordinator posee scope de proceso y puede finalizar
después de cancelar publish. Sus UUID/slots son parte del almacenamiento y no deben
usarse como identificadores de diagnóstico. AuthenticationProcessProvider recupera
estado antes de admitir recorridos.

**Alternativas**: observar solo publish pierde confirmaciones tardías; cancelar
trabajador para simplificar trazas cambiaría garantías del almacenamiento.

## 4. Operaciones lógicas y códigos originales

**Decisión**: pares inicio/resultado para conexión, servicios, suscripciones e
intercambios lógicos. Agregar escrituras físicas y registrar su fallo en la operación
lógica. Capturar status Android donde se recibe, antes de reducirlo a booleano.

**Motivo**: GattSession.operation se llama por write; un evento por llamada sería
un evento por fragmento. AndroidGattPlatform actualmente descarta status al llamar
GattEvents.completed o failed. GattHandleOwner absorbe fallos de liberación.

**Alternativas**: registrar cada callback genera ruido; cambiar ConnectionFailure
para conservar status podría afectar políticas ajenas al diagnóstico.

## 5. Privacidad y fiabilidad

**Decisión**: eventos cerrados, campos tipados, sink inyectable y salida no-op release;
sin excepciones u objetos serializados. Guardar únicamente enums, códigos, tiempos,
contadores e IDs efímeros. Aislar fallos ordinarios del sink.

**Motivo**: métodos actuales de G7Logger aceptan texto libre y Throwable. Aunque las
llamadas inspeccionadas no imprimen claves, esta API no asegura privacidad futura.
La prueba RecoveryPrivacyTest solo verifica toString de target/cycle, no una captura.

**Alternativas**: redactar texto después de generarlo puede omitir campos sensibles;
guardar objetos para formatearlos después retiene datos innecesarios.

## 6. Volumen y cierre

**Decisión**: conservar heartbeat de 30 segundos, solo debug y ligado al escaneo;
deduplicación efímera acotada y resúmenes por motivo. Serializar observación de cierre
con actividad; los terminales los decide el propietario actual.

**Motivo**: el scanner local ya tiene heartbeat hijo pero registra cada anuncio
compatible; se necesita normalización y una prueba de carrera cierre/actividad.
GattSession y RecoveryCycle ya tienen arbitraje terminal: no sustituirlo por logging.

**Alternativas**: temporizador global puede sobrevivir al intento; deduplicación sin
cota retiene direcciones indefinidamente; modificar selección sería fuera de alcance.

## 7. Evidencia

**Decisión**: pruebas con sink capturador, reloj falso y fixtures actuales, más guía
física debug/release. Mantener separadas simulación y captura con reloj/sensor.

**Motivo**: Gradle usa unitTests.isReturnDefaultValues=true; el stub de Log no demuestra
emisión. GattSessionRaceTest, RecoveryIsolationTest y StoragePublicationGateTest aportan
puntos de extensión útiles, evitando duplicar lógica del protocolo.

**Alternativas**: pruebas de igualdad de mensajes no prueban correlación o privacidad;
solo compilar no demuestra cobertura ni interoperabilidad.
