# Feature Specification: Búsqueda inicial del sensor hasta diez minutos

> **Vigente desde el 2026-11-11**. Esta revisión sustituye el límite de diez minutos de la búsqueda iniciada con Conectar o Reintentar. WearG7 sigue buscando hasta detectar un candidato o hasta que el usuario pulse Cancelar. Ocultar la pantalla conserva la búsqueda mientras viva la actividad propietaria. Un fallo del escáner, la pérdida de requisitos de Bluetooth o la finalización de la actividad también cierran la búsqueda. Los intentos dirigidos de recuperación automática y las fases posteriores a la detección conservan sus límites.

**Feature Branch**: `main` (existente; sin crear una rama)
**Created**: 2026-11-03
**Status**: Draft — validada para planificación
**Input**: User description: "quiero que el periodo de búsqueda del sensor dure hasta que encuentre el sensor o en su defecto 10 minutos"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Esperar hasta encontrar el sensor (Priority: P1)

Como usuario del reloj, quiero que la búsqueda inicial dure hasta encontrar un candidato válido o alcanzar diez minutos, para evitar repetir búsquedas demasiado breves.

**Why this priority**: Es el cambio solicitado.
**Independent Test**: Presentar un candidato a los ocho minutos y comprobar el paso inmediato a conexión.

**Acceptance Scenarios**:

1. **Given** ausencia de candidatos y condiciones válidas, **When** transcurren 12, 60 o 599 segundos, **Then** continúa buscando y permite cancelar.
2. **Given** búsqueda activa, **When** se acepta un candidato a los 5, 480 o 599 segundos, **Then** termina la búsqueda y comienza la conexión sin esperar al vencimiento.
3. **Given** anuncios no admisibles, **When** se reciben, **Then** no producen un hallazgo ni reinician el plazo. Las repeticiones de un candidato admisible no lo invalidan, no reinician el plazo y no generan conexiones adicionales.
4. **Given** hallazgo justo antes del vencimiento, **When** comienza la conexión, **Then** el plazo de búsqueda no interrumpe la limpieza ni las fases posteriores, que conservan sus límites propios. Un candidato aceptado a los 599,9 segundos sigue siendo válido si la limpieza termina después del segundo 600, salvo cancelación o error.

### User Story 2 - Terminar sin resultados y reintentar (Priority: P1)

Como usuario, quiero saber que el sensor no se encontró tras diez minutos y poder reintentar manualmente.

**Why this priority**: La espera necesita un final claro y recuperable.
**Independent Test**: Mantener ausente el sensor diez minutos y después iniciar un reintento.

**Acceptance Scenarios**:

1. **Given** ausencia de candidatos válidos, **When** se alcanzan 600 segundos desde el inicio efectivo de búsqueda, **Then** se detiene, informa en español que no encontró el sensor y ofrece reintentar.
2. **Given** búsqueda agotada, **When** llega un anuncio tardío, **Then** no inicia una conexión ni modifica el resultado.
3. **Given** búsqueda terminada y recursos liberados, **When** el usuario reintenta, **Then** inicia una única búsqueda con 600 segundos nuevos.

### User Story 3 - Conservar cancelación y errores (Priority: P2)

Como usuario, quiero cancelar durante la espera y conocer los problemas que impiden continuar.

**Why this priority**: Ampliar la espera no debe mantener actividad innecesaria.
**Independent Test**: Cancelar y, en recorridos independientes, retirar permisos o desactivar Bluetooth.

**Acceptance Scenarios**:

1. **Given** búsqueda activa, **When** se cancela, **Then** termina, libera recursos y no conecta por anuncios tardíos.
2. **Given** búsqueda activa, **When** pierde permisos, Bluetooth deja de estar disponible o falla la búsqueda, **Then** termina con la causa y recuperación correspondiente sin esperar diez minutos.
3. **Given** búsqueda activa, **When** se abandona el primer plano o se detiene la app, **Then** conserva la terminación y limpieza del flujo vigente, sin actividad residual.

### Edge Cases

