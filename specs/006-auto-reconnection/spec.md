# Especificación: Reconexión y recuperación automática

> **Revisión del 2026-11-11**. Tras un fallo recuperable, la reconexión inicial de WearG7 busca el mismo sensor sin plazo ni máximo de intentos. Termina al recuperar una lectura, al pulsar Cancelar, al cerrar el proceso o cuando un fallo requiere intervención. Los plazos de conexión y autenticación se aplican después de detectar el sensor. La búsqueda activa se conserva al ocultar la app. Esta revisión sustituye los límites de recuperación del diseño original descrito a continuación.

**Rama de trabajo**: rama actual; sin creación de rama.
**Creada**: 2026-11-02
**Estado**: Implementación local disponible; aceptación física y visual pendiente. Véase [validación](validation.md). Ajustes de coherencia aprobados el 2026-11-02.
**Entrada**: «Reconexión y recuperación automática ante desconexiones».

## Escenarios de usuario y pruebas

### Historia 1 — Recuperar un corte transitorio (Prioridad: P1)

Como usuario del reloj, quiero recuperar una desconexión sin repetir acciones para obtener una lectura del mismo sensor.

**Motivo**: evitar reiniciar manualmente un recorrido por un corte temporal.
**Prueba independiente**: identificar un sensor, provocar un corte antes de la primera lectura, restablecer su disponibilidad y verificar recuperación sin intervención. La simulación no acredita interoperabilidad física.

**Escenarios de aceptación**:

1. **Dado** un extremo BLE objetivo seleccionado según FR-002 en un recorrido activo, **cuando** se pierde la conexión antes de completar la primera lectura, **entonces** aparece «Reconectando» y comienza recuperación automática del mismo sensor.
2. **Dado** un ciclo activo, **cuando** vuelve el objetivo y se cumplen autenticación y guardado confirmado, **entonces** se espera una lectura sin pedir de nuevo el código disponible del recorrido.
3. **Dada** una nueva sesión, **cuando** admite una lectura actual válida, **entonces** declara recuperación completa; conectar o autenticar no bastan.
4. **Dado** otro sensor disponible y el objetivo ausente, **cuando** se reintenta, **entonces** no se conecta al otro ni muestra sus datos.

### Historia 2 — Entender y detener la recuperación (Prioridad: P1)

Como usuario, quiero conocer el progreso, cancelar y entender cuándo debo intervenir.

**Motivo**: evitar actividad y esperas indefinidas.
**Prueba independiente**: mantener el sensor ausente, cancelar durante pausas y conexión, y provocar fallos que necesitan intervención.

**Escenarios de aceptación**:

1. **Dado** un ciclo activo, **cuando** espera o intenta recuperar, **entonces** muestra estado, intento actual de tres y «Cancelar»; en pausa muestra tiempo hasta el siguiente intento.
2. **Dado** un ciclo, **cuando** se cancela o se abandona el primer plano, **entonces** termina en un máximo de un segundo sin reanudarse al volver ni aceptar resultados tardíos.
3. **Dado** un ciclo sin éxito, **cuando** agota tres intentos o diez minutos desde el corte original, lo que ocurra antes, **entonces** cesa y ofrece reintento manual con explicación.
4. **Dado** Bluetooth apagado, permiso perdido, rechazo de autenticación o guardado incierto, **cuando** se detecta, **entonces** cesan los intentos y aparece la acción aplicable. Restituir el requisito no reinicia automáticamente.

### Historia 3 — Reintentar sin mezclar recorridos (Prioridad: P2)

Como usuario, quiero iniciar otro recorrido sin conexiones solapadas ni datos antiguos presentados como nuevos.

**Motivo**: confiar en el origen y vigencia del resultado.
**Prueba independiente**: terminar un ciclo, iniciar otro e introducir respuestas tardías del anterior.

**Escenarios de aceptación**:

1. **Dado** un ciclo terminado, **cuando** se reintenta manualmente, **entonces** comienza un recorrido nuevo solo tras liberar el anterior y resolver bloqueos de credenciales.
2. **Dado** un nuevo intento, **cuando** llegan mensajes o confirmaciones del anterior, **entonces** no cambian su estado ni generan lectura.
3. **Dada** una lectura obtenida, **cuando** se cierra normalmente su conexión, **entonces** no activa recuperación ni borra el éxito acreditado.

### Casos límite

