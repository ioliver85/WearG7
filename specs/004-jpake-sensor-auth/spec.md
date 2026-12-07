# Especificación: NEXT-02 — J-PAKE compatible y autenticación aceptada por el sensor

**Rama**: `main` (sin crear ni cambiar rama)
**Creada**: 2026-10-29
**Actualizada**: 2026-11-02
**Estado**: Implementación integrada verificada sintéticamente; revisión visual redonda e interoperabilidad reloj/sensor pendientes (ver validation.md)
**Entrada**: Verificar pruebas recibidas; contrastar serialización, ceros iniciales y aleatoriedad de tercera ronda; completar confirmación remota y bonding cuando corresponda; anunciar éxito solo tras aceptación del sensor. El ensayo real termina con aceptación confirmada o error verificable y comprensible.

**Continuación solicitada**: Completar NEXT-02 dentro de esta misma feature, preservando los identificadores. El 2026-11-01 el propietario aprueba expresamente la opción B: guardado pendiente de comprobar si la escritura final ya iniciada queda sin confirmar al cancelar o vencer el plazo. Se actualizan las garantías siguientes; no se acredita implementación terminada.

**Entrada de continuidad (2026-11-02)**: «NEXT-02 — Autenticación. Completar desafío AES y aceptación remota, conectar bonding, integrar almacenamiento y plazos, actualizar UI y validar con reloj/sensor. 20 tareas pendientes; 14/34 completadas». Se mantiene la feature 004, sus requisitos y decisiones aprobadas; esta revisión especifica la finalización y no ejecuta implementación ni ensayos físicos.

## Escenarios de usuario y pruebas

### Historia 1 — Confiar en la autenticación anunciada (Prioridad: P1)

Como usuario del reloj, quiero que «Autenticado» signifique que el sensor ha aceptado este intento, para no confundir un cálculo local con una conexión autorizada.

**Motivo de prioridad**: Es condición necesaria para continuar hacia recepción autenticada.
**Prueba independiente**: Comparar un intento aceptado y otro sin aceptación; los dobles comprueban estados, pero la aceptación real exige reloj y sensor.

**Escenarios de aceptación**:

1. **Dado** un intercambio válido, **cuando** el sensor confirma aceptación y se completa la vinculación requerida, **entonces** se informa aceptación remota de ese intento, distinguiéndola del guardado local; el éxito completo exige además guardado confirmado a tiempo.
2. **Dada** una clave local o bonding completado, **cuando** falta aceptación remota, **entonces** no se anuncia éxito.
3. **Dada** una respuesta remota negativa o una comprobación de clave inválida, **cuando** se recibe, **entonces** termina con error sin aceptación.
4. **Dada** una vía de certificados necesaria pero no disponible o bloqueada, **cuando** se alcanza, **entonces** termina con error explícito sin omitir ese paso.
5. **Dadas** aceptación remota actual y vinculación satisfecha, **cuando** el guardado protegido se confirma dentro del plazo del intento activo, **entonces** se anuncia éxito completo una sola vez y la credencial confirmada se recupera tras reiniciar.
6. **Dadas** credenciales confirmadas anteriores, **cuando** falla el guardado de las nuevas, **entonces** se conservan recuperables las anteriores y no se anuncia éxito completo. Si la escritura final ya iniciada termina tarde, puede recuperarse la nueva credencial como aceptación histórica; no cambia retroactivamente el resultado mostrado ni autentica otra sesión.
7. **Dado** un desafío de comprobación de clave del intento actual, **cuando** la comprobación recibida es inválida o pertenece a otro intento, **entonces** no se envía la respuesta que permite continuar ni se acepta un estado remoto adelantado como autenticación válida.

### Historia 2 — Rechazar intercambios inválidos (Prioridad: P1)

Como usuario, quiero que el reloj detenga intercambios alterados y utilice mensajes compatibles para evitar aceptaciones falsas y rechazos por diferencias de formato.

**Motivo de prioridad**: La autoconsistencia local no acredita compatibilidad.
**Prueba independiente**: Contrastar casos sintéticos de referencia independientes, válidos y alterados, incluidos ceros iniciales y valores límite.

**Escenarios de aceptación**:

1. **Dada** cada ronda recibida, **cuando** su prueba, participante o valores son inválidos, **entonces** se rechaza antes de utilizarla para avanzar o derivar material de sesión.
2. **Dados** casos de referencia con y sin ceros iniciales, **cuando** se contrastan mensajes y resultado compartido, **entonces** coinciden con el contrato documentado; cualquier discrepancia impide declarar compatibilidad.
3. **Dados** nuevos intentos independientes, **cuando** se genera la tercera ronda, **entonces** se emplea aleatoriedad criptográfica fresca sin material efímero fijo heredado.

### Historia 3 — Terminar y recuperarse con una causa comprensible (Prioridad: P1)

Como usuario, quiero identificar la fase fallida y la recuperación disponible sin esperas indefinidas ni aceptaciones reutilizadas.

**Motivo de prioridad**: El ensayo real también debe terminar de manera verificable cuando no hay aceptación.
**Prueba independiente**: Provocar silencio, desconexión, cancelación y fallo de vinculación; comprobar resultado único, limpieza y posterior reintento.

**Escenarios de aceptación**:

1. **Dada** una vinculación requerida, **cuando** se rechaza o falla, **entonces** termina con causa específica sin éxito; una vinculación existente válida evita solicitar otra, pero no sustituye aceptación actual.
2. **Dado** silencio del sensor, **cuando** vence el plazo, **entonces** termina con fase pendiente y recuperación disponible.
3. **Dado** un intento activo, **cuando** se cancela o desconecta, **entonces** abandona la espera y libera recursos de sesión; descarta respuestas remotas tardías. Una escritura final ya iniciada se resuelve separadamente conforme a FR-015.
4. **Dado** un error, **cuando** el usuario consulta el resultado, **entonces** identifica fase, causa comprobada o desconocida y acción disponible, sin secretos ni datos personales.
5. **Dado** un guardado en curso, **cuando** se cancela o se alcanza el menor de los límites de 5 segundos desde su inicio o 120 segundos desde J-PAKE, **entonces** si la escritura final no empezó se impide iniciarla; si empezó y no hay confirmación se muestra «Guardado pendiente de comprobar», sin éxito completo ni promesa de rollback.
6. **Dada** una escritura final sin resolver, **cuando** el usuario intenta otra autenticación, **entonces** se informa que debe resolverse el guardado previo y no se admite ni encola otro intento; puede salir de la pantalla sin esperar a la E/S. Tras resolverla se habilita el reintento y ningún escritor anterior puede reemplazarlo.
7. **Dado** un resultado de guardado pendiente, **cuando** se resuelve en segundo plano o tras reiniciar, **entonces** se distingue guardado confirmado, fallido o aún no comprobable; no se cambia el resultado terminal del intento a éxito completo.

### Casos límite

- Mensajes truncados, sobredimensionados, fragmentados, duplicados, fuera de orden o de otro intento: rechazar inválidos; los duplicados no hacen avanzar dos veces.
- Puntos inválidos o degenerados, escalares fuera de dominio y participante incorrecto: no normalizar entradas inválidas para aceptarlas.
- Código con ceros iniciales: conservarlos. Un rechazo no se atribuye a código incorrecto si la evidencia no lo demuestra.
- Confirmación ausente, desconocida o contradictoria: no equivale a aceptación.
- Bonding completado después de cancelar: no revive el intento.
- Credenciales anteriores: no prueban aceptación actual; conservar una versión recuperable ante fallo o guardado incierto.
- Reinicio o interrupción durante el guardado: no convertir una preparación incompleta en credencial activa; conservar la credencial anterior recuperable.
- Preparaciones abandonadas o huérfanas: retirarlas con trabajo acotado sin afectar credenciales activas, anteriores recuperables ni preparaciones de otro intento.

## Requisitos

### Requisitos funcionales

