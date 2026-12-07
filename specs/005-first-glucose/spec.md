# Especificación: NEXT-03 — Primera lectura de glucosa del G7

**Rama de trabajo**: rama actual, sin crear una rama nueva.
**Creada**: 2026-11-02
**Estado**: Especificada; pendiente de planificación e implementación.
**Entrada**: «recibir y mostrar la primera lectura de glucosa real del G7».

## Escenarios de usuario y pruebas

### Historia 1 — Ver la primera glucosa real (Prioridad: P1)

Como usuario del reloj, quiero ver la primera lectura válida recibida directamente del G7 después de autenticarme, para comprobar el recorrido completo sin teléfono.

**Motivo**: es el primer resultado útil de la conexión.
**Prueba independiente**: completar el recorrido con reloj y sensor reales y contrastar valor, unidad y edad con el mensaje recibido. La simulación solo acredita comportamiento local.

**Escenarios de aceptación**:

1. **Dada** aceptación remota y guardado confirmado, **cuando** empieza la recepción, **entonces** aparece «Esperando lectura», sin confundir autenticación con glucosa recibida.
2. **Dado** el intento activo, **cuando** llega una lectura válida actual de esa sesión, **entonces** se muestran valor en mg/dL, antigüedad y tendencia disponible.
3. **Dado** un mensaje incompleto, ajeno o no admitido, **cuando** llega, **entonces** no genera una lectura válida ni un éxito.
4. **Dado** un guardado fallido o incierto, **cuando** termina la autenticación, **entonces** conserva su recuperación existente y no inicia recepción.

### Historia 2 — Entender la vigencia (Prioridad: P1)

Como usuario, quiero distinguir una glucosa actual de un dato antiguo y de la ausencia de lectura.

**Motivo**: el valor necesita contexto temporal para entenderlo.
**Prueba independiente**: presentar lecturas sintéticas y avanzar el tiempo, sin requerir autenticación real.

**Escenarios de aceptación**:

1. **Dada** edad inferior a 10 minutos, **cuando** se muestra la lectura, **entonces** aparece su antigüedad en minutos completos sin aviso de desactualización.
2. **Dada** una lectura visible, **cuando** alcanza 10 minutos, **entonces** aparece «Lectura desactualizada» en un máximo de 1 segundo con pantalla activa, sin necesitar otro mensaje.
3. **Dados** solo datos antiguos válidos, **cuando** continúa la espera, **entonces** puede mostrarse el más reciente como desactualizado, sin declararlo primera lectura actual.
4. **Dado** un estado reconocido sin lectura utilizable, **cuando** llega, **entonces** se explica el estado sin inventar un valor. Un estado desconocido se identifica como no interpretable.
5. **Dada** tendencia desconocida, **cuando** se presenta la lectura, **entonces** aparece «Tendencia no disponible», sin suponer estabilidad.

### Historia 3 — Terminar una espera sin lectura (Prioridad: P2)

Como usuario, quiero cancelar o entender el fallo y poder reintentar manualmente.

**Motivo**: evita esperas indefinidas y permite recuperar el control.
**Prueba independiente**: simular silencio, desconexión, permisos perdidos y cancelación; comprobar terminal único y ausencia de cambios tardíos.

**Escenarios de aceptación**:

1. **Dada** ausencia de lectura actual válida, **cuando** transcurren 120 segundos desde iniciar recepción, **entonces** termina con «No se ha recibido una lectura actual» y recuperación manual. Otros mensajes no renuevan el plazo.
2. **Dada** espera activa, **cuando** se cancela o la app deja el primer plano, **entonces** finaliza recepción sin éxito tardío.
3. **Dada** espera activa, **cuando** se pierde conexión o permiso, **entonces** se muestra el error correspondiente y la acción aplicable.
4. **Dado** un intento terminado, **cuando** se reintenta, **entonces** se sigue el recorrido vigente de conexión/autenticación sin presentar el dato anterior como nuevo.

### Casos límite

