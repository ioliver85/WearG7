# Especificación: trazas de las fases importantes

**Rama actual**: `main` (sin crear rama en esta fase)

**Creada**: 2026-11-03

**Estado**: Borrador validado para planificación

**Entrada**: «quiero añadir trazas en el codigo para poder visualizar con logcat qué está ocurriendo en todas las fases importantes, busqueda, emperajamiento, etc».

## Escenarios de usuario y pruebas

### Historia 1 - Reconstruir el recorrido (Prioridad: P1)

Como persona que diagnostica el reloj, quiero consultar las trazas en Logcat para
saber qué fases se han ejecutado, cuál está esperando y cómo ha terminado el recorrido.

**Motivo de prioridad**: permite investigar problemas que la pantalla por sí sola no explica.

**Prueba independiente**: ejecutar recorridos controlados de éxito y fallo y reconstruir
sus fases usando únicamente la captura.

**Escenarios de aceptación**:

1. **Dado** un inicio manual, **cuando** se comprueban condiciones previas, **entonces**
   se observa su admisión o rechazo y la causa: entrada, permisos, Bluetooth,
   ubicación, otro recorrido activo o almacenamiento.
2. **Dada** una búsqueda sin candidatos, **cuando** permanece abierta, **entonces**
   se observa inicio, actividad periódica y final por cancelación, fallo o plazo agotado.
3. **Dado** un candidato, **cuando** avanza la ejecución, **entonces** se distinguen
   conexión, servicios, preparación, autenticación, aceptación remota, almacenamiento
   y espera de lectura, sin anunciar fases no completadas.
4. **Dados** datos recibidos, **cuando** se valida o rechaza la lectura, **entonces**
   se registra el resultado técnico sin exponer sus valores y sin confundirlo con
   servicios disponibles o autenticación terminada.

---

### Historia 2 - Entender fallos y recuperación (Prioridad: P2)

Como persona que investiga una interrupción, quiero localizar la operación pendiente,
su causa de terminación y la relación con intentos posteriores.

**Motivo de prioridad**: permite distinguir espera programada, búsqueda y fallo definitivo.

**Prueba independiente**: provocar desconexión, timeout y cancelación en distintas
fases e identificar causa, intento y desenlace mediante sus trazas.

**Escenarios de aceptación**:

1. **Dada** una operación Bluetooth, **cuando** falla, **entonces** se distingue rechazo
   al iniciarla, respuesta de error, timeout o desconexión, con código si está disponible.
2. **Dada** una recuperación automática, **cuando** se programa un reintento, **entonces**
   se identifica ciclo, intento, espera y resultado: recuperado, agotado, cancelado
   o requiere intervención.
3. **Dado** un recorrido activo, **cuando** se cancela o pierde requisitos, **entonces**
   se registra la causa y el cierre de recursos o fallo de cierre, sin continuar
   anunciando actividad del intento terminado.
4. **Dado** almacenamiento pendiente o no resuelto, **cuando** bloquea el recorrido,
   **entonces** se distingue de éxito y fallo de autenticación y se observa su
   resolución posterior cuando ocurra.

---

### Historia 3 - Consultar trazas seguras (Prioridad: P1)

Como propietario, quiero filtrar las trazas fácilmente y revisarlas sin exponer
credenciales, identificadores del sensor o información de glucosa.

**Motivo de prioridad**: el diagnóstico debe preservar la privacidad desde el principio.

**Prueba independiente**: usar información sensible sintética y comprobar una captura
de diagnóstico, una de distribución y el filtro documentado.

**Escenarios de aceptación**:

1. **Dados** valores sensibles sintéticos, **cuando** se recorren las fases, **entonces**
   no aparecen en las trazas ni como derivados que permitan identificar al sensor.
2. **Dada** una versión de distribución, **cuando** se ejecuta el recorrido, **entonces**
   las trazas de esta cobertura de diagnóstico están desactivadas.
3. **Dados** dos recorridos consecutivos, **cuando** se filtra la captura, **entonces**
   se distinguen sus eventos e intentos sin recurrir a identificadores personales.

### Casos límite

- Sin anuncios, anuncios repetidos o varios candidatos: observar sin cambiar selección.
- Cancelación simultánea con detección o timeout: resultado terminal inequívoco.
- Callbacks tardíos: asociarlos al intento original y no presentarlos como progreso
  de otro intento ni como modificación de un resultado cerrado.
