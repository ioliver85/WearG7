# Feature Specification: NEXT-01 — Conexión inicial utilizable y con terminación garantizada

**Feature Branch**: Sin rama nueva; directorio independiente de la rama Git.

**Created**: 2026-10-29

**Status**: Draft

**Input**: Introducir el código de cuatro cifras y pulsar «Conectar sensor» lleva al inicio de la autenticación o a un error comprensible, sin esperas indefinidas. Corregir entrada, permisos, Bluetooth, selección de candidato, límites, cancelación, recursos y estados. Conservar arquitectura y UUID contrastados.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Introducir y corregir el código (Priority: P1)

Como usuario del reloj, quiero introducir y corregir las cuatro cifras y activar «Conectar sensor» mediante controles accesibles.

**Why this priority**: La entrada utilizable permite acceder al recorrido completo.

**Independent Test**: En reloj, introducir y editar un código sintético con cero inicial, cerrar la entrada y activar la acción; comprobar entradas inválidas sin sensor.

**Acceptance Scenarios**:

1. **Given** la pantalla inicial, **When** se toca el área visible del código, **Then** permite introducir, borrar y corregir las cifras conservando ceros iniciales.
2. **Given** un código incompleto o con caracteres distintos de 0 a 9, **When** se intenta conectar, **Then** no empieza la búsqueda y se indica que se necesitan exactamente cuatro cifras.
3. **Given** un código válido y prerrequisitos satisfechos, **When** se pulsa «Conectar sensor» repetidamente, **Then** comienza un solo intento, sin intentos adicionales en cola.
4. **Given** un error, **When** se vuelve a la entrada, **Then** se puede editar el código y reintentar explícitamente.

### User Story 2 - Resolver permisos y Bluetooth (Priority: P1)

Como usuario, quiero conocer el bloqueo y disponer de una acción adecuada para resolverlo.

**Why this priority**: Los prerrequisitos ausentes no deben aparentar búsquedas ni dejar botones sin salida.

**Independent Test**: Probar permisos concedidos, denegados y denegados permanentemente, Bluetooth apagado y ausencia de Bluetooth compatible, sin sensor.

**Acceptance Scenarios**:

1. **Given** permisos pendientes, **When** se inicia el recorrido, **Then** se solicitan los necesarios; al concederlos se puede continuar y al denegarlos aparece causa y recuperación aplicable.
2. **Given** una denegación permanente, **When** se muestra el bloqueo, **Then** existe acceso a ajustes sin repetir solicitudes inútiles.
3. **Given** Bluetooth apagado, **When** se intenta conectar, **Then** se informa y se ofrece abrir ajustes; al volver se reevalúan los prerrequisitos.
4. **Given** permisos revocados o Bluetooth desactivado durante el intento, **When** se detecta el cambio, **Then** termina con explicación y limpieza.
5. **Given** Bluetooth compatible no disponible, **When** se intenta conectar, **Then** se explica la indisponibilidad sin ofrecer una activación imposible.

### User Story 3 - Llegar a autenticación o error acotado (Priority: P1)

Como usuario, quiero conectar con un candidato compatible sin selección arbitraria ni esperas indefinidas.

**Why this priority**: Es el criterio de finalización de NEXT-01.

**Independent Test**: Simular candidatos y respuestas ausentes o erróneas; comprobar por separado en reloj el recorrido con sensor disponible.

**Acceptance Scenarios**:

1. **Given** ningún candidato elegible, **When** vence la búsqueda, **Then** aparece «No se encuentra el sensor» con orientación y reintento.
2. **Given** anuncios duplicados y dispositivos ajenos, **When** se buscan candidatos, **Then** los duplicados no generan intentos adicionales y los ajenos no se presentan como sensores validados.
3. **Given** varios candidatos sin evidencia para distinguirlos, **When** se debe elegir, **Then** se informa de ambigüedad y cómo reducirla, o se solicita selección explícita; no se elige silenciosamente por orden de llegada o intensidad de señal.
4. **Given** un candidato único o elegido explícitamente, **When** se establece el enlace, se validan las capacidades y se prepara la comunicación, **Then** se entra efectivamente en autenticación y se muestra ese estado sin anunciar emparejamiento completo ni glucosa.
5. **Given** ausencia de respuesta en conexión, descubrimiento, preparación o comunicación, **When** vence el límite aplicable, **Then** aparece la etapa fallida y una acción de recuperación, sin carga permanente.
6. **Given** capacidades requeridas ausentes, **When** se valida el candidato, **Then** aparece incompatibilidad y se cierra el intento sin autenticar.

### User Story 4 - Cancelar y recuperar (Priority: P1)

Como usuario, quiero cancelar y volver a intentar sin actividad residual.

**Why this priority**: La terminación incluye errores y abandono voluntario.

**Independent Test**: Cancelar cada etapa, provocar desconexiones y entregar respuestas tardías; comprobar aislamiento de un nuevo intento.

**Acceptance Scenarios**:

