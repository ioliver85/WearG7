# Plan de implementación — Recuperar el seguimiento tras reinicio

**Rama Git** · `main`  
**Funcionalidad de Spec Kit** · `021-recuperar-seguimiento`  
**Fecha** · 2026-11-15  
**Especificación** · [spec.md](spec.md)

## Resumen

Restaurar un seguimiento activo tras reiniciar el reloj o perder el proceso mediante el servicio existente. Guardar la intención de seguimiento ligada al emparejamiento confirmado. Dejar la pausa como estado persistente prioritario y arbitrar el arranque del reloj, el reinicio del servicio y la actividad desde un único propietario de sesión.

## Contexto técnico

- Kotlin 2.3.21, AGP 9.1.1, Java 17, Android API mínima 30 y objetivo 37. Jetpack Compose para Wear OS, corrutinas y servicio `connectedDevice` existentes.
- Persistencia local con el almacenamiento de preferencias y credenciales existente. El registro contiene modo y referencia opaca al emparejamiento confirmado. Las lecturas y los plazos monotónicos viven en memoria.
- Validación con JUnit y tiempo virtual, compilación debug y aceptación en Pixel Watch 3 con G7 emparejado.
- Objetivo de dos ventanas completas elegibles para la primera lectura y otra lectura en la ventana siguiente. Un solo sensor y un único seguimiento por reloj.

## Comprobación de la constitución

| Principio | Antes del diseño | Tras el diseño |
|---|---|---|
| Evolución desde lo existente | Revisados servicio, almacenamiento, coordinador, pruebas de ciclo de vida y Gradle. | Se mantienen el servicio, el coordinador y las ventanas de recuperación. |
| Datos y estados explícitos | La pausa persiste, el seguimiento activo y su entrega residen en memoria. | La intención persistida y el estado visible tienen ciclos de vida definidos. El éxito exige una lectura válida nueva. |
| Privacidad | Las credenciales confirmadas ya tienen almacenamiento protegido. | Referencia opaca local, sin copiar código, dirección BLE, lecturas ni claves al nuevo registro o trazas. |
| Verificación | Las pruebas de pausa cubren promoción fallida y carreras. | Se amplían con arranque, persistencia, arbitraje y fallo parcial. El reloj real valida SC-001 a SC-005. |
| Experiencia y mantenibilidad | La UI ya distingue pausa, reconexión e impedimentos. | Se reutiliza esa presentación y las acciones existentes. Cada intento y cada arranque fallido libera recursos. |

## Estructura del proyecto

- Diseño en `specs/021-recuperar-seguimiento/` con [investigación](research.md), [modelo](data-model.md), [contrato de usuario](contracts/seguimiento.md) y [guía de validación](quickstart.md).
- `app/src/main/AndroidManifest.xml` declara el receptor de arranque y su permiso.
- `app/src/main/java/com/example/wearg7/service/` concentra admisión, recuperación y ciclo de vida en torno a `FollowupSessionStore`, `G7ConnectionService` y `FollowupPrerequisites`.
- `storage/` amplía `FollowupPausePreference` y la identidad confirmada que expone `AuthenticationProcessProvider`.
- `protocol/` mantiene `FollowupSessionRunner` y `PeriodicGlucoseCoordinator` como camino de adquisición y admisión. `MainActivity`, `MainViewModel` y `ui/` integran el estado restaurado y sus acciones.
- `app/src/test/` amplía `PeriodicLifecycleTest` y las pruebas de almacenamiento y reconexión relevantes. Se conserva un solo módulo.

## Fase 0 — Decisiones

Confirmadas las vías de arranque y las restricciones de Android, la referencia de emparejamiento y la reconstrucción de ventanas. Véase [research.md](research.md).

## Fase 1 — Diseño

