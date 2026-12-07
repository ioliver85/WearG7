# Feature Specification: Base existente de WearG7

**Feature Branch**: `001-existing-pairing-baseline`

**Created**: 2026-10-28

**Status**: Base retrospectiva documentada; validación física pendiente

**Input**: Ingeniería inversa de lo implementado para continuar con Spec Kit.

Esta especificación describe el comportamiento del código de referencia `25f44f6`.
Los requisitos son contratos retrospectivos, no una afirmación de funcionamiento con un
sensor real ni una propuesta de nuevas capacidades. El plan aporta la trazabilidad técnica.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Iniciar el emparejamiento desde el reloj (Priority: P1)

Como usuario, puedo introducir el código de cuatro cifras y lanzar la búsqueda del sensor,
seguir las fases de conexión y ver el resultado local de la derivación de una clave.

**Why this priority**: Es el recorrido principal conectado actualmente a la aplicación.

**Independent Test**: Revisar el recorrido con respuestas sintéticas y, por separado,
realizar la validación en reloj y sensor. La simulación no acredita aceptación por el sensor.

**Acceptance Scenarios**:

1. **Given** la pantalla inicial y permisos concedidos, **When** se introducen cuatro
   cifras, **Then** se habilita la acción EMPAREJAR; con menos cifras permanece deshabilitada.
2. **Given** un intento iniciado y un candidato descubierto, **When** avanza el proceso,
   **Then** se presentan las fases de búsqueda, conexión, descubrimiento y derivación.
3. **Given** que el intercambio local termina sin error, **When** se obtiene una clave,
   **Then** se guarda junto con los metadatos del dispositivo y se presenta el resultado
   local. El texto actual «Emparejado» no constituye confirmación del sensor.

### User Story 2 - Entender el bloqueo y reintentar (Priority: P2)

Como usuario, puedo identificar errores de permisos, Bluetooth, búsqueda o conexión,
y solicitar otro intento con el código que permanece en memoria.

**Why this priority**: Hace observable el resultado de un intento sin ocultar el error.

**Independent Test**: Contrastar los mensajes y acciones con cada estado; comprobar en
reloj la recuperación efectiva, que no está acreditada por las pruebas unitarias actuales.

**Acceptance Scenarios**:

1. **Given** permisos rechazados, **When** se notifica el resultado, **Then** se muestra
   que se necesitan permisos Bluetooth y se ofrece reintentar. No existe una acción
   específica para volver a pedir permisos desde esa pantalla.
2. **Given** Bluetooth desactivado, **When** se inicia un intento, **Then** se muestra
   el error y un acceso a los ajustes de Bluetooth.
3. **Given** que no aparece candidato antes del límite de búsqueda, **When** expira
   ese plazo, **Then** se muestra que no se encuentra el sensor y se ofrece reintentar.
4. **Given** un error representado en pantalla, **When** se pulsa REINTENTAR,
   **Then** se solicita de nuevo el recorrido con el mismo código en memoria.

### User Story 3 - Conocer la base antes de ampliarla (Priority: P3)

Como mantenedor, puedo identificar qué capacidades están conectadas, qué utilidades
existen de forma aislada y qué elementos son esqueletos, con evidencia y límites claros.

**Why this priority**: Permite evolucionar el proyecto sin rehacer trabajo ni asumir
que ya recibe y muestra glucosa.

**Independent Test**: Seguir la trazabilidad de cada requisito y cada archivo de producción
hasta su evidencia, clasificar las pruebas y resolver la feature mediante Spec Kit.

**Acceptance Scenarios**:

1. **Given** la base documentada, **When** se consulta la recepción de glucosa,
   **Then** se identifica un decodificador aislado y se indica que no existe un recorrido
   conectado de recepción continua y visualización.
2. **Given** una capacidad declarada, **When** se consulta su evidencia, **Then** se
   distingue código presente, prueba sintética, ejecución local y validación física.
3. **Given** esta feature seleccionada, **When** se ejecutan los comprobadores de Spec Kit,
   **Then** se localizan especificación, plan, contratos y tareas de la misma feature.

### Edge Cases

- El filtro del código acepta caracteres que se clasifican como dígitos; no se ha
  demostrado compatibilidad del protocolo con dígitos fuera de ASCII.
- La búsqueda elige el primer candidato que coincide con el anuncio; el código no
  selecciona un sensor concreto por el código introducido.
