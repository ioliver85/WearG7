# Plan de implementación: actualización de glucosa cada cinco minutos

**Branch**: `main` | **Date**: 2026-11-03 | **Spec**: [spec.md](spec.md)
**Input**: `specs/013-periodic-glucose-update/spec.md`

## Revisión del plan — 2026-11-11

La búsqueda de reconexión pasa a ser dirigida, cancelable y sin plazo. El límite de cada fase de conexión o recepción empieza al localizar el objetivo. Un fallo recuperable de sesión vuelve a abrir la búsqueda tras una pausa corta, siempre con una sola sesión activa.

El seguimiento en primer plano ya está implementado en `main`. Se conserva a continuación el diseño de referencia. La suite con tiempo virtual y la compilación constan en [validation.md](validation.md). El trabajo pendiente está en T030 y T031 de [tasks.md](tasks.md): validar la conexión inicial, tres actualizaciones consecutivas, la presentación y las acciones de recuperación y detención en reloj físico.

Para completar SC-001 se requieren dos observaciones por ciclo: una medición nueva en cada ventana y la latencia desde su admisión por el coordinador hasta su presentación. La pantalla permite comprobar lo primero, incluida una nueva medición con el mismo valor mediante su antigüedad. El observador de depuración de primera glucosa no mide la presentación de la pantalla periódica. Si no se dispone de ambos hitos, registrar por separado el resultado de cadencia y dejar la latencia sin verificar. Si hace falta instrumentarla, limitar la evidencia a tiempos relativos y resultados, sin datos del sensor ni valores de glucosa.

La revisión de los cinco principios mantiene el diseño por composición, la identidad y vigencia de las lecturas, los datos de seguimiento en memoria y la cancelación al ocultar. La conformidad de la experiencia en reloj y la interoperabilidad permanecen pendientes de prueba física.

## Resumen

Añadir un coordinador independiente de seguimiento en primer plano. El recorrido inicial sigue ejecutándose con G7StateMachine, SessionAttempt y FirstGlucoseReceiver actuales, termina, cierra GATT y libera su reserva como ahora. Solo después de confirmar primera lectura dibujada y finalización del job inicial se habilita la espera de la próxima ventana. Cada ventana abre una sesión dirigida nueva al mismo endpoint, reutilizando SessionAttempt en DiscoveryMode.Recovery sin modificar su implementación. Un filtro externo mantiene continuidad entre sesiones.

No se mantienen conexiones abiertas ni se introducen servicios o permisos. No se recupera la arquitectura de 012. Esta fase solo genera diseño; no implementa ni crea tareas.

## Contexto técnico

**Language/Version**: Kotlin según plugin Compose 2.3.21 y configuración Android existente; JVM target Java 17, AGP 9.1.1.
**Primary Dependencies**: coroutines 1.10.2, Lifecycle 2.10.0, Compose/Wear existentes; sin dependencias nuevas ni cambios Gradle.
**Storage**: seguimiento y lecturas en memoria. CredentialWriter existente conserva cifrado y protocolo de publicación; no añadir almacenamiento de glucosa.
**Testing**: JUnit 4.13.2, kotlinx-coroutines-test, fixtures GATT actuales, pruebas de regresión y prueba física de reloj redondo.
**Target Platform**: Wear OS, minSdk 30, compileSdk/targetSdk 37 actuales.
**Project Type**: aplicación Android de un módulo app.
**Performance Goals**: ventana cada 300000 ms según tiempo de medición y presentación dentro de 5 s desde la admisión de una lectura posterior. La adquisición periódica regular está acotada a 120000 ms. La búsqueda de reconexión no tiene un plazo global.
**Constraints**: cero cambios de comportamiento hasta primera lectura dibujada; un único propietario; únicamente app visible; mismo sensor; cancelación estructurada; sin datos personales en logs.
**Scale/Scope**: un sensor y una lectura actual, sin histórico ni reinicio automático.

## Revisión de la constitución

| Principio | Antes de investigación | Después del diseño |
| --- | --- | --- |
| I. Evolución del código | Inspeccionados motor, receptor, estado, ViewModel, UI, puertos, Gradle y pruebas | PASS: se añade coordinador; motor inicial y receptor permanecen intactos |
| II. Integridad y estados | Identificada admisión local por sesión y umbral actual de 10 min | PASS: identidad entre ciclos, reloj monotónico, estado separado y última lectura inmutable |
| III. Privacidad | Reserva y publicación existentes revisadas | PASS: solo memoria, código efímero, sin exportación ni nuevos logs personales |
| IV. Verificación | Pruebas actuales no acreditan seguimiento | PASS de diseño: regresión inicial, tiempo virtual y validación física definidas; pendientes de ejecución |
| V. Experiencia y mantenimiento | Ocultar app cancela conexión actual | PASS: conservar lifecycle, UI española y detener con limpieza acotada |