1. Migrar la pausa 020 a un único registro versionado. Exponer la identidad de la publicación aceptada realmente recuperada junto con el destino confirmado, mediante la reserva y validación existentes. Un emparejamiento posterior del mismo destino tiene una identidad distinta. Si el seguimiento autorizado vuelve a confirmar credenciales para su mismo sensor, actualizar la referencia desde ese mismo propietario y rechazar recuperaciones con referencias obsoletas.
2. Serializar en el propietario de sesión el arranque inicial, la reanudación y la recuperación automática. Diferenciar procedencia de la entrega del modo de autenticación. Usar identificador de entrega, revisión y generación para validar las suspensiones y callbacks. Reservar la admisión antes de esperar almacenamiento para excluir la conexión manual concurrente.
3. Canalizar `BOOT_COMPLETED`, la entrega nula del servicio recreado y la actividad visible hacia la misma admisión. En el receptor, validar intención, credenciales y requisitos de promoción con trabajo acotado antes de pedir el servicio. Si Bluetooth está apagado pero sus permisos siguen concedidos, admitir el servicio en espera. Cerrar siempre la entrega del broadcast. Para todo arranque aceptado mediante startForegroundService, atender inmediatamente la promoción requerida por Android, incluso si cambió la intención. Después, revalidar autorización antes de BLE y vaciar la reserva y detener el servicio si ya no procede. Mantener la entrada desde la actividad visible y verificar la carrera de revocación entre solicitud y promoción. Si Android rechaza la promoción, liberar la entrega, finalizar sin BLE ni reintentos de promoción en bucle, conservar la intención o pausa durable y exponer el motivo al volver a abrir la app. Comprobar ausencia de excepciones sin controlar y ANR en el reloj. Usar `START_STICKY` en los arranques elegibles y detener explícitamente al perder la elegibilidad de promoción o de seguimiento. Una resolución tardía debe revalidar pertenencia antes de tocar BLE.
4. Reconstruir una semilla de recuperación con generación nueva, destino confirmado, lectura inicial ausente y ruta de credenciales guardadas. Volver a derivar la cadencia desde el reloj monotónico actual y una lectura admitida. Mantener la validación de frescura del protocolo y fijar el umbral en el instante monotónico en que el propietario admite la recuperación y los prerrequisitos permiten iniciar BLE, antes de lanzar el primer intento. Estimar la hora de cada muestra como recepción monotónica menos antigüedad del paquete. Admitir la primera muestra solo si su estimación menos 1 000 ms, margen conservador por resolución de un segundo, alcanza o supera el umbral. Si la muestra queda antes o dentro del margen, seguir buscando una lectura nueva con la cadencia existente. El plazo de aceptación física sigue empezando al estar disponible la plataforma, aunque la admisión interna tarde. Comprobar en reloj que la lectura recuperada es posterior a la previa al corte.
5. Si solo Bluetooth está apagado y el seguimiento sigue autorizado, mantener el servicio promovido en espera con su receptor dinámico. Cancelar adquisición, alarmas de lectura y bloqueos de CPU y esperar el estado ON sin sondeo. Al recibir ON, revalidar modo, generación, asociación y permisos y recuperar aun con WearG7 cerrada. La pausa termina la espera y desmonta el receptor. Si faltan permisos u otro requisito de promoción, suspender intentos y ofrecer la acción al abrir WearG7 o volver de ajustes. La acción «Reintentar» para una asociación válida usa ese sensor. La acción de editar o sustituir invalida la asociación anterior antes de abrir otra búsqueda.
6. Verificar fallos de promoción y escritura, identidad sustituida, arranque simultáneo, pausa durante recuperación y cancelación antes de publicar una lectura. Distinguir parada deliberada de destrucción de actividad o servicio. Validar en el reloj antes de dar por demostrada la recuperación. Comprobar también legibilidad y tacto de estados y acciones en los tamaños afectados según la guía.

## Complejidad

Sin excepciones a la constitución. La detección del arranque añade un receptor y el seguimiento mantiene un único propietario. La aprobación de los resultados de reloj queda para la implementación.