1. **Given** búsqueda, conexión, preparación o autenticación en curso, **When** se pulsa «Cancelar», **Then** termina la espera, se libera la sesión y se puede volver a conectar.
2. **Given** error o desconexión con operaciones pendientes, **When** termina el intento, **Then** terminan todas sus esperas y no quedan búsqueda, conexión, suscripciones ni temporizadores activos.
3. **Given** un intento terminado y otro nuevo, **When** llegan respuestas del anterior, **Then** no modifican estado ni datos del nuevo.
4. **Given** destrucción del propietario del intento, **When** no puede continuar, **Then** se cancela y libera la sesión sin iniciar actividad autónoma.

### Edge Cases

- Cancelación simultánea con vencimiento o desconexión: un único resultado terminal y cierre repetido seguro.
- Fallo inmediato al iniciar búsqueda, enlace, suscripción o escritura: misma terminación que ante fallo asíncrono.
- Respuestas duplicadas, tardías o de un candidato desaparecido: no reactivan intentos terminados.
- Regreso desde ajustes sin resolver el bloqueo: explicación vigente sin bucles automáticos.
- Teclado abierto y pantallas pequeñas o redondas: entrada y acciones alcanzables y legibles.
- Fallo después de «Autenticando»: siguen aplicándose límites a comunicación y limpieza, sin prometer compatibilidad criptográfica.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El código DEBE tener entrada visible y accesible al tacto, edición y borrado; conservar ceros iniciales y validar exactamente cuatro cifras de 0 a 9 (historia 1).
- **FR-002**: La acción DEBE llamarse «Conectar sensor», permitir resolver prerrequisitos y no buscar con código inválido. Durante un intento NO DEBE generar duplicados ni cola (historia 1).
- **FR-003**: El recorrido DEBE distinguir permisos pendientes, denegación recuperable y denegación que requiere ajustes; ofrecer recuperación y reevaluar al volver y antes de conectar (historia 2).
- **FR-004**: DEBE distinguir Bluetooth apagado de no disponible, comprobarlo antes de buscar y terminar de forma segura si deja de estar disponible durante la sesión (historia 2).
- **FR-005**: DEBE considerar candidatos con anuncios compatibles, agrupar duplicados y validar capacidades requeridas antes de autenticar. El código NO DEBE tratarse como identidad probada del anuncio (historia 3).
- **FR-006**: Ante candidatos ambiguos DEBE informar con orientación o exigir selección explícita con información mínima diferenciable; NO DEBE inferir identidad por código, orden de llegada o proximidad (historia 3).
- **FR-007**: Toda espera de búsqueda, conexión, descubrimiento, suscripción, escritura o respuesta DEBE tener límite finito. La búsqueda durará como máximo 15 segundos; cada espera de conexión u operación de comunicación, como máximo 20 segundos. Antes del inicio de autenticación rige además un máximo global de 60 segundos de ejecución activa (historia 3).
- **FR-008**: La espera de permisos, ajustes o selección DEBE mostrarse como acción del usuario y permitir abandono; no cuenta como ejecución activa. Continuar exige reevaluar prerrequisitos y NO reinicia silenciosamente el presupuesto global del mismo intento (historias 2 y 3).
- **FR-009**: DEBE mostrar búsqueda, conexión, validación y autenticación como etapas distintas según progreso real. Descubrir servicios o mostrar una etiqueta NO acredita inicio efectivo de autenticación: se exige entrar en ese recorrido tras preparar la comunicación (historia 3).
- **FR-010**: Los errores DEBEN explicar en español etapa, causa y recuperación aplicable. Deben distinguir permisos, Bluetooth, candidato ausente o ambiguo, incompatibilidad, tiempo agotado y desconexión. Un mensaje técnico sin traducir NO DEBE ser la única explicación (historias 2 y 3).
- **FR-011**: DEBE poder cancelarse toda etapa activa, incluida la autenticación existente; la cancelación voluntaria NO DEBE convertirse en error genérico ni disparar reintentos (historia 4).
- **FR-012**: Error, cancelación, desconexión o destrucción del propietario DEBEN terminar operaciones pendientes y liberar búsqueda, conexión, temporizadores y suscripciones. El cierre repetido DEBE ser seguro y las respuestas antiguas NO DEBEN afectar sesiones posteriores (historia 4).
- **FR-013**: Tras finalizar DEBE poder editarse el código y reintentarse explícitamente, sin reconexión automática ni reintentos ilimitados (historias 1 y 4).
- **FR-014**: NO DEBE anunciar autenticación aceptada, emparejamiento completo ni glucosa basándose únicamente en servicios descubiertos o clave calculada localmente (historia 3).
- **FR-015**: NO DEBE añadirse persistencia del código ni exportación o transmisión ajena al recorrido existente. Mensajes y diagnósticos afectados NO DEBEN revelar códigos, claves, identificadores completos ni lecturas personales; diferenciar candidatos requiere solo información mínima y efímera (historias 1 y 3).

