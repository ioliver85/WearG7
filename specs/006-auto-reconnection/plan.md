# Plan de implementación: Reconexión y recuperación automática

**Rama Git real**: `main` | **Fecha**: 2026-11-02 | **Especificación**: [spec.md](spec.md)
**Contexto Spec Kit**: `006-auto-reconnection`. El script setup-plan devolvió este identificador como BRANCH por resolución del directorio; no creó ni cambió la rama Git.

## Resumen

Añadir recuperación acotada en primer plano al recorrido existente de primera lectura. Mantener un propietario de recorrido, extraer un intento de sesión reutilizable dentro de G7StateMachine y coordinar hasta tres intentos secuenciales con pausas 5/15/30 s y límite global de 600 s desde el primer corte. Cada sesión vuelve a ejecutar la autenticación completa vigente y confirma su publicación antes de recibir glucosa. No se añade un protocolo de reanudación con clave persistida.

La selección posterior queda fijada a la dirección BLE observada durante el recorrido. No se infiere rotación de dirección ni identidad mediante nombre, código o señal. Esta continuidad de dirección más autenticación vigente no constituye prueba criptográfica de identidad física única. FR-002 define esta continuidad como garantía del perfil inicial. Se permite implementación y pruebas locales; su aplicabilidad al sensor real y la repetición de J-PAKE son condiciones de aceptación física, pendientes. Si el perfil real no permite esta ruta, no se ampliará silenciosamente el protocolo: será necesaria revisión del diseño antes de habilitar esa variante.

## Contexto técnico

- **Lenguaje y versiones**: Kotlin/Compose plugin 2.3.21; compatibilidad Java 17; AGP 9.1.1 y Gradle 9.3.1 existentes.
- **Dependencias**: coroutines Android/test 1.10.2, Lifecycle 2.10.0, Wear Compose 1.6.1, Bouncy Castle 1.85.2 y security-crypto 1.1.0; sin nuevas dependencias ni actualizaciones.
- **Almacenamiento**: publicación cifrada y coordinador de proceso existentes. Recuperación, objetivo, contadores y código solo en memoria. No persistir glucosa ni añadir lector del almacén legado.
- **Pruebas**: JUnit4 y coroutines-test, puertos sintéticos BLE/almacenamiento, regresiones existentes; revisión Wear redonda y ensayo físico separados.
- **Plataforma**: Wear OS Android, minSdk 30, target/compileSdk 37; una app sin teléfono ni red.
- **Objetivos**: tres intentos como máximo; 600 s globales; terminación visible <=1 s; pausas físicas con tolerancia <=2 s según SC-002; edad preservada.
- **Restricciones**: foreground, una sesión y una reserva propietaria, cero resultados tardíos; E/S final de publicación ya iniciada conserva sus garantías propias.
- **Escala**: un sensor objetivo y un recorrido por proceso; sin recepción continua tras éxito.

## Comprobación de constitución

| Principio | Antes de investigación | Después del diseño |
| --- | --- | --- |
| I. Evolución existente | Código, Gradle y pruebas inspeccionados | Extensión de máquina/puertos/UI; sin reescritura criptográfica ni dependencias nuevas |
| II. Integridad | Conservar contrato 005 | Nueva sesión/generación por intento, solo lectura válida acredita éxito; umbral de diez minutos intacto |
| III. Privacidad | Sin datos reales | Objetivo/código temporales y redactados; publicación cifrada existente; sin exportación |
| IV. Verificación | Evidencia física pendiente reconocida | Matriz automatizada y guías visual/física independientes; no se confunde simulación con interoperabilidad |
| V. Reloj y limpieza | Foreground y cierre explícito | Coordinador cancelable, pausas sin BLE, estados españoles, 192/227 dp y acciones >=48 dp |

Gates documentales aprobados antes y después del diseño; sin desviaciones constitucionales. Aceptación física pendiente no se marca como resultado aprobado. No hay preguntas de diseño abiertas: se adopta deliberadamente el perfil conservador descrito en research.md. Un resultado físico incompatible bloquea la entrega de interoperabilidad y exige revisar ese perfil.

## Estructura del proyecto

### Documentación

    specs/006-auto-reconnection/
      spec.md
      plan.md
      research.md
      data-model.md
      contracts/recovery-session.md
      contracts/recovery-ui.md
      quickstart.md
      checklists/requirements.md

`tasks.md` pertenece a la siguiente fase y no se crea aquí.

### Código afectado o propuesto

    app/src/main/java/com/example/wearg7/
      MainViewModel.kt
      MainActivity.kt
      bluetooth/ConnectionPorts.kt, G7Scanner.kt, SensorCandidate.kt
      protocol/G7StateMachine.kt, G7ConnectionState.kt
      protocol/RecoveryCycle.kt, RecoveryPolicy.kt, SessionAttemptResult.kt (nuevos)
      ui/G7UiState.kt, G7App.kt, RecoveryScreen.kt (nuevo)
    app/src/test/java/com/example/wearg7/
      protocol/ (política, presupuesto, sesiones, carreras)
      bluetooth/ (selección del objetivo y cancelación del scan)
      ui/ (mapeos y acciones)
      AuthenticationLifecycleTest.kt, FirstGlucoseLifecycleTest.kt

