# Plan de implementación: NEXT-03 — Primera lectura de glucosa

**Rama Git real**: `main` | **Fecha**: 2026-11-02 | **Especificación**: [spec.md](spec.md)

**Entrada**: recibir y mostrar la primera lectura de glucosa real del G7.
El setup resolvió FEATURE_DIR=`specs/005-first-glucose`, FEATURE_SPEC=`specs/005-first-glucose/spec.md` e IMPL_PLAN=`specs/005-first-glucose/plan.md`. Su campo BRANCH=`005-first-glucose` es el identificador lógico resuelto por el script; `git branch --show-current` confirma `main`. No se crea ni cambia rama.

## Resumen

Extender el recorrido existente tras autenticación y publicación durable confirmadas, conservando la misma sesión hasta una primera lectura actual válida o un terminal. Separar recepción, decodificación, admisión y presentación. Corregir el parser observado, añadir canal control, presupuesto independiente y pantalla española; sin servicios, persistencia de glucosa ni dependencias nuevas.

El contrato de protocolo se fija en [contracts/first-glucose.md](contracts/first-glucose.md). La investigación y sus límites están en [research.md](research.md). La compatibilidad física de NEXT-02 y de este incremento no queda acreditada por el diseño.

## Contexto técnico

- **Lenguaje/versión**: Kotlin integrado en AGP 9.1.1; plugin Compose 2.3.21; compatibilidad Java 17. No se fija una versión independiente de Kotlin.
- **Dependencias**: Compose Wear 1.6.1, lifecycle 2.10.0, coroutines 1.10.2, Android BLE y almacenamiento de NEXT-02. Conservar versiones actuales y Gradle 9.3.1.
- **Almacenamiento**: credenciales cifradas existentes intactas; glucosa únicamente en memoria, sin SavedStateHandle ni registros de payload/modelos personales.
- **Pruebas**: JUnit 4.13.2 y coroutines-test existentes; integración JVM con plataforma GATT simulada; comprobaciones manuales visuales y físicas separadas.
- **Destino**: Wear OS, minSdk 30, compile/target 37; superficies redondas 192/227 dp.
- **Tipo**: aplicación Android autónoma, módulo app.
- **Objetivos**: espera máxima 120 s incluyendo preparación control y solicitud; operaciones GATT hasta 5 s subordinadas al restante; presentación hasta 1 s desde max(recepción completa, confirmación exitosa de escritura), cancelación hasta 1 s y vigencia 600 s. Ambos hitos y admisión deben preceder al deadline de120 s; la presentación puede ocurrir como máximo1 s después del segundo hito, sin prolongar recepción ni aceptar éxitos tardíos.
- **Restricciones**: un intento global, un receptor de notificaciones por sesión, memoria acotada, sin recepción continua ni reconexión automática. Conservar cancelación y publicación incierta de NEXT-02.
- **Escala**: una sesión y un resultado temporal; ningún histórico.

## Comprobación de constitución

| Principio | Antes de investigar | Tras el diseño |
| --- | --- | --- |
| I. Evolución existente | Código, pruebas y Gradle revisados | Reutilización de sesión/máquina; correcciones delimitadas del parser; sin reescritura de criptografía |
| II. Datos y estados | Carencias de edad/flags/validación detectadas | Contrato de datos explícito, tiempo monotónico, estados de vigencia y terminal propio |
| III. Privacidad | Sin datos reales en documentos | Sin persistencia de glucosa, modelos redactados, evidencia física sin payload personal |
| IV. Verificación | No confundir 178 pruebas documentadas de NEXT-02 con ejecución actual | Matriz de regresión, integración, visual y sensor; resultados futuros explícitos |
| V. Reloj y mantenimiento | UI mínima existente identificada | Pantalla española separada del protocolo; controles 48 dp, pruebas 192/227 dp y limpieza única |

Gate de diseño aprobado: sin desviaciones constitucionales. El contrato limitado NEXT-03/1 resuelve la política de admisión con restricciones locales explícitas y fuentes trazables; no demuestra semántica normativa completa. Cambiar ese perfil requiere nueva evidencia y revisión previa. La falta de hardware impide cierre físico, no la planificación. Diseño listo para generar tareas; la implementación requiere ejecutar después ese flujo.

## Estructura del proyecto

### Documentación de esta funcionalidad

- plan.md: este plan.
- research.md: decisiones, fuentes y límites.
- data-model.md: entidades, invariantes y transiciones.
- contracts/first-glucose.md: canal, datos y admisión.
- contracts/session-and-ui.md: integración, propiedad, terminales y UI.
- contracts/evidence.md: referencia independiente, tolerancia de edad y medición temporal del ensayo.
- quickstart.md: comprobaciones ejecutables y ensayos manuales.
- tasks.md: salida futura de speckit-tasks; no se genera en esta fase.