- **FR-001**: Verificar todas las pruebas recibidas en las tres rondas, con participante, base y dominio correspondientes, antes de usar sus valores para avanzar; detener el intento al rechazar una prueba (historia 2.1).
- **FR-002**: Documentar y contrastar un contrato de representación de puntos, escalares, entradas de prueba y derivación compartida, incluyendo longitudes, signo, prefijos y ceros iniciales. Resolver discrepancias con evidencia independiente antes de afirmar compatibilidad (historia 2.2).
- **FR-003**: Emplear aleatoriedad criptográfica fresca en tercera ronda y nuevos intentos; contrastar con referencia independiente y pruebas controladas sin exponer secretos. Una muestra de salidas diferentes por sí sola no acredita esta propiedad (historia 2.3).
- **FR-004**: Completar el desafío AES de comprobación remota de posesión de clave con un token fresco por intento y la confirmación de aceptación exigida por el recorrido compatible. Verificar la comprobación recibida antes de responder al desafío y admitir aceptación solo después de completar esa respuesta; una comprobación inválida, ajena o adelantada no permite avanzar. Escribir mensajes, derivar una clave y completar bonding no bastan para éxito (historia 1, incluidos escenarios 1.2 y 1.7).
- **FR-005**: Completar y comprobar bonding cuando corresponda, distinguiendo existente, pendiente, aceptado y fallido; evitar solicitudes innecesarias y seguir exigiendo aceptación actual (historia 3.1).
- **FR-006**: Mostrar en español intercambio, confirmación remota pendiente, vinculación requerida, aceptación remota, guardado confirmado/pendiente de comprobar/fallido, cancelación y error como estados distinguibles. Resultado terminal único de la espera por intento; resolución de persistencia separada, sin convertir un terminal pendiente en éxito completo (historias 1 y 3).
- **FR-007**: Terminar la espera de autenticación en un máximo de 120 segundos desde J-PAKE, incluyendo confirmación, bonding y espera de guardado. Al vencer indicar fase; si hay escritura final iniciada sin confirmar, aplicar FR-015. El límite acota la espera del usuario, no garantiza detener E/S ya iniciada. No amplía el límite inicial de NEXT-01 (historia 3.2).
- **FR-008**: Ante cancelación, desconexión, rechazo o vencimiento, detener nuevos avances de sesión, descartar material provisional y liberar recursos de sesión. Mostrar abandono de la espera en ≤2 segundos al cancelar. Impedir iniciar escritura final si todavía no empezó; si empezó, resolverla conforme a FR-015 sin prometer rollback. No admitir otro intento hasta resolver esa operación; eventos remotos antiguos no afectan al posterior (historia 3.3).
- **FR-009**: Informar fase, categoría verificable y recuperación disponible: prueba inválida, mensaje inválido, rechazo remoto, espera agotada, vinculación fallida, desconexión o vía no disponible. Declarar desconocida la causa que no pueda comprobarse (historia 3.4).
- **FR-010**: No persistir material provisional como credencial confirmada ni anunciarlo como tal. Solo aceptación remota comprobada y vínculo satisfecho autorizan guardar. Mantener protección cifrada, versiones aisladas y credencial anterior recuperable ante fallo o incertidumbre. Una escritura final autorizada ya iniciada puede terminar tarde y recuperarse como aceptación histórica; nunca equivale a autenticación de la sesión nueva (caso límite de credenciales).
- **FR-011**: Limitar diagnósticos y evidencias a fases, resultados, tiempos, versiones y condiciones no identificativas; excluir códigos reales, claves, identificadores del sensor, tramas personales y glucosa. No añadir exportación ni transmisión de datos personales (historia 3.4).
- **FR-012**: Si se requiere una vía no soportada o bloqueada, terminar con error explícito y evidencia de etapa alcanzada, sin eludir la exigencia ni incorporar material de procedencia no aclarada (historia 1.4).
- **FR-013**: Preservar recorrido y garantías de NEXT-01 salvo cambios necesarios de autenticación. Excluir primera glucosa, presentación de lecturas, reconexión autónoma, histórico, nube y decisiones terapéuticas.
- **FR-014**: Separar evidencia sintética y ensayo real; este termina con aceptación comprobada o error verificable y comprensible. El error cierra el ensayo, pero no acredita interoperabilidad ni resuelve las incertidumbres afectadas.
- **FR-015**: Acotar la espera de guardado a min(5 segundos desde su inicio, tiempo restante de FR-007). Solo aceptación remota actual, vínculo satisfecho y recibo durable comprobado antes del límite y sin cancelación previa permiten éxito completo. Preparación e identificador de intento no son recibo. Si se abandona la espera antes del inicio final, impedirlo; si la escritura final ya empezó y no se conoce su resultado, informar «Guardado pendiente de comprobar». Admitir su finalización tardía sin éxito retroactivo y sin prometer rollback. Serializar publicaciones y bloquear, sin cola, nuevas autenticaciones hasta resolver la operación pendiente; salir de la pantalla no espera a la E/S (historias 1.5/1.6 y 3.5..3.7).
- **FR-016**: Recuperar registros cifrados completos y su evidencia durable después de reiniciar, conservando el previo ante fallo/corrupción. No seleccionar meros preparados, no elevar legado y retirar huérfanos con trabajo acotado preservando operaciones pendientes. Una publicación tardía confirmada puede recuperarse como aceptación histórica; una operación no verificable mantiene guardado pendiente y bloquea nuevo intento hasta resolverse, sin bloquear UI. La aceptación histórica nunca acredita autenticación actual.