- Fragmentos, mensajes concatenados y tipos ajenos: solo mensajes completos y admitidos generan lecturas.
- Duplicados o mensajes fuera de orden: no rejuvenecen ni sustituyen por un dato anterior.
- Fecha futura o edad no fiable: no se presentan como lectura actual.
- Llegada al alcanzar 120 segundos: el intento ya venció; no admite éxito tardío.
- Cancelación simultánea con recepción: un único terminal; sin actualizaciones del intento cancelado.
- Cambio de hora: no reinicia el plazo ni rejuvenece datos; si impide determinar edad, se muestra vigencia desconocida.
- Reinicio de proceso: no restaura datos como recién recibidos.
- Resolución tardía del guardado: conserva NEXT-02 y no inicia recepción automáticamente.

## Requisitos

### Requisitos funcionales

- **FR-001**: DEBE permitir un intento de primera lectura entre reloj y G7 en primer plano, sin teléfono ni servicios externos.
- **FR-002**: DEBE iniciar recepción solo tras aceptación remota y guardado confirmado del mismo intento, preservando garantías existentes de autenticación, exclusión y credenciales.
- **FR-003**: DEBE distinguir en español autenticación, espera, lectura actual, desactualizada, estado sin lectura, error y cancelación.
- **FR-004**: DEBE aceptar únicamente lecturas de la sesión activa con mensaje completo y tipo, longitud, glucosa, edad y estado admitidos por un contrato documentado del protocolo. Estados y rangos sin respaldo no se consideran válidos. El plan DEBE fijar ese contrato con evidencia y casos de aceptación/rechazo antes de implementar; los filtros existentes no son por sí solos validación del protocolo.
- **FR-005**: DEBE mostrar el valor recibido en mg/dL, sin predicciones ni datos de ejemplo; la tendencia solo se muestra si tiene interpretación respaldada, indicando su ausencia en otro caso.
- **FR-006**: DEBE distinguir medición y recepción, calcular edad desde medición y mostrar minutos completos. Una edad no verificable impide etiquetar como actual.
- **FR-007**: Una lectura es actual con edad inferior a 10 minutos y desactualizada desde los 10 minutos inclusive. DEBE actualizarse la clasificación sin otro mensaje. Es una regla de presentación del MVP, no un límite clínico.
- **FR-008**: DEBE terminar recepción con la primera lectura actual válida o al alcanzar 120 segundos. Puede mostrar el dato antiguo válido más reciente con advertencia durante la espera, sin declararlo éxito.
- **FR-009**: Duplicados, datos anteriores, mensajes inválidos o estados sin lectura NO DEBEN renovar el plazo ni refrescar la edad. Un fallo que impida continuar DEBE terminar con error explícito. En la misma sesión solo se considera posterior una medición cuyo tiempo desde inicio del sensor y secuencia avanzan ambos respecto al último candidato admitido. Si ambos coinciden es duplicado; si ninguno avanza y alguno retrocede es antiguo; avances contradictorios se consideran no interpretables. Un reinicio o desbordamiento ambiguo de secuencia no se interpreta como avance; los mensajes descartados no cambian la referencia de orden.
- **FR-010**: Cancelación, salida del primer plano, vencimiento y pérdida de conexión/permisos DEBEN finalizar el intento, liberar recepción e impedir cambios tardíos. La salida DEBE reflejarse en un máximo de 1 segundo sin esperar al sensor.
- **FR-011**: Tras la primera lectura actual DEBE cesar la recepción de este intento y conservarse el resultado con edad actualizada mientras siga abierta su pantalla, sin aparentar conexión continua. Un fallo posterior no borra el hecho de recepción ya acreditado.
- **FR-012**: El reintento DEBE ser manual y excluir simultaneidad, sin presentar lecturas previas como nuevas. Abandonar la pantalla de resultado o reiniciar el proceso descarta el dato de este incremento.
- **FR-013**: La lectura se utiliza solo para esta pantalla y permanece temporalmente en memoria. NO DEBE añadirse persistencia de glucosa, exportación, envío externo ni registros con lecturas, identificadores, claves, códigos o tramas personales. Pruebas y ejemplos usan datos sintéticos; la evidencia física registra resultado y condiciones sin datos personales.
- **FR-014**: Valor, unidad, edad, avisos y acciones DEBEN ser legibles en superficies redondas de 192 y 227 dp; acciones táctiles de al menos 48 dp, con salida de espera/error.
- **FR-015**: La entrega DEBE separar pruebas sintéticas, revisión visual y ensayo físico. Solo una lectura contrastada con su mensaje recibido en reloj y sensor reales acredita el recorrido real; sin hardware queda pendiente.

### Entidades principales

