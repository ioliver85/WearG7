# Plan de implementación de lecturas en segundo plano

**Rama Git** `main` · **Fecha** 2026-11-11 · **Entrada** [Especificación 016](spec.md)

## Resumen

Tras la primera lectura validada y mostrada, transferir el seguimiento a `G7ConnectionService`, promovido a servicio de primer plano desde la actividad visible. El coordinador periódico conserva el arbitraje de lecturas y la conexión dirigida de 013. Se sustituye la recuperación periódica sin plazo por intentos acotados. La interfaz observa la sesión en memoria y puede recrearse mientras continúa el seguimiento.

## Contexto técnico

- **Lenguaje y plataforma** Kotlin 2.3.21, Java 17, Wear OS, minSdk 30 y compileSdk/targetSdk 37.
- **Dependencias** Compose para Wear, Lifecycle, Coroutines y API de Android existentes. Usar el manifiesto, el servicio declarado y las dependencias actuales.
- **Datos** Lectura, agenda y estado en memoria del proceso. Reutilizar las credenciales protegidas y la reserva de autenticación actuales.
- **Verificación** JUnit y reloj virtual, ensamblado APK, validación del servicio y notificación en Wear OS y aceptación con reloj y sensor reales.
- **Objetivos** Una sesión y una adquisición como máximo. Cadencia nominal de cinco minutos, hasta tres intentos adicionales dentro de diez minutos desde el fallo y ≤10 puntos porcentuales adicionales de batería en ocho horas.
- **Base inspeccionada** `MainActivity` y `MainViewModel` ligan la recepción periódica a la pantalla. `PeriodicGlucoseCoordinator` llama a la variante abierta del runner cuando entra en recuperación. `G7Scanner` filtra por UUID anunciado y comprueba el objetivo al seleccionar. Las pruebas actuales incluyen una expectativa de reconexión periódica superior a diez minutos que cambia con FR-004.

## Revisión constitucional

| Principio | Antes de investigar | Después del diseño |
| --- | --- | --- |
| I. Evolución | Se identificaron la entrega de la primera lectura y el coordinador reutilizable. | Cambia el propietario del seguimiento periódico. La búsqueda manual, autenticación inicial y recuperación de emparejamiento mantienen sus contratos. |
| II. Integridad | Se revisaron la política de admisión y la antigüedad. | Se preservan las validaciones y unidades vigentes. La vista vuelve a calcular la antigüedad y distingue seguimiento activo, recuperación y detención. |
| III. Privacidad | Se delimitó la sesión al proceso y al sensor seleccionado. | Sin lecturas ni credenciales en intents, notificaciones, diagnósticos o almacenamiento nuevo. La notificación es local al reloj. |
| IV. Evidencia | Se distinguieron las pruebas JVM y el resultado físico parcial de 013. | La guía fija casos de regresión y aceptación física, con prueba temprana de reposo y comparación de consumo. |
| V. Reloj y mantenibilidad | Se revisaron la interfaz y las rutas de cancelación. | Indicador de estado sin acción de detención manual. Cancelación y liberación acotadas. La UI observa y el servicio dirige el seguimiento. |

Las revisiones de diseño permiten generar tareas. Los resultados físicos siguen pendientes.

## Fase 0 — Investigación

[Decisiones y fuentes](research.md)

## Fase 1 — Diseño