### Entidades clave

- **Intento de autenticación**: fase, plazo, resultado único y evidencia; aislado de otros intentos.
- **Prueba recibida**: participante, ronda, valores y validación antes de usarlos.
- **Confirmación remota**: respuesta vinculada al intento y comprobaciones que sustentan aceptación o rechazo.
- **Vinculación**: necesidad, estado y resultado, distintos de autenticación.
- **Material provisional y credencial confirmada**: confianza y ciclo de vida distintos; descarte del primero y conservación protegida de la segunda tras aceptación.
- **Operación de persistencia**: preparación, escritura final iniciada y resolución durable, distintas del resultado terminal de la espera; conserva el bloqueo de admisión mientras esté pendiente.
- **Evidencia**: caso, origen independiente o simulado, esperado/observado, versiones y condiciones sin información personal.

## Criterios de éxito

### Resultados medibles

- **SC-001**: Cero anuncios de autenticación aceptada en todos los ensayos sin aceptación remota válida, incluidos clave local, bonding aislado y eventos tardíos.
- **SC-002**: El 100 % de casos independientes válidos de la matriz acordada coincide con lo esperado y el 100 % de alteraciones, entradas inválidas y límites se rechaza sin avance indebido.
- **SC-003**: El 100 % de esperas ensayadas termina con resultado único en ≤120 segundos; cancelación visible en ≤2 segundos. Si hay escritura final pendiente, cero nuevos intentos admitidos o encolados; tras resolución se permite reintentar sin actividad acumulada. El plazo no acota la terminación física de esa escritura.
- **SC-004**: Al menos un ensayo con reloj y sensor reales documenta aceptación remota comprobada o error verificable, con versiones y condiciones. Si termina en error, declara compatibilidad real pendiente.
- **SC-005**: Cada categoría de error permite al usuario identificar fase, causa conocida o desconocida y acción disponible; el 100 % de evidencias revisadas carece de secretos y datos personales.
- **SC-006**: En el 100 % de casos ensayados, cero publicaciones sin aceptación remota y vínculo satisfecho, cero promociones de preparados y credencial anterior recuperable. Cancelación/vencimiento antes del inicio final impiden iniciarlo; después producen pendiente si no hay confirmación. Una finalización tardía no cambia el terminal a éxito ni reemplaza una publicación posterior, y se recupera únicamente como aceptación histórica verificada. Los casos válidos confirmados a tiempo producen exactamente un éxito completo. Verificar en casos sintéticos y almacenamiento protegido real, con reinicio en proceso nuevo.

## Supuestos y dependencias

### Comportamiento observado y cambio solicitado

La inspección inicial de 2026-10-29 describía rondas sin verificación integrada y aleatoriedad fija. Es una base histórica, no una descripción vigente de todo el código.

Revisión local de continuidad de 2026-11-01: existen validación de rondas integrada, pruebas criptográficas independientes, tipos de prueba y aceptación remota, política de aceptación, núcleo de plazos y preparación aislada de credenciales. Su presencia no demuestra el recorrido completo. El motor todavía devuelve credenciales tras las rondas; la máquina de conexión las guarda como clave local y cancela el vigilante inicial al comenzar J-PAKE. Falta integrar confirmación remota, vinculación real, presupuesto global y publicación durable con las garantías requeridas. Los tests de almacenamiento incluyen contraejemplos de escrituras tardías; no acreditan una publicación segura. La interfaz mantiene la distinción entre clave local y autenticación aceptada.

