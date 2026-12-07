# Especificación de funcionalidad: Referencia verificable del protocolo Dexcom G7 y condiciones de reutilización

**Rama de trabajo**: `001-existing-pairing-baseline` (existente; esta operación no crea una rama).
**Directorio de feature**: `specs/002-g7-protocol-reference`
**Creada**: 2026-10-29
**Estado**: Especificación ejecutada documentalmente; estudio y límites registrados en validation.md.
**Entrada**: Establecer una base técnica documentada para completar WearG7 tomando como referencia Juggluco, preservando la arquitectura actual e identificando diferencias, capacidades ausentes, condiciones de reutilización e incertidumbres hasta la primera glucosa.

## Escenarios de usuario y pruebas

### Historia de usuario 1 - Consultar una referencia verificable (Prioridad: P1)

Como responsable de WearG7, quiero consultar una descripción respaldada por fuentes del recorrido desde la búsqueda del G7 hasta la primera glucosa, para decidir los siguientes cambios sin inventar el protocolo.

**Motivo de la prioridad**: Las decisiones posteriores dependen de distinguir evidencia de suposiciones.
**Prueba independiente**: Recorrer el estudio y seguir sus referencias hasta la revisión fijada, sin ejecutar la aplicación ni disponer de sensor.

**Escenarios de aceptación**:

1. **Dado** el repositorio de referencia, **cuando** se consulta el estudio, **entonces** se identifican repositorio, revisión inmutable, fecha de consulta y archivos y símbolos relevantes para las siete etapas de FR-003.
2. **Dado** cada paso del recorrido, **cuando** se revisa su descripción, **entonces** constan mensajes, condiciones y resultados observados con una fuente localizable o una incertidumbre explícita.
3. **Dada** una afirmación de funcionamiento, **cuando** se consulta su evidencia, **entonces** se distingue observación de código, comprobación sintética, inferencia y validación física; lo no comprobado no aparece como éxito.

---

### Historia de usuario 2 - Saber qué conservar y qué falta (Prioridad: P1)

Como mantenedor, quiero comparar la referencia con la base actual para conservar lo válido e identificar correcciones y capacidades ausentes antes de planificar cambios.

**Motivo de la prioridad**: Evita reescrituras innecesarias y confundir componentes aislados con capacidades completas.
**Prueba independiente**: Revisar la comparación contra ambas bases identificadas y comprobar que cada clasificación tiene evidencia y consecuencias explícitas.

**Escenarios de aceptación**:

1. **Dados** los elementos del recorrido, **cuando** se comparan, **entonces** cada uno se clasifica como coincidente, diferente, ausente o pendiente de verificar, con referencias a ambas bases cuando existan.
2. **Dadas** las discrepancias señaladas previamente, **cuando** se revisan, **entonces** se examinan prefijos del hash, serialización criptográfica, verificación de pruebas, tipos de escritura y parser de glucosa, sin dar el diagnóstico previo por confirmado.
3. **Dada** una diferencia, **cuando** se recomienda un cambio, **entonces** se explica impacto, evidencia, dependencias y validación pendiente; no se copia automáticamente el comportamiento de la referencia.
4. **Dados** los hallazgos, **cuando** se consultan los siguientes pasos, **entonces** se ofrece un orden justificado de correcciones y capacidades pendientes hasta la primera glucosa, separado del comportamiento existente.

---

### Historia de usuario 3 - Decidir la reutilización con condiciones explícitas (Prioridad: P2)

Como propietario, quiero conocer la procedencia y condiciones de los elementos candidatos a reutilización para decidir su incorporación futura con información suficiente.

**Motivo de la prioridad**: Una similitud técnica no resuelve las condiciones de incorporación.
**Prueba independiente**: Revisar cada candidato y verificar origen, licencia, avisos, condiciones y conclusión respaldada o decisión pendiente.

**Escenarios de aceptación**:

