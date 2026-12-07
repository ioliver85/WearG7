# Tareas del aviso de Bluetooth antes de buscar un sensor

**Entrada** [Especificación 022](spec.md) y [plan de implementación](plan.md).  
**Referencias** [Investigación](research.md), [modelo de estado](data-model.md), [contrato visual](contracts/aviso-busqueda.md) y [guía de validación](quickstart.md).

Cada tarea tiene un ID secuencial. `[P]` indica que se puede ejecutar en paralelo con las tareas señaladas en las dependencias. `[US1]` identifica la única historia de usuario.

## Fase 1 — Preparación

- [X] T001 Identificar en `app/src/main/java/com/example/wearg7/MainActivity.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt` las entradas actuales de búsqueda manual, reintento, devolución de permisos y restauración de seguimiento. Contrastar sus rutas con el plan antes de editar, teniendo en cuenta los cambios de seguimiento presentes en el árbol de trabajo.

## Fase 2 — Base de la funcionalidad

- [X] T002 Definir en `app/src/main/java/com/example/wearg7/MainViewModel.kt` el estado observable «Sin aviso / Aviso visible» para una intención manual en memoria. Conservarlo al recrear la Activity con el mismo ViewModel y descartarlo al terminar el proceso. Mantener el código y los requisitos en sus estados existentes, sin copiar el código ni guardar información del otro dispositivo.

## Fase 3 — US1. Preparar el otro dispositivo antes de buscar (P1)

**Prueba independiente** Desde el reloj, iniciar una búsqueda manual con el sensor en uso en otro dispositivo. Comprobar que aparece el aviso antes de escanear, que **Buscar sensor** inicia la búsqueda una sola vez y que **Cancelar** o volver atrás permiten regresar sin escanear. Repetir con el sensor disponible para comprobar la continuación directa.

- [X] T003 [P] [US1] Crear el componente desplazable del aviso en `app/src/main/java/com/example/wearg7/ui/BluetoothSearchNotice.kt` con el texto exacto del [contrato](contracts/aviso-busqueda.md), botones **Buscar sensor** y **Cancelar**, y una acción de cierre común para cancelar y volver atrás. Mantener el tamaño táctil de los botones existentes y hacer accesibles texto y acciones en pantallas pequeñas (FR-002, FR-003).
- [X] T004 [P] [US1] En `app/src/main/java/com/example/wearg7/MainViewModel.kt`, publicar el aviso desde `primaryAction` solo cuando el siguiente paso sería una búsqueda manual nueva, incluidos los reintentos. Hacer converger la devolución de permisos en esa misma admisión. Consumir la solicitud de permiso una vez aunque una sesión bloquee la entrada, y actualizar la presentación de origen cuando el permiso ya esté concedido. Mantener las recuperaciones existentes y revisar que cualquier alternativa de `retry()` conectada a la interfaz que arranque un emparejamiento pase por el aviso (FR-001, FR-004).
- [X] T005 [US1] En `app/src/main/java/com/example/wearg7/MainViewModel.kt`, consumir la intención una sola vez al confirmar, revalidar código, permisos, Bluetooth y disponibilidad, y arrancar el escaneo mediante `startDiscovery()` si procede. Ante un bloqueo aplicar la recuperación existente y exigir un aviso nuevo cuando la búsqueda vuelva a estar lista. Descartar el aviso al cancelar, salir definitivamente, editar el código o si otra sesión invalida la intención, sin invocar la cancelación de la conexión desde el aviso (FR-003, FR-004).
- [X] T006 [US1] En `app/src/main/java/com/example/wearg7/MainActivity.kt`, observar el aviso con el ciclo de vida y superponer el componente sobre la pantalla de origen. Conectar búsqueda, cancelación y gesto de volver a los eventos del ViewModel, pasar los requisitos vigentes al confirmar y conservar el despacho existente de permisos y ajustes. Mantener la prioridad de restauración de seguimiento y aplicar el aviso a la alternativa de búsqueda manual (FR-001 a FR-004).
- [X] T007 [P] [US1] Añadir regresiones con un escáner de prueba en `app/src/test/java/com/example/wearg7/ManualSearchLifecycleTest.kt` para primera búsqueda, reintento manual, cierre sin arrancar, confirmación repetida y cambio de requisitos con el aviso abierto. Contar cero búsquedas antes de continuar o tras el cierre, y un arranque al confirmar en condiciones válidas (SC-001).
- [X] T008 [P] [US1] Actualizar `app/src/test/java/com/example/wearg7/ui/PermissionRecoveryTest.kt` para comprobar que conceder permisos a una solicitud manual muestra el aviso con cero escaneos hasta confirmar. Cubrir devolución duplicada, sesión que bloquea el resultado, devolución sin intención, denegación y regreso desde ajustes. Tras conceder permisos, comprobar que cancelar vuelve al emparejamiento con el permiso concedido reflejado y cero escaneos.
- [X] T009 [P] [US1] Verificar en `app/src/test/java/com/example/wearg7/PeriodicLifecycleTest.kt` que restaurar o recuperar el seguimiento no publica el aviso y que el arranque de otra sesión invalida una intención manual pendiente (FR-004, SC-003).

## Fase 4 — Verificación final

- [X] T010 Ejecutar `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug` desde la raíz, revisar el diff y registrar en `specs/022-aviso-bluetooth-sensor/quickstart.md` el resultado y cualquier límite de la verificación automatizada.
- [ ] T011 Ejecutar y registrar en `specs/022-aviso-bluetooth-sensor/quickstart.md` la validación física con reloj y sensor, incluida la reconexión automática y la lectura y navegación en pantalla pequeña. Confirmar también con el otro dispositivo aún conectado y comprobar que la búsqueda arranca y presenta el resultado habitual del intento. Comprobar con cinco personas sin conocimientos técnicos que al menos cuatro identifican qué Bluetooth apagar y cuál dejar encendido. Si falta equipo o participantes, documentar qué escenarios quedan pendientes y mantener abierta la tarea (SC-001 a SC-003).

## Dependencias y orden

- T001 → T002 → US1. La app ya proporciona la infraestructura de compilación, permisos y Bluetooth.
- En US1, T003 y T004 arrancan en paralelo tras T002. T005 sigue a T004. T006 integra T003 y T005.
- T007, T008 y T009 pueden avanzar en paralelo tras T005 porque comprueban archivos distintos y usan las mismas transiciones ya definidas. La historia se comprueba con la integración de T006 y las tres regresiones.
- T010 sigue a T006–T009. T011 usa la APK generada por T010.

## Estrategia de implementación

El MVP es US1 completa. Entregar primero la admisión y el diálogo, integrarlos en los flujos normales de emparejamiento y comprobar juntos búsqueda, reintento, permisos, cierre y aislamiento del seguimiento. Validar la comprensión del texto y la interacción en el reloj con la guía antes de dar por verificados los criterios físicos.
