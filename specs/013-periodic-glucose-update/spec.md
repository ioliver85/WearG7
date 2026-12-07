# Especificación: actualización de glucosa cada cinco minutos

**Feature Branch**: `main` (sin crear rama)
**Created**: 2026-11-03
**Status**: Especificación revisada el 2026-11-11. Seguimiento en primer plano implementado, pendiente de aceptación en reloj y sensor reales.
**Input**: El usuario confirma conexión y primera medición correctas. Solicita nuevas mediciones cada cinco minutos sin modificar nada de la primera conexión.

## Escenarios de uso y pruebas *(obligatorio)*

**Revisión del 2026-11-11**. La reconexión tras un fallo recuperable sigue buscando el mismo sensor hasta recibir una lectura válida o hasta cancelar. Sustituye el límite de intentos y tiempo de recuperación de FR-006 y SC-004. Ocultar la app conserva la reconexión mientras el proceso siga activo. Los errores que requieren intervención y el cierre del proceso finalizan la operación.

### Historia de usuario 1 — Ver las siguientes mediciones automáticamente (P1)

Como usuario que ya ve una primera lectura, quiero recibir las siguientes del mismo sensor sin volver a conectar manualmente ni introducir el código.

**Why this priority**: Evita quedarse mirando indefinidamente el primer valor.
**Independent Test**: Después de una primera lectura, ofrecer tres mediciones posteriores en ventanas de cinco minutos con la app visible.

**Acceptance Scenarios**:

1. **Given** una primera lectura mostrada, **When** llega una medición válida del siguiente intervalo de cinco minutos, **Then** se actualizan conjuntamente valor, tendencia disponible y antigüedad sin intervención.
2. **Given** seguimiento activo, **When** transcurren tres ventanas consecutivas con datos válidos posteriores, **Then** se muestran las tres mediciones por orden y el seguimiento continúa.
3. **Given** dos mediciones del mismo valor pero distinto momento, **When** llega la segunda, **Then** se reconoce como nueva y se actualiza su antigüedad.

### Historia de usuario 2 — Preservar la primera conexión (P1)

Quiero conservar exactamente el recorrido que actualmente funciona hasta mostrar la primera lectura.

**Why this priority**: Es una restricción expresa del usuario.
**Independent Test**: Comparar el recorrido actual y el futuro desde inicio manual hasta presentación de la primera lectura, incluidos fallos y cancelaciones anteriores a ella.

**Acceptance Scenarios**:

1. **Given** un inicio manual, **When** todavía no se muestra una primera lectura válida, **Then** no se activa seguimiento ni se añaden pasos, permisos, diálogos o esperas.
2. **Given** fallo o cancelación antes de la primera lectura, **When** termina el recorrido, **Then** mantiene los estados, límites y opciones actuales y no programa seguimiento.
3. **Given** la primera lectura mostrada por el recorrido actual, **When** empieza el seguimiento, **Then** permanece visible mientras se espera la siguiente.
4. **Given** el recorrido A finalizado y su confirmación de dibujo pendiente, **When** se acepta un nuevo inicio manual B y después llega la confirmación de A, **Then** se descartan la semilla y la confirmación de A, no se inicia su seguimiento y B conserva su recorrido actual sin alteraciones.

### Historia de usuario 3 — Reconocer falta de datos y detener seguimiento (P2)

Quiero distinguir la última medición de una espera o incidencia y poder detener la actividad.

**Why this priority**: Evita confundir un dato antiguo con uno nuevo.
**Independent Test**: Intercalar silencio, duplicados, datos inválidos, desconexión y detención después de una lectura válida.

**Acceptance Scenarios**:

1. **Given** una última lectura válida, **When** no llega otra o llega una repetida, anterior o inválida, **Then** se conserva el valor con su tiempo original y un estado explícito de espera o incidencia.
2. **Given** una lectura sin reemplazo, **When** alcanza diez minutos de antigüedad, **Then** se indica que está desactualizada.
3. **Given** seguimiento esperando o recuperándose, **When** se pulsa detener, **Then** cesan adquisiciones futuras y se liberan recursos sin reinicio automático.
4. Si hay una incidencia recuperable posterior a la primera lectura, la búsqueda dirigida continúa hasta que el mismo sensor entrega una lectura válida o hasta que el usuario pulsa Detener.

### Casos límite

- Primera lectura recibida tarde: referir la siguiente ventana al momento de medición para no acumular retrasos desde cada recepción.
- Duplicados o datos anteriores entre ciclos: no rejuvenecer ni sustituir la última lectura.
- Mismo valor en dos momentos diferentes: admitir la nueva identidad temporal.
- Calentamiento, datos incompletos o ausencia de medición: no inventar valores ni rellenar huecos.
- Bluetooth desactivado o permisos revocados: mostrar causa y acción disponible conservando antigüedad del último dato.
- Detención simultánea con una respuesta: impedir que reactive el seguimiento.
- Ocultar la app, recrear pantalla o terminar proceso: conservar la política actual de ciclo de vida, sin prometer recepción en segundo plano ni reinicio automático.

## Requisitos *(obligatorio)*

### Requisitos funcionales