1. **Dado** un candidato, **cuando** se consulta su ficha, **entonces** se identifican origen, alcance, licencia, avisos y condiciones de incorporación y distribución con fuentes.
2. **Dada** una licencia o procedencia ambigua, **cuando** no puede establecerse una conclusión, **entonces** se registra qué falta resolver y qué incorporación queda bloqueada, sin declarar compatibilidad por defecto.
3. **Dadas** las recomendaciones, **cuando** se revisan, **entonces** se distinguen conservación local, adaptación propuesta, incorporación propuesta y estudio adicional, sin modificar la aplicación.

### Casos límite

- Fuente inaccesible, incompleta o retirada: registrar evidencia disponible y bloqueo sin inventar comandos.
- Cambios posteriores de Juggluco: conservar la revisión fijada y separar los contrastes adicionales.
- Cambios locales no registrados: identificar las diferencias relevantes sin sobrescribir trabajo existente.
- Variantes de sensor o reloj: no extrapolar compatibilidad al G7 europeo o al reloj objetivo sin evidencia específica.
- Error o contradicción en la referencia: registrar el conflicto y la comprobación necesaria sin tratar su código como autoridad del protocolo.
- Ramas opcionales: documentar cuándo aplican certificados, bonding y reutilización de credenciales; marcar lo desconocido.
- Autoría, dependencias o licencias diferentes: revisar cada candidato; la licencia raíz no basta por sí sola.
- Fuentes con secretos o datos personales: no reproducirlos; emplear descripciones o ejemplos sintéticos.

## Requisitos

### Requisitos funcionales

- **FR-001**: El estudio DEBE fijar repositorio, revisión inmutable y fecha de consulta de Juggluco, e identificar archivos y símbolos que sustentan cada etapa.
- **FR-002**: El estudio DEBE identificar la base local comparada mediante revisión y diferencias relevantes no registradas, distinguiendo comportamiento alcanzable, utilidades aisladas y esqueletos.
- **FR-003**: El estudio DEBE cubrir descubrimiento BLE, conexión GATT, J-PAKE, autenticación, certificados, bonding y primera recepción de glucosa, con orden y condiciones de las ramas observadas.
- **FR-004**: Cada etapa DEBE documentar los UUID, comandos, formatos, campos, unidades, marcas temporales, fragmentación cuando corresponda, entradas válidas e inválidas y condiciones de éxito o error necesarios. Cada detalle DEBE tener fuente localizable en la revisión fijada o una incertidumbre explícita; no se inventarán datos faltantes.
- **FR-005**: Cada elemento de FR-003/004 DEBE tener una clasificación única: coincidente, diferente, ausente o pendiente de verificar, con justificación, impacto, límites y referencias a ambas bases cuando existan. Coincidente significa coincidencia observada, no interoperabilidad demostrada.
- **FR-006**: El estudio DEBE confirmar, matizar o refutar con evidencia los hallazgos previos sobre prefijos del hash, serialización criptográfica, verificación de pruebas recibidas, tipos de escritura GATT y parser de glucosa, incluyendo unidades de antigüedad y ubicación y anchura de campos.
- **FR-007**: Las afirmaciones DEBEN distinguir evidencia de código, comprobación sintética, inferencia y prueba física, indicando comprobaciones no realizadas. Derivar una clave no acredita aceptación remota ni recepción de glucosa.
- **FR-008**: Cada candidato a reutilización o adaptación DEBE identificar procedencia, alcance, licencia aplicable, avisos, dependencias necesarias y condiciones de incorporación y distribución, con fuentes y revisión de posibles condiciones diferentes en componentes relacionados.
- **FR-009**: Cada candidato DEBE tener una recomendación justificada: conservación local, adaptación, incorporación o investigación adicional. Una incertidumbre de licencia o permisos DEBE identificar la decisión bloqueada y su vía de resolución; esta feature no autoriza copiar ni cambiar la licencia del proyecto.
- **FR-010**: Cada incertidumbre DEBE registrar asunto, evidencia disponible, consecuencia, decisión afectada y vía de resolución: inspección adicional, otra fuente, comprobación sintética o hardware. La falta de hardware permite cerrar un estudio documental completo, pero mantiene pendiente la interoperabilidad.
- **FR-011**: El estudio DEBE ordenar correcciones y capacidades pendientes hasta la primera glucosa, con motivo, dependencias, elementos conservables y validación requerida. No sustituye especificaciones, planes o tareas posteriores ni autoriza implementarlos.
- **FR-012**: La documentación DEBE estar en español y excluir credenciales, códigos reales, identificadores de sensores y lecturas personales. Los ejemplos necesarios DEBEN ser sintéticos y declararlo.
- **FR-013**: La feature DEBE producir únicamente documentación de investigación y comparación, preservando código, pruebas, dependencias, configuración de aplicación y arquitectura. Excluye instalación, publicación, captura de datos personales y afirmaciones de compatibilidad física sin evidencia.
- **FR-014**: Los resultados DEBEN permitir revisar la cobertura de FR-001 a FR-013 con referencias entre recorrido, comparación, candidatos, incertidumbres y recomendaciones, declarando los resultados parciales o bloqueados.