### Código existente y cambios previstos

Rutas relativas a la raíz:

- app/src/main/java/com/example/wearg7/bluetooth/: ConnectionPorts, GattSession, G7GattClient y G7ChannelPolicy; ampliar control y presupuesto de recepción, conservar propiedad Android y cierre idempotente.
- app/src/main/java/com/example/wearg7/protocol/: G7StateMachine, G7PairingEngine, AuthenticationInbox, G7Commands y estados/errores; handoff sin huecos y terminal independiente. Añadir FirstGlucoseAttempt/Receiver y SessionNotificationRouter.
- app/src/main/java/com/example/wearg7/glucose/: corregir G7EgvParser y evolucionar GlucoseReading; añadir perfil de admisión y reloj de edad. No modificar backfill.
- app/src/main/java/com/example/wearg7/ui/: integrar GlucoseScreen y estados en G7App/G7UiState; conservar pantallas previas.
- app/src/main/java/com/example/wearg7/MainViewModel.kt y MainActivity.kt: presentación, salida y cancelación en onStop; no introducir servicio.
- app/src/test/java/com/example/wearg7/: ampliar glucose, bluetooth, protocol y lifecycle con fixtures sintéticos independientes.

**Decisión estructural**: ampliar las capas existentes; receptor y política puros, UI sin parsing ni almacenamiento. Mantener CredentialWriter/provider/backend y sus formatos. No crear otro módulo.

## Fase 0 — Investigación

Resolver contrato 4E, estado/flags admitidos, framing, propiedades GATT, continuidad de inbox, presupuesto tras Succeeded y edad/orden. [research.md](research.md) registra decisión, razón y alternativas para cada punto. No tomar los tests antiguos del parser como oráculo.

## Fase 1 — Diseño

1. Contrato y modelo puros; fixtures por campos independientes y regresiones edad/flags.
2. Ingreso de notificaciones continuo con un consumidor lógico por fase; conservar ventanas estrictas de autenticación y fallar cerrado ante overflow.
3. Handoff posterior al guardado confirmado; mantener reserva global y sesión, cambiar a presupuesto de recepción y conservar watchdog de desconexión.
4. Preparar canal control y solicitar una vez; aceptar resultado único; cerrar GATT antes de liberar reserva.
5. Mostrar resultado temporal y edad con reloj monotónico, sin reabrir conexión para refrescar UI.
6. Validación por matriz de quickstart y requisitos, con resultados físicos pendientes si falta equipo.

## Estrategia de verificación y trazabilidad

- FR-001/002/010/012: integración de máquina, presupuesto, permisos, exclusión entre dos ViewModels y ciclo de vida; SC-004/006.
- FR-004/005/006/009: tabla contractual y pruebas negativas/positivas independientes del parser; SC-001/002/003.
- FR-003/007/008/011/014: modelo de presentación, reloj virtual y revisión redonda; SC-003/004/005.
- FR-013: revisión de diff/logging, toString redactado, no serialización ni registros de lecturas.
- FR-015: resultados JVM, visuales y físicos en apartados distintos; SC-001 exige sensor real y un oráculo debug independiente del parser/modelo de producción, contrastado primero mediante mutaciones sintéticas. Las reglas exactas de orden y contraste se fijan en contracts/first-glucose.md y contracts/evidence.md.
- Regresión obligatoria: suite completa existente y build debug tras cambios de código. No ejecutar builds solo por estos documentos.

## Seguimiento de complejidad

Sin nuevas dependencias ni excepciones constitucionales. El router y el terminal separado son necesarios: actualmente el inbox se destruye al autenticar y la sesión sigue ligada a un presupuesto ya terminado. Una mera llamada adicional a parse no resuelve esas carreras.

## Presentación de BAJO

Clasificar 14–39 como BAJO en la admisión tras validar el estado y el indicador de visualización. Se usa el límite de pantalla de Dexcom y se excluye el intervalo que xDrip trata de forma especial, sin atribuir semántica a esos códigos. Representar BAJO sin número en la medición validada, conservando identidad, antigüedad y agenda. Usar la misma etiqueta en primera lectura y seguimiento y verificar la transición a una lectura numérica.

Referencias: [rango de pantalla del G7](https://www.accessdata.fda.gov/cdrh_docs/pdf24/K240902.pdf) y [decodificador 0x4E de xDrip](https://github.com/NightscoutFoundation/xDrip/blob/master/app/src/main/java/com/eveningoutpost/dexdrip/g5model/EGlucoseRxMessage2.java#L47-L59).