- Fallo antes de crear sesión o durante recuperación inicial del almacenamiento:
  mantener una causa consultable sin presuponer que existe una conexión.
- Fallo al detener escaneo o cerrar conexión: distinguir cierre solicitado de
  completado o fallido cuando esa información sea observable.
- Alta frecuencia de anuncios y notificaciones: resumir sin generar una traza por
  repetición o fragmento ni volcar contenido.
- Reinicio de proceso o captura parcial: no suponer continuidad entre procesos
  ni inventar eventos anteriores al inicio de la captura.

## Requisitos

### Comportamiento observado y cobertura pendiente

La implementación actual dispone de un logger de debug con etiqueta `WearG7`.
Los cambios locales previos registran inicio de escaneo, candidato, actividad cada
30 segundos, fin de escaneo, inicio y resultado de búsqueda, algunas etapas de
conexión y autenticación y resultado de sesión. El emparejamiento incluye también
algunos eventos internos de rondas y derivación de clave, sin publicar la clave.

La cobertura sigue siendo parcial: no acredita todos los caminos de requisitos
previos, operaciones Bluetooth, publicación de credenciales, recepción y recuperación,
ni correlación completa. La planificación deberá reutilizar lo existente y definir
solo las diferencias y las verificaciones necesarias. La captura física en reloj
y sensor sigue pendiente.

### Requisitos funcionales

- **FR-001**: Las trazas DEBEN consultarse en Logcat mediante un filtro común
  documentado y una guía breve de captura e interpretación.
- **FR-002**: Cada evento DEBE identificar fase, acción o resultado, severidad y
  referencia temporal. Los eventos de recorrido, intento u operación DEBEN poder
  relacionarse mediante referencias efímeras que no identifiquen sensores o usuarios.
- **FR-003**: DEBEN observarse inicios admitidos y rechazados, con motivos de entrada,
  permisos, disponibilidad de Bluetooth, ubicación, actividad previa y almacenamiento.
- **FR-004**: La búsqueda DEBE registrar inicio, detección compatible, resultado y
  terminación. Mientras permanezca abierta, DEBE emitir actividad cada 30 segundos,
  sin generar eventos adicionales por cada anuncio repetido del mismo candidato.
  La actividad DEBE describir solicitud abierta, sin afirmar que la radio funciona
  o que el sensor transmite cuando no hay evidencia.
- **FR-005**: DEBEN distinguirse inicio y resultado de conexión, descubrimiento y
  validación de servicios, preparación de notificaciones y operaciones relevantes
  de comunicación para autenticación y lectura. Cada operación relevante DEBE
  mostrar inicio, finalización o interrupción sin generar trazas por fragmento.
- **FR-006**: El emparejamiento DEBE distinguir preparación, rondas de intercambio,
  verificación remota, confirmación y vinculación del sistema cuando se utilice.
  Cada fase ejecutada DEBE tener inicio y resultado; las no ejecutadas no se
  presentarán como completadas. Derivar una clave no equivale a aceptación remota.
- **FR-007**: El almacenamiento DEBE distinguir preparación, publicación confirmada,
  fallo, pendiente, no resuelto y recuperación posterior cuando ocurra, sin contenido
  persistido ni ubicaciones que identifiquen al sensor.
- **FR-008**: La recepción DEBE distinguir preparación, espera de lectura, recepción
  validada, rechazo técnico, timeout e interrupción sin valores, tendencias o
  marcas temporales personales de las lecturas.
- **FR-009**: La recuperación DEBE registrar desencadenante, ciclo, número de intento,
  espera prevista y resultado terminal, manteniendo sus límites actuales.
- **FR-010**: Los fallos DEBEN identificar fase, categoría y código técnico disponible.
  Cancelación manual, pérdida de requisitos, timeout y desconexión DEBEN distinguirse.
  Cada recorrido admitido DEBE tener un único resultado global; los resultados
  parciales no se presentarán como éxito de todo el recorrido.
- **FR-011**: La liberación de recursos y sus fallos DEBEN ser observables. Tras cerrar
  un intento no DEBEN aparecer señales periódicas de actividad suyas. Los eventos
  tardíos observables DEBEN asociarse al intento original y reconocerse como
  descartados si ya no pueden cambiar su resultado.