- Errores del escáner fuera del bloque de emparejamiento pueden propagarse sin pasar
  al estado de error de pantalla. No hay garantía general de recuperación.
- Una interrupción mientras se espera una escritura puede dejar la operación pendiente;
  los límites de recepción no equivalen a un plazo global para todo el intento.
- Fragmentos que exceden la longitud esperada pierden el sobrante en el ensamblador.
- Un código incorrecto o una prueba criptográfica remota inválida no tienen un escenario
  negativo demostrado en el motor de emparejamiento.
- El decodificador de lecturas admite bytes adicionales y no verifica integridad completa
  ni validez fisiológica; sus resultados no llegan a la interfaz.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: La aplicación DEBE ofrecer introducción de hasta cuatro cifras y habilitar
  el inicio solo con cuatro cifras y permisos concedidos (US1).
- **FR-002**: La aplicación DEBE solicitar los permisos de búsqueda/conexión aplicables
  al sistema al abrirse, y representar su denegación como error (US1, US2).
- **FR-003**: El intento DEBE comprobar permisos, longitud del código y disponibilidad
  de Bluetooth antes de buscar el primer candidato compatible (US1, US2).
- **FR-004**: El recorrido DEBE distinguir búsqueda, candidato encontrado, conexión,
  servicios encontrados, rondas de intercambio y clave local obtenida (US1).
- **FR-005**: Al terminar el intercambio local, la aplicación DEBE persistir la clave
  protegida y los metadatos del dispositivo, y cerrar esa conexión (US1).
- **FR-006**: Los errores representados DEBEN mostrar su mensaje y permitir solicitar
  otro intento; los mensajes que contienen «Bluetooth» muestran acceso a sus ajustes (US2).
- **FR-007**: La base DEBE documentar las reglas de decodificación de lecturas existentes
  y dejar explícito que no están integradas en el recorrido de usuario (US3).
- **FR-008**: La base DEBE clasificar todos los archivos de producción y relacionar los
  requisitos con código y pruebas o indicar ausencia de cobertura (US3).
- **FR-009**: La base DEBE separar derivación local, autenticación confirmada y recepción
  de lecturas; las dos últimas no se declaran validadas (US1, US3).
- **FR-010**: La base DEBE conservar evidencia de comprobaciones ejecutadas y pendientes,
  y una lista de tareas que no convierta código existente en trabajo por rehacer (US3).

### Key Entities *(include if feature involves data)*

- **Código de emparejamiento**: Cuatro cifras aportadas por el usuario; permanece en
  memoria durante el recorrido, sin persistencia implementada del propio código.
- **Candidato de sensor**: Dispositivo anunciado, nombre opcional y dirección del enlace;
  no implica identidad confirmada mediante el código.
- **Estado de conexión**: Fase observable del intento o mensaje de error.
- **Credenciales locales**: Clave derivada y metadatos opcionales del dispositivo,
  persistidos de forma cifrada; su existencia no acredita aceptación remota.
- **Lectura decodificada**: Valor en mg/dL, instante calculado, tendencia opcional,
  predicción opcional, estado del algoritmo e indicador de solo visualización.
- **Evidencia**: Fuente, alcance y resultado de una revisión, prueba o validación.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Los tres recorridos tienen escenarios de aceptación y cada uno de los diez
  requisitos dispone de trazabilidad y nivel de evidencia explícitos.
- **SC-002**: El 100 % de los archivos de producción queda clasificado como conectado,
  utilidad aislada o esqueleto, sin declarar capacidades por la mera presencia de archivos.
- **SC-003**: Cada comprobación registrada indica resultado y límites; ninguna prueba
  sintética se presenta como prueba de funcionamiento con un sensor real.
- **SC-004**: La documentación puede seleccionarse como una única feature y continuar
  por las fases de revisión y seguimiento sin recrear la implementación existente.

## Assumptions

- El objetivo es establecer una base retrospectiva, sin modificar código de aplicación.
- Los textos y limitaciones actuales se registran como observaciones, no como decisiones
  de producto ratificadas ni excepciones permanentes a la constitución.
- No se aporta evidencia física en esta sesión; los resultados de ejecución local se
  registran en `validation.md` y los límites conocidos en `research.md`.
- Fuera de alcance: corregir autenticación, recepción continua, pantalla real de glucosa,
  reconexión, servicio persistente, backfill, alarmas y decisiones terapéuticas.
- Las nuevas capacidades y correcciones se especificarán como features posteriores.