- **FR-001**: El seguimiento DEBE activarse únicamente después de mostrar una primera lectura válida por el recorrido actual. Hasta ese punto DEBEN preservarse búsqueda, selección, conexión, autenticación, guardado, primera adquisición, temporizaciones, cancelación, errores y recuperación existentes (US2).
- **FR-002**: Después de ese punto, el sistema DEBE obtener automáticamente las siguientes mediciones del mismo sensor con cadencia objetivo de cinco minutos, referida al momento de medición y sin acumular retraso de recepción. No DEBE requerir intervención ni otro código en condiciones normales (US1).
- **FR-003**: Cada medición válida posterior DEBE actualizar conjuntamente la glucosa, la diferencia entre lecturas definida en [Tendencia entre lecturas](../017-tendencia-cinco-minutos/spec.md) y los tiempos de medición y recepción (US1).
- **FR-004**: DEBEN mantenerse las reglas actuales de validez y asegurar continuidad entre ciclos: duplicados, datos anteriores, incompletos o inválidos no sustituyen la lectura ni renuevan antigüedad. Igualdad del valor numérico no impide admitir una medición temporalmente posterior (US1, US3).
- **FR-005**: DEBE conservarse la última lectura durante espera y recuperación con su antigüedad real. La pantalla DEBE distinguir seguimiento activo, incidencia y seguimiento detenido, y marcar desactualización desde diez minutos, como actualmente (US3).
- **FR-006**: Cada adquisición periódica regular se limita a 120 segundos. Ante silencio o desconexión recuperable, la reconexión dirigida al mismo sensor continúa sin plazo global ni máximo de sesiones. Una lectura válida posterior restablece el ciclo normal. Cancelar, un error no recuperable o almacenamiento incierto terminan la recuperación (US3).
- **FR-007**: DEBE existir una acción detener después de la primera lectura, que cancele esperas y recuperación, libere recursos e impida reinicios por respuestas tardías. No DEBE cambiar acciones anteriores a la primera lectura (US3).
- **FR-008**: Solo DEBE existir un seguimiento activo, sin ciclos superpuestos ni selección de sensores alternativos. Cada nuevo inicio manual aceptado DEBE invalidar cualquier semilla o confirmación de presentación pendiente del recorrido anterior, sin cambiar las reglas actuales de admisión del inicio manual ni su conexión o primera recepción (US1, US2, US3).
- **FR-009**: DEBEN conservarse las políticas actuales de visibilidad, minimización y conservación de estado. No se añade recepción en segundo plano, arranque automático, persistencia de lecturas ni transmisión fuera del reloj.
- **FR-010**: La aceptación DEBE incluir regresión del recorrido inicial y ciclos posteriores en reloj y sensor reales. La evidencia sintética se registrará por separado y no acreditará interoperabilidad física.

### Entidades principales

- **Medición validada**: sensor de origen, identidad temporal, valor, unidades, tendencia opcional, momentos de medición y recepción y antigüedad.
- **Seguimiento posterior**: última medición admitida, próxima ventana esperada y estado activo, recuperándose o detenido; comienza después de presentar la primera lectura.
- **Incidencia**: causa, instante de inicio, intentos consumidos y límite de recuperación; no cambia el sensor ni el tiempo del último dato.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: En sesión física con app visible y sensor disponible, se muestran tres mediciones posteriores de ventanas consecutivas de cinco minutos sin intervención, cada una en un máximo de cinco segundos desde que queda validada y admitida como nueva medición del seguimiento, una vez completadas las confirmaciones exigidas por el receptor existente. Este límite se aplica únicamente a las mediciones posteriores y no cambia la recepción ni los tiempos de la primera medición.
- **SC-002**: Todas las regresiones del recorrido inicial conservan secuencia, límites, resultados y acciones existentes, sin nuevos pasos ni permisos; se confirma también conexión y primera lectura en reloj.
- **SC-003**: El 100 % de casos de datos repetidos, anteriores, inválidos o ausentes conserva el tiempo original y muestra desactualización al alcanzar diez minutos. Valores iguales de instantes distintos se reconocen como mediciones diferentes.
- **SC-004**: Una búsqueda de reconexión sigue activa después de diez minutos simulados. Detener durante espera o recuperación impide nuevas adquisiciones durante los siguientes diez minutos simulados.

## Supuestos

- **Comportamiento observado al revisar el código**: después de mostrar la primera lectura válida, la aplicación programa la siguiente adquisición a partir del momento de la última medición. Cada lectura nueva admitida sustituye la anterior. La reconexión iniciada sigue activa al ocultar la app. Si se recupera una lectura mientras la app está oculta, queda disponible al volver y se detiene la agenda periódica.
- **Evidencia y aceptación pendiente**: existe una prueba de tres ventanas consecutivas con tiempo simulado. La primera conexión y lectura se habían observado en un reloj, pero la validación registrada en [validation.md](validation.md) deja pendientes las tres actualizaciones consecutivas con reloj y sensor reales y la comprobación de la pantalla.
- **Antecedente 012**: `specs/012-continuous-glucose/spec.md` describe una propuesta más amplia y cambios relacionados con primera conexión. La nueva especificación delimita la petición actual; no autoriza retomar aquellos cambios ni presume implementado su contenido.
- Cinco minutos es la cadencia objetivo solicitada, no una garantía de emisión puntual del sensor. No se fabricarán datos cuando falten mediciones.
- Se asume uso con app visible para preservar el ciclo de vida actual. Pantalla apagada o recepción fuera de la app requieren otro alcance acordado.
- Los límites de adquisición y recuperación de esta especificación se aplican después de mostrar la primera lectura. La aceptación física incluye comprobar el recorrido inicial antes de observar las tres actualizaciones.
- Fuera de alcance: históricos, gráficos, alarmas, decisiones terapéuticas, cambios de autenticación/emparejamiento y rediseño de primera conexión.