- Cortes repetidos consumen el presupuesto original sin renovar plazo ni contadores.
- Cancelación, lectura y vencimiento simultáneos producen un único resultado; al alcanzar el límite no se admite éxito tardío.
- Ausencia temporal del objetivo y vencimientos de búsqueda/conexión consumen un intento; no autorizan otro sensor.
- Identidad ambigua o cambio de identidad no verificable exige intervención.
- Un corte durante guardado exige resolver su confirmación; un estado pendiente o incierto bloquea nuevos intentos.
- Cancelación, cierre normal tras lectura y salida de pantalla nunca son cortes recuperables.
- Reinicio de proceso/reloj no restaura ciclos ni códigos temporales.
- Cambios de hora no amplían el ciclo ni rejuvenecen lecturas.

## Requisitos

### Requisitos funcionales

- **FR-001**: DEBE recuperar automáticamente desconexiones inesperadas posteriores a seleccionar inequívocamente un extremo BLE objetivo según FR-002 y anteriores a completar la primera lectura, en un recorrido iniciado por el usuario en primer plano y directamente entre reloj y sensor.
- **FR-002**: DEBE mantener el mismo extremo BLE objetivo: misma dirección observada durante el recorrido, seguida de autenticación remota completa de cada nueva sesión antes de admitir lecturas. Esta es la definición de continuidad del perfil inicial; no garantiza identidad física única. Una dirección distinta no puede sustituir al objetivo ni inferirse por nombre, código o señal. Si no aparece la dirección original, se trata como ausencia del objetivo dentro del presupuesto; una identidad ambigua o incoherente exige intervención.
- **FR-003**: DEBE realizar como máximo tres intentos automáticos: el primero cinco segundos después del corte; los siguientes quince y treinta segundos después de terminar el intento anterior. Cada intento comienza al buscar el objetivo y consume una posición aunque no lo encuentre. No habrá intentos simultáneos.
- **FR-004**: El ciclo completo, incluidas pausas y todas las fases, DEBE terminar como máximo diez minutos después del corte original. Cortes adicionales no renuevan plazo ni contador. Cada fase conserva sus límites vigentes y queda además limitada por el tiempo restante del ciclo.
- **FR-005**: Dentro de la recuperación solo permiten otro intento las desconexiones, ausencia temporal del objetivo y vencimientos de búsqueda, conexión o espera de lectura. Cualquier otro fallo DEBE detener el ciclo y mostrar la recuperación correspondiente; un fallo desconocido no se reintenta automáticamente.
- **FR-006**: Permisos perdidos, Bluetooth apagado/no disponible, identidad ambigua, incompatibilidad, rechazo remoto, errores de autenticación, necesidad de renovar credenciales y guardado fallido, pendiente o incierto DEBEN impedir nuevos intentos automáticos. No se solicitan permisos, abren ajustes ni borran credenciales automáticamente.
- **FR-007**: Cada reconexión DEBE cumplir las garantías vigentes de autenticación, aceptación remota y guardado confirmado antes de admitir glucosa. Puede reutilizar material válido disponible del recorrido sin volver a solicitar su código; nunca saltará verificaciones ni interpretará incertidumbre como éxito.
- **FR-008**: DEBE distinguir en español pausa, intento, espera de lectura, recuperación completada, cancelación, agotamiento e intervención necesaria. Mostrará número de intento, máximo, tiempo hasta el próximo intento durante pausas y acción disponible.
- **FR-009**: DEBE permitir cancelar en cualquier fase o pausa. Cancelación, salida del primer plano, detención de la app y agotamiento DEBEN cancelar esperas, liberar conexión y recursos propios, impedir resultados tardíos y dejar cero reintentos programados. El estado visible reflejará la terminación en un máximo de un segundo con pantalla activa.
- **FR-010**: Solo una lectura actual válida de la nueva sesión DEBE declarar recuperación completa. Se preservan unidades, procedencia y admisión de primera lectura: actual con edad inferior a diez minutos, desactualizada desde diez minutos inclusive. Duplicados, datos antiguos, inválidos o ajenos no rejuvenecen lecturas ni prolongan presupuestos.
- **FR-011**: Un dato previo que permanezca visible durante el recorrido DEBE conservar edad y advertencia de desconexión, sin presentarse como recién recibido. Salir de pantalla o reiniciar el proceso lo descarta conforme al alcance temporal vigente.
- **FR-012**: DEBE existir un solo recorrido propietario de conexión y credenciales. Un reintento manual solo comienza tras liberar el anterior y resolver bloqueos de almacenamiento. Respuestas tardías no modifican el recorrido nuevo.
- **FR-013**: Tras cancelar, agotar o requerir intervención, DEBE exigir acción manual para otro recorrido. El cierre normal tras la primera lectura no activa recuperación.
- **FR-014**: NO DEBE añadir persistencia de glucosa/códigos, exportación, envío externo ni registros personales. Las credenciales conservan su protección y ciclo de vida vigentes. Pruebas y ejemplos usan datos sintéticos.
- **FR-015**: Estados y acciones DEBEN ser legibles en superficies redondas de 192 y 227 dp, con objetivos táctiles de al menos 48 dp y acceso a cancelar/reintentar.
- **FR-016**: La validación DEBE separar pruebas sintéticas, revisión visual y ensayos con reloj/sensor reales; ninguna simulación acredita reconexión física o glucosa real.