Se conserva el módulo app y la separación Bluetooth/protocolo/almacenamiento/UI. G7PairingEngine y los backends cifrados no requieren nuevo protocolo ni formato de almacenamiento.

## Diseño e integración

1. Mantener startDiscovery como entrada del recorrido completo. Separar su ejecución de una sesión en una función interna con resultado tipado: lectura, fallo con fase/categoría y objetivo conocido, cancelación, bloqueo o guardado pendiente. No decidir reintentos leyendo textos/UI ni por Recovery.Retry, que también aparece en fallos no recuperables.
2. Conservar el guard de recorrido y adquirir CredentialWriter una sola vez para el recorrido completo, incluidas pausas. La sesión interna no vuelve a adquirir ni libera la reserva entre intentos. Cierra su router, watchers y GATT antes de devolver resultado. Release único al terminar el recorrido; un trabajador de publicación pendiente conserva su bloqueo independiente.
3. Instalar objetivo al seleccionar Unique por primera vez. Añadir búsqueda dirigida explícita al puerto scanner, sin fallback que ignore objetivo. G7Scanner reutiliza el mismo flujo filtrado por servicio y solo acepta key exacta en recuperación. Otro dispositivo se ignora; múltiples handles incompatibles con la misma identidad se consideran ambiguos. No reutilizar un handle obsoleto sin nueva observación.
4. El primer Disconnected involuntario con objetivo conocido crea RecoveryCycle. Conservar el instante real de observación del corte, no el de completar limpieza. Si llega durante publicación, prevalece StoragePending salvo confirmación ya asentada. Solo después de cerrar la sesión y comprobar bloqueo se programa pausa.
5. Las pausas tienen instante absoluto: máximo entre instante debido y fin de limpieza. Si limpieza impide cumplir tolerancia, documentar fallo de SC-002; no solapar sesiones para alcanzarla. Iniciar intentos solo con now < deadline, requisitos válidos y ciclo no terminado. En cada intento usar min(plazo local, restante global) y vigilancia global, sin renovar por mensajes.
6. Crear AuthenticationAttempt, FirstGlucoseAttempt, router y generación nuevos por sesión. Mantener el código original solo en el recorrido/ViewModel para repetir authenticate completo, con aceptación remota y publicación nuevas. HistoricalConfirmed no autentica la nueva sesión. No abrir CredentialStore.load ni introducir AES abreviado sin contrato propio.
7. Los cortes cancelan el Job hijo de sesión, no el padre del ciclo. Cancelación manual, stop/onCleared y fallo de requisitos invalidan el padre y su generación, incluso durante delay sin sesión. No capturar CancellationException del padre como fallo recuperable. Admitir resultados solo con ciclo y sesión activos y antes del deadline.
8. Mostrar recuperación como estado compuesto con fase, índice y próxima hora monotónica, separado de la presentación de glucosa. El tick visual solo calcula cuenta atrás/edad, nunca dispara intentos. MainViewModel comprueba requisitos al empezar cada intento y refresh puede parar durante pausas. MainActivity mantiene onStop como terminación, sin reinicio en onResume.
9. No conservar lectura del intento cortado en la UI de recuperación: se descarta al cambiar de sesión, elección permitida por FR-011. La lectura exitosa conserva su pantalla y envejecimiento actual; el cierre normal nunca se transforma en recuperación.

## Verificación y entrega

- Automatizar tabla exhaustiva de categorías/fases, fronteras de tiempo y contador, objetivo exacto, llegada tardía, corte antes/después de publicación, padre frente a hijo cancelados, reserva única y limpieza.
- Integrar regresiones de autenticación/publicación: resolución histórica no abre recepción, escritura incierta no admite otro intento y cancelación no promete detener E/S final. Preservar perfil/parser de 005 y no relajar pruebas para hacer pasar recuperación.
- Ejecutar suite y build en implementación; esta fase solo valida documentos. Ver guía [quickstart](quickstart.md) para comandos y ensayos de SC-001..006.
- Gate físico: tres recorridos reales con mismo objetivo y nueva aceptación/lectura; si repetir J-PAKE no es admitido, conservar resultado fallido y detener habilitación de ese perfil. No inventar una ruta con clave guardada.
- Gate visual: superficies redondas 192/227 dp. No se sustituye con compilación o teléfono.

## Seguimiento de complejidad

Sin desviaciones que justificar. La extracción de sesión evita duplicar autenticación/recepción; el ciclo es una política pequeña dentro del propietario actual. No se crea servicio, scheduler persistente ni arquitectura paralela.