- Hallazgo y vencimiento coincidentes: solo se acepta un hallazgo anterior a 600 segundos; desde ese instante prevalece el vencimiento. Existe un único resultado terminal.
- No se añade espera deliberada para descubrir otros candidatos después de aceptar el primero; una ambigüedad ya detectada impide elegir arbitrariamente.
- Encontrar un candidato no demuestra identidad física, autenticación ni recepción de glucosa.
- Pulsaciones repetidas no crean búsquedas paralelas ni prolongan la activa.
- Anuncios repetidos, ajenos y cambios de hora del reloj no amplían el plazo.
- Una cancelación ya aceptada impide iniciar una conexión por un anuncio coincidente.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Cada búsqueda inicial manual DEBE disponer de hasta 600 segundos desde el inicio efectivo de búsqueda; las comprobaciones previas de permisos y disponibilidad no consumen ese plazo.
- **FR-002**: Sin candidato válido, cancelación o error impeditivo, DEBE continuar hasta ese límite, sin terminar por los anteriores límites de 12 o 60 segundos.
- **FR-003**: Al aceptar el primer candidato válido antes del vencimiento, DEBE terminar la búsqueda y continuar la conexión sin esperar el resto del plazo. Conserva los criterios de admisión y el rechazo de ambigüedades ya detectadas.
- **FR-004**: A los 600 segundos sin hallazgo aceptado DEBE detenerse, informar en español del sensor no encontrado y ofrecer reintento manual. El agotamiento no inicia otra búsqueda por sí mismo.
- **FR-005**: DEBE conservar cancelación, errores y terminación por pérdida de requisitos o salida del primer plano, liberando recursos e ignorando resultados tardíos.
- **FR-006**: DEBE existir una sola búsqueda activa. El reintento posterior dispone de un plazo nuevo; anuncios y pulsaciones durante la búsqueda no lo reinician.
- **FR-007**: El límite del recorrido previo a autenticación DEBE permitir los diez minutos completos de búsqueda y, tras el hallazgo, los límites vigentes de conexión y preparación. El plazo de búsqueda no amplía los límites propios de conexión, autenticación, guardado o recepción de glucosa.
- **FR-008**: DEBE mostrar que sigue buscando y permitir cancelar durante toda la espera. Hallazgo, agotamiento, cancelación y error son estados distinguibles; el hallazgo no se anuncia como autenticación o glucosa recibida.
- **FR-009**: La ampliación DEBE aplicarse a la búsqueda inicial manual sin modificar presupuestos, pausas, número de intentos ni selección del objetivo de la recuperación automática definida en la funcionalidad 006.
- **FR-010**: NO DEBE añadir persistencia, transmisión ni registros de datos personales. Los ejemplos de validación usan datos sintéticos.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: En todos los escenarios sin hallazgo ni interrupción, sigue buscando a los 12, 60 y 599 segundos y termina al alcanzar 600; con pantalla activa muestra el resultado como máximo un segundo después.
- **SC-002**: Para candidatos aceptados a los 5, 480 y 599 segundos, el paso a conexión se muestra en un máximo de un segundo desde la aceptación.
- **SC-003**: Cancelación, error y salida del primer plano dejan cero búsquedas residuales y cero conexiones por anuncios tardíos; con pantalla activa reflejan la terminación en un máximo de un segundo.
- **SC-004**: Tras el agotamiento, el usuario puede identificar que no se encontró el sensor y reintentar manualmente con 600 segundos nuevos, sin búsquedas simultáneas.

## Assumptions

- **Comportamiento observado**: La búsqueda actual usa una ventana de 12 segundos, mantiene un candidato único hasta cerrar la ventana y termina antes al detectar ambigüedad. El recorrido inicial tiene además un límite previo a autenticación de 60 segundos. Las pruebas existentes describen esa espera y la limpieza por cancelación. Se ha inspeccionado código, pruebas y configuración Gradle; no se han ejecutado pruebas ni comprobado hardware en esta fase documental.
- **Requisito nuevo**: Diez minutos y paso inmediato a conexión sustituyen los tiempos y la espera anteriores solo para búsqueda inicial manual. Hallazgo significa candidato admitido, sin afirmar identidad física ni autenticación.
- **Alcance asumido**: La reconexión automática conserva su contrato independiente. No se añade actividad en segundo plano, supervivencia al cierre del proceso, contador visible ni cambios en fases posteriores.
- **Dependencias**: Se conservan permisos, disponibilidad de Bluetooth, admisión, cancelación y garantías de las funcionalidades 003 a 006. Esta especificación prevalece sobre los tiempos y la espera anteriores en su alcance.
- **Pendiente**: El plan debe concretar verificación de tiempos, coincidencias, limpieza y aislamiento de reconexión. La duración real en reloj y transición con sensor requieren validación física; las pruebas sintéticas no acreditan interoperabilidad.