### Key Entities

- **Código**: Entrada transitoria de cuatro cifras; no acredita identidad del anuncio ni aceptación remota.
- **Intento**: Acción explícita con etapa, candidato, presupuesto temporal, esperas y resultado; aislada de intentos anteriores.
- **Candidato**: Dispositivo con anuncio compatible, pendiente de validación de capacidades antes de autenticar.
- **Resultado inicial**: Autenticación iniciada, error o cancelación. El primero es un hito, no un resultado final de autenticación.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: En todos los tamaños de reloj declarados para validación se puede introducir y corregir un código sintético con cero inicial, cerrar la entrada y activar «Conectar sensor», sin controles inaccesibles.
- **SC-002**: El 100 % de los escenarios iniciales termina en autenticación iniciada o error comprensible en un máximo de 60 segundos activos; las cancelaciones terminan como tales. Ninguna espera de acción humana aparenta actividad de conexión.
- **SC-003**: Todos los casos de permisos y Bluetooth muestran causa y acción aplicable; resolver el bloqueo permite conectar sin reiniciar la aplicación.
- **SC-004**: Cancelar o detectar desconexión elimina el estado ocupado y permite recuperación en un máximo de 2 segundos; la comprobación de sesión no encuentra recursos activos del intento finalizado.
- **SC-005**: Diez ciclos consecutivos de error o cancelación y reintento no acumulan actividad ni admiten cambios por respuestas antiguas; cada ciclo tiene un único resultado terminal.
- **SC-006**: Todos los casos de candidato ausente, duplicado, incompatible o ambiguo producen el resultado definido, sin afirmar identidad ni autenticación remota no demostradas.
- **SC-007**: La prueba física acredita entrada, permisos, Bluetooth y recorrido hasta autenticación iniciada o error acotado, con versiones y condiciones registradas sin datos personales. Los escenarios sintéticos verifican fallos y limpieza por separado; no acreditan interoperabilidad.

## Assumptions

### Comportamiento observado y base preservada

- Inspección del 2026-10-29: `PairingScreen.kt` presenta cuatro celdas y una entrada de 1 dp sin interacción táctil asociada a las celdas; `MainViewModel.kt` limita longitud y dígitos. Es evidencia de código, no prueba física de usabilidad.
- `MainActivity.kt` solicita permisos al inicio; no completa recuperación de denegaciones ni reevaluación al volver de ajustes. `G7StateMachine.kt` comprueba permisos y Bluetooth antes de buscar.
- `G7Scanner.kt` filtra servicio anunciado y toma el primer resultado con límite de 12 segundos, sin selección entre candidatos.
- `G7GattClient.kt` limita parcialmente descubrimiento a 10 segundos, sin cierre en ese vencimiento; conexión inicial y escrituras carecen de límites propios. Las desconexiones posteriores no terminan todas las operaciones pendientes.
- `G7StateMachine.kt` cierra tras autenticación, pero captura indiscriminadamente errores de ese recorrido y no cubre igual los fallos previos. `G7PairingEngine.kt` ya limita recepción de paquetes a 20 segundos.
- Se revisaron manifiesto, Gradle, pruebas de estados, UUID y el recorrido de autenticación. Las pruebas existentes no acreditan interacción táctil, recuperación de permisos ni limpieza de conexión. No se ejecutan pruebas de aplicación por este cambio exclusivamente documental.
- Se conservan la separación entre búsqueda, comunicación, estado e interfaz y los UUID contrastados. La especificación no autoriza reescritura ni incorporación de código externo.

### Alcance, dependencias y cuestiones pendientes

- Se desarrolla [NEXT-01](../002-g7-protocol-reference/next-features.md#next-01) conforme a la constitución 1.0.0. Solo las diferencias frente a los requisitos y las carencias de verificación generan trabajo posterior.
- Los máximos de 15/20/60 segundos y recuperación de 2 segundos son supuestos de producto verificables, no medidas observadas; el plan puede escoger límites menores por etapa sin ampliarlos.
- Ante ambigüedad basta un error recuperable; una selección explícita es admisible sin exigir identificadores completos ni cambios de protocolo. No se promete vincular anuncio y código.
- La garantía temporal requiere que la aplicación pueda ejecutarse; no promete actualizar una pantalla durante suspensión o terminación del proceso. Al reanudar no debe mostrarse activo un intento obsoleto.
- Iniciar autenticación no cancela su ejecución existente: sus operaciones de comunicación siguen acotadas y sujetas a limpieza. Matemáticas, pruebas criptográficas, confirmación remota, certificados y bonding corresponden a NEXT-02.
- Quedan fuera primera glucosa, parsers, histórico, nube, alarmas, servicio autónomo y reconexión automática. Evitar textos de éxito falsos no implica completar esas capacidades.
- La validación física depende de reloj y sensor disponibles con versiones y condiciones conocidas; está pendiente. Un error acotado valida terminación, pero no demuestra que la vía de autenticación funcione con hardware.