### Entidades clave

- **Fuente fijada**: Origen, revisión, fecha y localizadores para reproducir una observación.
- **Elemento del recorrido**: Paso, mensaje o campo necesario hasta la primera glucosa, con condiciones y evidencia.
- **Hallazgo comparativo**: Relación entre ambas bases, clasificación, impacto y nivel de evidencia.
- **Candidato a reutilización**: Elemento propuesto, procedencia, condiciones, dependencias y recomendación.
- **Incertidumbre**: Decisión no resuelta, consecuencia y evidencia necesaria.
- **Siguiente alcance candidato**: Corrección o capacidad futura, motivo, dependencias y comprobaciones.

## Criterios de éxito

### Resultados medibles

- **SC-001**: El responsable puede localizar evidencia o una incertidumbre explícita para el 100 % de las siete etapas de FR-003 y los elementos necesarios identificados en ellas.
- **SC-002**: El 100 % de los elementos comparados tienen clasificación, justificación y límites; las cinco áreas de FR-006 reciben una conclusión, incluso si es pendiente.
- **SC-003**: El 100 % de los candidatos tienen recomendación y condiciones respaldadas o bloqueo explícito; ninguno aparece autorizado por simple similitud.
- **SC-004**: Un revisor puede seguir cada recomendación hasta el hallazgo y su evidencia o incertidumbre sin explicaciones orales ni acceso a esta conversación.
- **SC-005**: Todas las incertidumbres tienen consecuencia y vía de resolución; todas las correcciones y capacidades propuestas tienen prioridad razonada y dependencias identificadas.
- **SC-006**: La entrega contiene cero secretos o datos personales y cero cambios en aplicación, pruebas o dependencias; ninguna afirmación de éxito físico carece de evidencia identificada.

## Supuestos y dependencias

- Los destinatarios son propietario, mantenedores y revisores. Los términos técnicos delimitan el objeto documental, no prescriben una nueva implementación.
- La base retrospectiva `001-existing-pairing-baseline` sirve de contexto y debe contrastarse con el checkout al ejecutar el estudio. Sus tareas cerradas no acreditan un MVP operativo.
- La revisión de Juggluco examinada en la conversación es una candidata inicial; su identificación y fuentes se fijarán durante la investigación. Los hallazgos previos deben verificarse, sin presuponer copia directa ni corrección de Juggluco.
- El objetivo posterior sigue siendo una aplicación autónoma para Pixel Watch 3 LTE y G7 europeo. No se añaden móvil, historial, backfill, predicciones visibles, alarmas, nube ni tratamientos. Las dependencias de protocolo relacionadas se documentan sin implementarlas ni ampliar el MVP.
- Se necesita acceso a las fuentes y licencias. Si falta, se declara el bloqueo y no se presenta como concluida la cobertura que no se haya podido revisar.
- El estudio puede aceptarse sin hardware. No requiere compilar una aplicación que no cambia: la validación revisa cobertura, trazabilidad, coherencia, privacidad y preservación del alcance.
- El estudio no decide una nueva licencia para WearG7. Las decisiones de adopción o distribución sin evidencia suficiente quedan pendientes.