### Entidades principales

- **Ciclo de recuperación**: objetivo, corte original, plazo global, intentos consumidos, causa y resultado único.
- **Intento de recuperación**: posición, inicio, fase, sesión y resultado.
- **Estado visible**: progreso, pausa restante, causa, lectura temporal opcional con vigencia y acción disponible.

## Criterios de éxito

### Resultados medibles

- **SC-001**: Tres ensayos físicos consecutivos, con corte durante espera de lectura y objetivo disponible de nuevo dentro del primer minuto, obtienen lectura actual válida del mismo sensor sin nueva acción antes de diez minutos desde el corte. Valor, unidad y edad se contrastan con una referencia independiente de la interpretación usada para mostrarlos. Sin esos ensayos, la recuperación real queda pendiente.
- **SC-002**: Todos los casos de ausencia prolongada realizan como máximo tres intentos con pausas de cinco, quince y treinta segundos, sin comenzar antes del instante previsto ni superar diez minutos globales. Las fronteras se verifican con tiempo controlado; físicamente las pausas no exceden en más de dos segundos el instante previsto con la app activa.
- **SC-003**: En todos los casos de cancelación y fallo que exige intervención, cesa recuperación y aparece resultado en un máximo de un segundo con pantalla activa, sin intentos o éxitos tardíos. Volver al primer plano no reinicia.
- **SC-004**: Diez ciclos sintéticos consecutivos, combinando éxito, agotamiento y cancelación, mantienen un solo intento activo, no mezclan sensores/recorridos y no dejan actividad propia tras terminar.
- **SC-005**: Todos los casos de datos inválidos, antiguos o ajenos preservan admisión y vigencia y nunca declaran recuperación completa. Cerrar normalmente tras lectura produce cero intentos automáticos.
- **SC-006**: En revisión visual y táctil de 192 y 227 dp se identifican estado, progreso y acción, y se ejecutan cancelar/reintentar sin recortes que impidan entenderlos, con objetivos de al menos 48 dp.

## Supuestos, alcance y dependencias

- Se adopta recuperación acotada en primer plano sobre primera lectura. No incluye recepción continua, segundo plano, arranque automático tras reiniciar, históricos, nube, alarmas, complicaciones ni decisiones terapéuticas. Mantener recepción después del primer éxito corresponde a otro incremento.
- Tres intentos, pausas de cinco/quince/treinta segundos y diez minutos globales son decisiones iniciales de producto, no latencias medidas ni garantías del sensor.
- Conexión inicial sin objetivo identificado conserva recuperación manual; no se convierte todo error inicial en reintento automático.
- Depende de [autenticación](../004-jpake-sensor-auth/spec.md) y [primera lectura](../005-first-glucose/spec.md). Añade continuidad entre intentos, sin reimplementar esas capacidades ni asumir validación física pendiente como superada.
- Se permite implementar y probar localmente el perfil de continuidad definido en FR-002. El plan debe verificar selección exclusiva de la dirección original y autenticación remota completa por sesión. La aceptación física de este perfil y SC-001 permanece bloqueada hasta completar los ensayos reales, incluida la repetición de J-PAKE tras vínculo previo; las pruebas locales no acreditan identidad física única ni interoperabilidad. Si el sensor real exige cambiar dirección o una ruta de autenticación no soportada, no se infiere un sustituto ni se añade fallback: se requiere revisar el diseño.

### Base observada y diferencia solicitada

- Inspección del árbol local del 2026-11-02, con cambios de primera lectura sin registrar: `G7StateMachine` observa cortes, finaliza el intento y libera sesión/reserva; no programa reintentos.
- `FirstGlucoseReceiver` termina tras primera lectura actual o 120 segundos; el cierre posterior es esperado, no un corte recuperable.
- `MainViewModel` ofrece reintento manual; `MainActivity.onStop` detiene y descarta lectura. `G7ConnectionService` no implementa continuidad en segundo plano.
- Se revisaron Gradle, constitución, interfaz, pruebas de recuperación/ciclo de vida y [validación local de primera lectura](../005-first-glucose/validation.md). Esta informa cobertura sintética con validación visual/física pendiente. No se ejecutaron pruebas para esta fase documental.
- Diferencia nueva: recuperación automática acotada del mismo objetivo, presupuesto compartido, exclusión entre intentos y estados explícitos. Se preserva comportamiento ajeno al alcance.