- **Intento de primera lectura**: sesión autenticada de origen, inicio, límite y terminal único.
- **Lectura**: valor, unidad, medición, recepción, edad, validez, tendencia opcional y procedencia ligada al intento.
- **Estado visible**: fase, lectura opcional, vigencia, causa de ausencia/error y acción disponible.

## Criterios de éxito

### Resultados medibles

- **SC-001**: En al menos un ensayo con reloj y sensor reales, se admite una lectura actual válida antes de vencer los 120 segundos de espera tras autenticación y guardado, y se muestra dentro del plazo de SC-003, con valor/unidad exactos respecto al mensaje recibido y edad coherente con la medición. El contraste debe usar una referencia independiente de la interpretación de producción y detectar una discrepancia deliberada en prueba sintética. Sin ese resultado queda pendiente o fallido según el ensayo, nunca aprobado por simulación.
- **SC-002**: En todos los casos definidos de aceptación/rechazo, ningún mensaje incompleto, inválido, ajeno o de estado no admitido genera una lectura actual; ningún duplicado rejuvenece datos.
- **SC-003**: Una lectura válida aparece en un máximo de 1 segundo desde el último de estos dos hitos: recepción del mensaje completo y confirmación exitosa de la solicitud. Ambos hitos y la admisión deben producirse antes de vencer la espera de 120 segundos; una confirmación fallida o tardía no permite éxito. La antigüedad siempre se calcula desde la recepción original, sin rejuvenecerla por la confirmación; el aviso de desactualización cambia en un máximo de 1 segundo tras alcanzar 10 minutos con pantalla activa.
- **SC-004**: Todos los escenarios de silencio, desconexión, pérdida de permisos y cancelación muestran su resultado, sin cambios tardíos. El silencio termina a los 120 segundos y el aviso aparece como máximo 1 segundo después.
- **SC-005**: En 192 y 227 dp redondos se comprueban valor, unidad, edad, espera, error y desactualización sin recortes que impidan entenderlos, con acciones de al menos 48 dp que permitan completar o abandonar el recorrido.
- **SC-006**: Diez ciclos consecutivos, incluyendo éxito sintético, cancelación y vencimiento, no dejan recepción activa al terminar ni muestran datos de otro intento; esto no sustituye SC-001.

## Supuestos, alcance y dependencias

- Alcance: un intento acotado en primer plano y una lectura actual. Quedan fuera recepción continua, segundo plano, reconexión automática, históricos, gráficos, nube, alarmas, complicaciones, predicciones y tratamiento.
- Se adopta mg/dL, coherente con el modelo existente. Diez minutos de vigencia y 120 segundos de espera son decisiones de producto verificables, no latencias medidas del sensor ni recomendaciones clínicas.
- NEXT-02 es una dependencia existente, no trabajo a reimplementar. Su aceptación física y revisión visual siguen pendientes según [validación vigente](../004-jpake-sensor-auth/validation.md). Un bloqueo se documentará sin inventar recepción ni ampliar alcance.
- El plan debe resolver con evidencia el contrato de datos y continuidad entre autenticación y recepción. Una incertidumbre que impida distinguir datos válidos bloquea la implementación correspondiente.

### Base observada y diferencia solicitada

- Inspección del 2026-11-02: existen G7EgvParser, GlucoseReading y pruebas sintéticas de parsing; no acreditan recepción real ni validación completa de estados.
- G7StateMachine cierra la conexión tras autenticación. G7App muestra emparejamiento/conexión; GlucoseScreen solo contiene «Sin lectura» y no está integrada. G7ConnectionService no implementa recepción.
- Se revisaron configuración Gradle, constitución y pruebas relacionadas. Los nuevos requisitos cubren estas diferencias sin tratar capacidades existentes como trabajo nuevo. No se ejecutaron pruebas en esta fase documental.
- Validación física y visual son verificaciones futuras; no se añaden datos reales ni credenciales.

## Lecturas por debajo del rango de pantalla

Una lectura `0x4E` válida por debajo de 40 mg/dL se presenta como **BAJO**, sin valor numérico. Es una medición nueva con su propia identidad y antigüedad. Puede iniciar el seguimiento y se sustituye al recibir una medición posterior válida. Los códigos pequeños que xDrip trata de forma especial (0–13), la ausencia de medición y los demás rechazos conservan el descarte. El diagnóstico no publica la glucosa.