Sin excepciones constitucionales. La validación física es un requisito de aceptación pendiente, no una incógnita de diseño ni evidencia obtenida.

## Estructura del proyecto

### Documentación de la funcionalidad

```text
specs/013-periodic-glucose-update/
  spec.md
  plan.md
  research.md
  data-model.md
  contracts/periodic-followup.md
  quickstart.md
  checklists/requirements.md
```

### Código fuente desde la raíz del repositorio

```text
app/src/main/java/com/example/wearg7/
  MainViewModel.kt                 integración y cancelación posteriores
  MainActivity.kt                 paso de callbacks posteriores a UI
  protocol/
    PeriodicGlucoseCoordinator.kt  nuevo propietario del seguimiento
    FollowupSessionRunner.kt       nueva sesión dirigida y reserva por intento
    FollowupTargetTracker.kt       nuevo decorador pasivo de selección
  glucose/
    PeriodicReadingPolicy.kt       nuevo filtro entre sesiones y agenda
  ui/
    PeriodicGlucosePresentation.kt nuevo estado separado del inicial
    G7App.kt                       ruta de seguimiento posterior
    GlucoseScreen.kt               señal posterior al dibujo, sin alterar recepción
app/src/test/java/com/example/wearg7/
  protocol/                       agenda, runner, límites y carreras
  glucose/                        continuidad y tiempos
  ui/                             presentación y detener
```

**Structure Decision**: conservar el módulo y la separación actuales. El seguimiento se integró mediante composición en el ViewModel y adaptadores, preservando las expectativas de las pruebas de primera lectura. La validación física utilizará esa implementación y el protocolo existente.

## Fase 0 — Investigación resuelta

Véase [research.md](research.md). Decisiones cerradas: sesiones nuevas dirigidas, captura pasiva del endpoint, doble condición de arranque, agenda monotónica y filtro externo. Se descartan mantener GATT y alterar receptor o máquina inicial.

## Fase 1 — Diseño

### Frontera protegida

1. El ViewModel crea un tracker por recorrido y pasa su decorador al motor inicial. Cada llamada delega exactamente una vez con mismos argumentos, excepciones y resultado. Solo registra en memoria la selección Unique devuelta y su generación; no busca, conecta ni publica por su cuenta. Capturar también la selección dirigida exitosa de recuperación inicial, sin permitir cambio de endpoint.
2. El job inicial ejecuta machine.startDiscovery como ahora y deja finalizar todos sus finally. Tras su retorno normal y estado Received válido, crea una semilla efímera con endpoint capturado, lectura e identidad de recorrido. Si falta endpoint, no iniciar seguimiento ni repetir búsqueda libre; conservar lectura y explicar imposibilidad de seguir.
3. La UI confirma que ha dibujado esa lectura en estado Received. El callback no espera ni bloquea dibujo: encola una señal idempotente. Si el dibujo precede a la finalización del job, se conserva la señal y se exige igualmente finalización. No usar GlucoseEvidence como mecanismo de producción.
4. Solo con ambas condiciones y hostVisible se crea un coordinador. La pantalla inicial y su tiempo hasta primera medición no esperan al seguimiento. Señales antiguas, repetidas o tras cancelación no hacen nada. Cada nuevo inicio manual aceptado invalida atómicamente la generación, semilla y ack pendientes del recorrido anterior antes de procesar nuevas señales. Se conservan las reglas actuales que aceptan o rechazan ese inicio; un inicio rechazado no invalida el recorrido vigente. Si termina A, se acepta B y llega después el ack de A, no se crea coordinador para A ni se altera B.

### Sesiones posteriores

El runner adquiere CredentialWriter para cada intento posterior y libera en finally únicamente si lo adquirió. SessionAttempt recibe writer reservado sin acquire/release propios, como el adaptador ya existente. Usa un CandidateScanner cuya única ruta permitida es search(target, trace); valida igualdad del endpoint y rechaza cualquier selección distinta. Ejecuta SessionAttempt con DiscoveryMode.Recovery, autenticación y recepción actuales. No usa startDiscovery del motor inicial para evitar búsqueda manual y recuperación anidada.

Mientras exista seguimiento activo, el ViewModel rechaza nuevos inicios manuales, edición del código y dobles arranques, incluso entre ventanas cuando no existe reserva activa; detener permite iniciar un nuevo recorrido manual una vez completado cleanup. Esta exclusión solo se aplica después del doble hito y no altera la admisión inicial. Los cambios de prerequisites se entregan también al coordinador para detenerlo ante permisos o Bluetooth no disponibles.