- **FR-012**: Las trazas nuevas y las reutilizadas en esta cobertura NO DEBEN contener
  PIN, claves, certificados, desafíos, respuestas, paquetes, nombres o direcciones
  de sensores, identificadores estables ni sus hashes, lecturas o textos de excepciones
  sin depurar. Solo se permiten etapas, resultados, códigos técnicos, contadores,
  duraciones y referencias efímeras de diagnóstico.
- **FR-013**: El diagnóstico DEBE estar habilitado en debug y desactivado en distribución.
  No se añadirá archivo persistente propio, exportación automática o transmisión
  remota. La retención corresponde a Logcat del dispositivo.
- **FR-014**: El diagnóstico NO DEBE cambiar selección, protocolo, plazos, reintentos,
  publicación, lecturas o interfaz ni introducir esperas de comunicación o almacenamiento.
  Un fallo del diagnóstico no debe abortar el flujo.

### Entidades principales

- **Evento**: observación con fase, acción, tiempo, severidad, resultado y contexto permitido.
- **Recorrido**: ejecución solicitada por el usuario, con posibles reintentos y desenlace global.
- **Intento**: ejecución inicial o de recuperación con operaciones y limpieza propias.
- **Operación**: acción relevante de comunicación o almacenamiento con inicio y resultado.

## Criterios de éxito

### Resultados medibles

- **SC-001**: En recorridos controlados que cubran cada fase de FR-003 a FR-009,
  una persona identifica usando solo la captura el inicio, las fases ejecutadas,
  la última fase alcanzada y el resultado del 100 % de los recorridos.
- **SC-002**: En fallos controlados de prerrequisitos, búsqueda, conexión, autenticación,
  almacenamiento, recepción y recuperación, se identifica fase y causa; cancelación,
  desconexión y timeout se distinguen en todos los casos ejercitados.
- **SC-003**: En una búsqueda sin candidatos de al menos 90 segundos aparecen señales
  separadas por 30 segundos, con tolerancia de 5 segundos en condiciones normales
  de ejecución, y ninguna señal después del cierre.
- **SC-004**: En dos recorridos consecutivos, uno con recuperación, el 100 % de los
  eventos asociados puede atribuirse al recorrido e intento correcto.
- **SC-005**: La revisión de capturas con entradas sensibles sintéticas y de todas las
  rutas de emisión no encuentra datos prohibidos por FR-012. En distribución se
  producen cero eventos de esta cobertura de diagnóstico.
- **SC-006**: Las comprobaciones existentes de búsqueda, cancelación, autenticación,
  almacenamiento y recuperación mantienen sus resultados. Comparar recorridos
  controlados con diagnóstico activado y desactivado conserva selección, desenlaces,
  plazos configurados y liberación de recursos.

## Supuestos

- Se mantiene el alcance de diagnóstico debug ya existente. La persona que captura
  dispone de acceso autorizado al reloj y a Logcat.
- Se cubren las fases existentes hasta la primera lectura y su recuperación;
  no se añaden fases del protocolo, recepción permanente, pantallas o decisiones terapéuticas.
- Las referencias son efímeras y no presuponen continuidad entre procesos.
- Las capturas manuales quedan bajo control de quien las realiza; no hay nuevo envío remoto.
- Las pruebas usan datos sintéticos. La comprobación física requiere reloj y sensor;
  las fases no alcanzadas físicamente se declararán pendientes aunque pasen simulaciones.
- Los nombres concretos de eventos y mecanismos de correlación se decidirán en el plan,
  conservando compatibilidad práctica con el filtro actual.

## Revisión del diagnóstico de glucosa

Ante un dato de glucosa inválido, el Logcat de depuración debe indicar la primera comprobación que falló: indicador de solo visualización, glucosa fuera de rango, tiempo del sensor negativo o antigüedad superior al tiempo del sensor. Se registra una categoría fija, sin valores de glucosa, tiempos del sensor, bytes del paquete ni identificadores del sensor.

El diagnóstico de la respuesta `0x4E` distingue también el marcador de ausencia de lectura de [G7SensorKit](https://github.com/LoopKit/G7SensorKit/blob/main/G7SensorKit/Messages/G7GlucoseMessage.swift#L88-L96). Se identifica por la palabra completa `0xFFFF` de glucosa actual, incluso si el estado del sensor tampoco está listo. Se mantiene el descarte y solo se registra la categoría.
