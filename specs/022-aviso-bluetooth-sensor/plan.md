# Plan de implementación del aviso de Bluetooth antes de buscar un sensor

**Rama de trabajo** `main` · **Fecha** 2026-11-15 · **Especificación** [022](spec.md)

## Resumen

Mostrar un aviso preventivo en Wear OS cuando una búsqueda manual de emparejamiento está lista para empezar. La persona podrá confirmar una vez o volver a la pantalla de origen. Los permisos y las demás condiciones de búsqueda se comprobarán con los mecanismos existentes.

## Contexto técnico

- Kotlin, Jetpack Compose para Wear OS, Activity Result y ViewModel del módulo `app`. Gradle declara `minSdk = 30` y `targetSdk = 37`.
- Estado de presentación en memoria durante la vida del ViewModel. El diseño prescinde de cambios en el almacenamiento, el protocolo, el manifiesto y las dependencias.
- La espera de confirmación consume cero intentos y cero tiempo de búsqueda. Cada confirmación puede admitir como máximo un intento.
- Verificación mediante JUnit, corrutinas de prueba, escáner de prueba, compilación de la APK y validación en reloj.

## Comprobación de la constitución

| Principio | Antes del diseño | Después del diseño |
| --- | --- | --- |
| I. Evolución desde el código existente | Revisadas las entradas de búsqueda, permisos y seguimiento y las pruebas relacionadas. | Se reutilizan la admisión de búsqueda, las recuperaciones y el flujo de permisos. |
| II. Integridad y estados explícitos | El aviso precede al intento y es estado de presentación. | La confirmación, el progreso real y el error tienen estados diferenciados. |
| III. Privacidad | El aviso solo necesita texto fijo y una intención local. | Cero permisos, registros, datos persistidos o envíos nuevos. |
| IV. Verificación | Hay pruebas JVM para admisión, permisos y ciclo de vida. | Se añaden comprobaciones de regresión sobre el número de búsquedas y se reserva la validación de interoperabilidad para el reloj. |
| V. Experiencia de reloj | El texto ya está definido en español. | Se verifican lectura, desplazamiento, acciones táctiles y gesto de volver en una pantalla pequeña. |

Diseño conforme a los cinco principios.

## Estructura del proyecto

- Diseño en `specs/022-aviso-bluetooth-sensor/`. Incluye [investigación](research.md), [modelo de estado](data-model.md), [contrato de interfaz](contracts/aviso-busqueda.md) y [guía de validación](quickstart.md).
- Producción en `app/src/main/java/com/example/wearg7/`. `MainViewModel.kt` gobierna la intención de búsqueda manual. `MainActivity.kt` conecta el diálogo con el ViewModel y ejecuta los efectos del sistema. El componente visual reside en `ui/`.
- Pruebas en `app/src/test/java/com/example/wearg7/`. Reutilizar el escáner de prueba y las pruebas de permisos, búsqueda manual y seguimiento.

## Fase 0 — Investigación

Ver [research.md](research.md). Las dos entradas que requieren atención son la acción de pantalla y el resultado de permisos correspondiente a esa misma intención manual.

## Fase 1 — Diseño

1. En `primaryAction`, conservar la validación del código, los estados ocupados y los efectos de recuperación. Cuando el siguiente paso sea iniciar una búsqueda manual, publicar el aviso. Aplicar la misma transición cuando `permissionResult` consume una solicitud manual válida. Consumir la devolución aunque una sesión impida continuar y actualizar la pantalla de origen si el permiso ya está concedido. Revisar `retry()` para que su alternativa de búsqueda manual use esa admisión si se conecta a la interfaz. Su intento de restauración conserva su prioridad.
2. Presentar un diálogo con contenido desplazable y botones **Buscar sensor** y **Cancelar**. Mantener debajo la pantalla que lo abrió. El aviso carece de efectos en el protocolo mientras espera.
3. Al confirmar, consumir la intención una vez y volver a comprobar código, permisos, Bluetooth y disponibilidad de la sesión. Ante un bloqueo usar la recuperación existente. Si más adelante se vuelve a quedar listo para buscar, pedir una confirmación nueva. Cancelar o volver atrás descarta la intención sin llamar a la cancelación de una conexión.
4. Verificar primera búsqueda, reintento manual, retorno de permisos, cancelación, doble toque y cambio de condiciones con el aviso visible. Comprobar la separación de la restauración y la reconexión. La verificación de legibilidad, comprensión e interoperabilidad se documenta en la guía.