Cada intento completo (reserva, búsqueda, conexión, autenticación, adquisición y cierre) tiene presupuesto externo de 120 s; el receptor conserva sus 120 s internos, limitados por el presupuesto exterior. Cancelación debe esperar cleanup antes de liberar reserva y permitir otro intento. Nunca hay dos conexiones ni dos reservas simultáneas. StoragePending/Unresolved prevalecen sobre un timeout genérico: detener y exponer intervención sin alterar el almacenamiento incierto ni reiniciarlo.

El resultado solo puede reemplazar la lectura visible si es Received válido, vigente y posterior a la última admitida. Los estados intermedios del runner se traducen a estado de seguimiento y no sobrescriben la lectura con Waiting sin datos. Una respuesta repetida finaliza su sesión normalmente pero se clasifica externamente como sin avance; no dispara un bucle inmediato ni reinicia presupuesto de incidencia.

### Agenda y recuperación

Usar elapsedRealtime inyectado en todo el seguimiento. Próxima ventana = receivedElapsedMs + 300000 - ageAtReceptionMs. Si ya pasó, ejecutar un único intento inmediato, sin recuperar ventanas históricas ni solapar ciclos. Un nuevo dato posterior recalcula la ventana desde su propia medición; los duplicados nunca la recalculan.

La incidencia empieza al observar silencio, falta de avance o desconexión del intento regular. El coordinador espera 5 s y abre una búsqueda dirigida sin temporizador, que acepta el primer anuncio que coincide con el objetivo. Tras un fallo recuperable de conexión o lectura, cierra la sesión y vuelve a buscar tras la pausa. Una lectura válida posterior cierra la incidencia. Cancelar, un fallo no recuperable, un bloqueo de admisión o una publicación incierta finalizan la operación.

### Estado, ciclo de vida y privacidad

Mantener un StateFlow de seguimiento separado del estado inicial. Antes del doble hito, la salida del ViewModel es exactamente la del motor actual. Después, renderizar última lectura y estado Esperando próxima medición / Actualizando / Recuperando / Seguimiento detenido; conservar formato de unidades y umbral actual de diez minutos. Detener seguimiento es una acción nueva posterior que conserva lectura; no reutilizar MainViewModel.stop que hoy la descarta.

Al ocultar la app se conserva una reconexión en curso. Si la lectura se recupera mientras sigue oculta, se conserva el dato y se detiene la agenda periódica. Cancelar o destruir el propietario libera la búsqueda. Se conserva el manejo del diálogo de emparejamiento del sistema.

El código necesario para autenticar sesiones posteriores permanece en memoria únicamente durante el seguimiento; no se registra ni se copia a documentos. Limpiar referencias al terminar, sin prometer borrado físico de Strings. Endpoint y lecturas no se incluyen en diagnósticos ni se persisten. No hay notificación ni servicio.

### Verificación prevista

- Regresión inicial: comparación de secuencia de llamadas/estados con y sin integración hasta primer dibujo, incluidos autenticación lenta, publicación pendiente, fallo, cancelación y ocultación; sin intentos del runner antes del doble hito.
- Tracker transparente: mismas llamadas/resultados/fallos, endpoint fijo, identidad nueva y rechazo de resultado tardío.
- Tiempo virtual: tres ciclos, lectura recibida tarde, mismo valor con nueva identidad, duplicado, anterior, ausencia de tendencia, 599999/600000 ms, no avance y deadline exacto.
- Concurrencia: doble señal UI, stop en acquire/publicación/espera, respuesta tardía, nueva sesión tras stop, ocultación, reserva y cierre una sola vez. Añadir la intercalación fin de A → inicio manual B aceptado → ack tardío de A: cero seguimiento de A y recorrido B intacto.
- Presentación posterior con confirmación retrasada: el presupuesto de cinco segundos empieza solo cuando el receptor completa sus confirmaciones y el seguimiento valida y admite la nueva medición; comprobar dibujo dentro de ese presupuesto, sin cambiar el receptor ni la primera medición.
- Comandos y prueba física en [quickstart.md](quickstart.md). No ejecutar compilación por este cambio solo documental.

## Justificación de la complejidad

No hay violaciones que justificar. El coste nuevo es un coordinador con runner y filtro externos: evita modificar el recorrido protegido y mantiene reutilización del protocolo. No se añaden servicios, dependencias, capas de almacenamiento ni cambios de arquitectura global.