1. **Entrega y propiedad (FR-001, FR-002, FR-005).** Conservar la barrera de 013 de primera lectura presentada y limpieza de la sesión inicial. Un componente de alcance de proceso guarda una entrega de un solo uso y la vista observable. Solo la actividad visible pide iniciar el servicio. El intent lleva un identificador opaco; el servicio consume la entrega y confirma la promoción antes de lanzar el coordinador. Si falla o se pierde la oportunidad de iniciar, descartar la entrega y ofrecer una acción explícita desde la lectura conservada.
2. **Continuidad y reloj (FR-001, FR-007).** El servicio usa vencimientos en tiempo monotónico y una alarma puntual con listener, cancelable y vinculada a su vida. En API 31–33, comprobar el acceso especial a alarmas exactas y gestionar su ausencia según la [investigación](research.md#reposo-y-ventanas-del-sensor). Mantiene el escaneo existente filtrado dentro de las ventanas. Declarar `WAKE_LOCK` y adquirir un bloqueo parcial con timeout únicamente durante trabajo BLE, con liberación al terminar. Probar la cadencia física con pantalla apagada y reloj quieto antes de considerar consolidado el diseño de agenda. Si el sistema demora una ventana, reevaluar vencimientos y ejecutar como máximo una adquisición pendiente.
3. **Recuperación (FR-003, FR-004, FR-005).** Usar el runner dirigido con tiempo límite también para la recuperación periódica. Dos reintentos rápidos separados por pausas de 5 y 15 s y un tercero tras una pausa mínima de 30 s, alineado cuando sea viable con cinco segundos de margen respecto a la siguiente ventana estimada. Si la ventana no cabe, realizar el último intento tras la pausa mínima solo si queda tiempo. Calcular el plazo de diez minutos desde el primer fallo y limitar cada intento al mínimo de 120 s y el presupuesto restante. Reevaluar antes de empezar y de admitir una lectura. Si vence el plazo durante un intento, el escaneo debe cesar y la conexión debe cerrarse dentro del plazo, también en suspensión. Probar ese caso con pantalla apagada y medir por separado el vencimiento y la liberación efectiva. Si la plataforma retrasa la limpieza o impide verificarla, revisar el mecanismo de cancelación y mantener SC-002 pendiente. Una publicación de credenciales incierta detiene y exige intervención aunque el intento haya expirado.
4. **Detención y UI (FR-002, FR-003, FR-005, FR-006).** La notificación y la pantalla muestran el estado. La detención por pérdida de requisitos o por fin del servicio ejecuta la limpieza de la sesión. Bloquear nuevas adquisiciones y resultados al aceptar la orden, cancelar la alarma y el trabajo, cerrar escaneo y GATT y liberar la reserva. Una sesión nueva solo puede ocupar el propietario después de la limpieza anterior. La actividad recreada observa la sesión y conserva la vista de la última lectura al detener. El servicio verifica permisos y adaptador con contexto de aplicación, observa cambios de Bluetooth y vuelve a comprobar permisos necesarios para adquirir datos y restricciones al despertar y antes de cada intento.
5. **Validación.** Extender las pruebas de traspaso, ciclo de vida, recuperación y detención. Probar promoción, permisos, alarma y notificación en Android. El servicio proporciona su notificación al sistema e inicia la recepción independientemente de la autorización de avisos. Para SC-005, exigir al menos un 95 % de ventanas completadas con lecturas válidas nuevas durante la sesión activa de ocho horas y un máximo de diez puntos porcentuales adicionales de consumo. Completar SC-001 a SC-005 en el reloj mediante la [guía de validación](quickstart.md). Si el reposo impide cumplir la cadencia, registrar las condiciones y revisar la agenda antes de cerrar SC-001.

## Estructura del proyecto

### Documentación

- [Investigación](research.md)
- [Modelo de datos](data-model.md)
- [Contrato de seguimiento en el reloj](contracts/seguimiento.md)
- [Guía de validación](quickstart.md)

### Código afectado en la implementación

- `app/src/main/AndroidManifest.xml` y recursos de notificación.
- `app/src/main/java/com/example/wearg7/service/` para el servicio, la sesión observable y sus adaptadores de plataforma.
- `MainActivity.kt`, `MainViewModel.kt` y `ui/PeriodicGlucoseScreen.kt` para el traspaso, permisos, estado y acciones.
- `protocol/PeriodicGlucoseCoordinator.kt` y el puerto de seguimiento dirigido para agenda y recuperación. Reutilizar `glucose/PeriodicReadingPolicy.kt` y `ReadingFreshness.kt`.
- `app/src/test/` para pruebas JVM. Complementar con comprobaciones Android y físicas según la guía.

Se conserva el módulo Wear OS existente y su configuración de compilación.

### Ajuste de continuidad en reposo

Durante la espera periódica, registrar una escucha BLE filtrada de bajo consumo
con entrega por PendingIntent. Usar un anuncio del objetivo recibido desde 15 s
antes de la ventana como candidato directo de la conexión. Una alarma 30 s
después de la hora estimada inicia la búsqueda de respaldo si falta el anuncio.
Si falla el registro BLE, buscar a la hora prevista. En el último reintento,
mantener la escucha hasta que llegue la alarma de inicio o un anuncio admisible.
Cancelar ambos mecanismos al salir. Los anuncios se usan en memoria y se
excluyen sus identificadores del registro. El último reintento empieza hasta
15 s antes y busca hasta 45 s, sujeto a los plazos de sesión y recuperación.
Verificar la lógica con pruebas JVM y medir entrega y consumo en el reloj.