Se revisaron código, pruebas y configuración Gradle del módulo actual. Esta especificación no cambia código ni dependencias. [Validación NEXT-01](../003-initial-connection/validation.md) documenta comprobaciones sintéticas y hardware pendiente, sin acreditar interoperabilidad actual.

### Base observada para la revisión de especificación (2026-11-02, anterior a implementación)

- La lista activa contiene 34 tareas: T112..T125 marcadas completadas (14) y T126..T145 pendientes (20). Las partes ya presentes de AES y vinculación no cierran sus tareas de integración. Este recuento describe las casillas revisadas, no certifica ejecución nueva.
- El motor sigue devolviendo material de clave local tras las rondas; la máquina lo guarda y termina como clave local disponible. El desafío AES y su verificación existen como componente con pruebas, pero no están conectados a la aceptación remota en ese recorrido. Hay adaptador de vinculación y pruebas aisladas, sin integración con el sensor acreditada.
- Existen componentes de publicación protegida, recuperación y plazos. La evidencia final registrada en [validation.md](validation.md), cierre T121/T122, informa 16 escenarios y 40 comprobaciones satisfactorias en emulador y recuperación en proceso nuevo. Esta evidencia previa supera la barrera de almacenamiento solo para ese entorno; no se ha repetido durante esta revisión y no acredita autenticación remota, interfaz integrada ni interoperabilidad física. Sustituye el estado parcial anterior de esa barrera, conservado como histórico.
- El cambio restante conecta desafío y aceptación, vinculación, publicación y presupuesto global; después refleja sus estados en la interfaz y los contrasta con reloj/sensor. Se preservan los componentes válidos y las garantías de guardado pendiente aprobadas. Los detalles de integración corresponden al plan.

### Dependencias y cuestiones pendientes

- El propietario aprueba la opción B de [la decisión de publicación](publication-decision.md) el 2026-11-01. Esta revisión sustituye la ausencia absoluta de activación tardía por persistencia incierta explícita y serialización. T121/T122 ya acreditan recibo y recuperación del backend cifrado aislado en el emulador ensayado, según [validation.md](validation.md); este PASS previo no acredita otros entornos ni aceptación remota, UI o lifecycle integrados. Sigue pendiente conectar y verificar ese recorrido con los prerrequisitos del plan, y validar con reloj/sensor. Si cambia el mecanismo de publicación, revalidar la evidencia afectada antes de integrar; no confundir aprobación de contrato, validación del backend y validación del recorrido completo.
- El plan debe actualizarse sobre el código existente y los hallazgos de `tasks.md`, conservando trabajo válido. Debe justificar primero la viabilidad del guardado y su comprobación protegida real antes de habilitar la integración final. No se requiere otra feature ni repetir componentes ya implementados.
- Distinguir tres resultados: requisitos revisados, implementación integrada verificada y ensayo físico ejecutado. Ninguno implica automáticamente el siguiente; el cierre con error de SC-004 no acredita interoperabilidad.

- Seguir [NEXT-02 y su secuencia](../002-g7-protocol-reference/next-features.md#next-02), sobre NEXT-01 y antes de NEXT-03/04. Comprobar las garantías físicas pendientes de NEXT-01 al ensayar la integración.
- Resolver con investigación y vectores independientes UNC-02 (verificación), UNC-03 (representación) y UNC-07 (aleatoriedad) antes de declarar compatibilidad. Son cuestiones de evidencia para el plan, no decisiones de alcance pendientes del usuario.
- [UNC-04](../002-g7-protocol-reference/uncertainties.md#unc-04) mantiene bloqueada la incorporación literal de material de firma/certificados. Si esa vía es necesaria y no hay alternativa verificable disponible, aplicar FR-012. UNC-05 condiciona adaptación externa y distribución; esta especificación no autoriza incorporación ni publicación.
- UNC-01 exige hardware para SC-004: si no está disponible, registrar pendiente sin sustituirlo por simulación.
- Un usuario y un sensor objetivo por intento, con código y prerrequisitos existentes; sin gestión multisensor.
- El plazo de 120 segundos es un objetivo de experiencia asumido para esta fase, incluida interacción de bonding; debe medirse en hardware y no se presenta como tiempo normativo del sensor.
- El plan fijará contratos y significado de respuestas con evidencia verificable; aquí no se inventan comandos, bytes ni decisiones de implementación.
