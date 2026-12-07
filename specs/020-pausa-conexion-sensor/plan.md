# Plan de implementación de la pausa y reanudación

**Rama Git** · `main`  
**Fecha** · 2026-11-15  
**Especificación** · [020](spec.md)

## Resumen

Añadir un control a la pantalla de glucosa que suspenda la actividad del sensor en el reloj y que vuelva a conectar con el mismo sensor por orden del usuario. Reutilizar el servicio de seguimiento, la búsqueda dirigida y la autenticación guardada. La reanudación debe poder arrancar tras reiniciar el reloj aunque ya no haya una lectura en memoria.

## Contexto técnico

- Kotlin 2.3.21, Java 17 y Wear Compose Material 1.6.1. SDK mínimo 30 y SDK de compilación y objetivo 37. Se usan el módulo Android, las corrutinas y las dependencias actuales.
- Preferencia privada local para la pausa. El proveedor de autenticación sigue siendo dueño de las credenciales cifradas. Las lecturas de esta función permanecen en memoria.
- JUnit 4 y pruebas de corrutinas con tiempo simulado. La guía incluye compilación y validación en reloj.
- Una acción por pulsación, un seguimiento como máximo y cero búsquedas o conexiones de WearG7 durante la pausa. La reanudación empieza en la primera oportunidad con el sensor disponible.
- El cambio se limita a WearG7. El usuario gestiona la conexión del móvil.

## Revisión de la constitución

| Principio | Antes de diseñar | Después de diseñar |
| --- | --- | --- |
| I. Código existente | Revisadas UI, arbitraje, servicio, autenticación y pruebas | Se amplía el flujo dirigido y su limpieza actual |
| II. Datos y estados explícitos | Identificada la caducidad actual de diez minutos | Pausa, reconexión, error y ausencia de lectura tienen estados distinguibles. Se reutiliza la admisión actual |
| III. Privacidad | Revisados proveedor cifrado y publicación de lecturas | Se persiste un indicador local. Se reutilizan las credenciales existentes y se conservan los límites de la publicación de lecturas |
| IV. Verificación | Revisada la cobertura de cancelación y recuperación | Se definen regresiones por carrera, reinicio y primera lectura, y una prueba física de alternancia |
| V. Interfaz sencilla | Revisada la pantalla de glucosa y la limpieza en segundo plano | Un botón en español y estado explícito. UI, almacenamiento y limpieza conservan propietarios distintos |

Las dos revisiones cumplen los cinco principios.

## Estructura del proyecto

- `specs/020-pausa-conexion-sensor/` contiene este plan, [investigación](research.md), [modelo](data-model.md), [contrato de interfaz](contracts/glucose-pause-ui.md) y [guía de validación](quickstart.md).
- `app/src/main/java/com/example/wearg7/` contiene `MainActivity` y `MainViewModel` para la entrada y presentación, `ui/` para el control, `service/` para el arbitraje de la sesión, `protocol/` para la recuperación dirigida y `storage/` para la pausa y el acceso al emparejamiento confirmado.
- `app/src/test/java/com/example/wearg7/` contiene las pruebas de ciclo de vida, coordinador, recuperación y presentación que se ampliarán.

## Diseño de implementación

1. Cargar la intención persistida antes de habilitar cualquier inicio. Compartirla entre actividad y servicio a través del propietario de proceso. Serializar las transiciones en el hilo principal y realizar la escritura duradera fuera de él, con resultado comprobado y bloqueo de admisión durante la transición. El valor inicial de instalaciones existentes es seguimiento habilitado, con el inicio explícito actual.
2. Al pausar, cerrar la admisión, invalidar la entrega y los acuses pendientes, cancelar el trabajo de adquisición y esperar su limpieza. Cubrir tanto una entrega pendiente como una reclamada o en ejecución. Mantener la barrera durante el registro o la entrega tardía de alarmas y anuncios. Confirmar «Conexión pausada» tras la persistencia y dos hitos diferenciados de limpieza de la generación activa: fin de la adquisición y sus recursos, y confirmación del desmontaje del servicio. Si falla la escritura, mostrar el error y permitir reintentar sin anunciar una pausa duradera.
3. Al reanudar, reservar una sola generación y resolver el destino a partir del emparejamiento confirmado del proveedor. Iniciar el servicio desde la actividad visible, reutilizando el seguimiento dirigido con un modo inicial de recuperación que admite una lectura previa opcional. La acción explícita autoriza una única preparación del servicio mientras la pausa sigue persistida y la adquisición BLE permanece bloqueada. Tras confirmar el arranque y la promoción del servicio, retirar la pausa con escritura verificada antes de habilitar la adquisición de esa generación. Si la solicitud de arranque o la promoción falla, invalidar la entrega, esperar su limpieza, volver a «Conexión pausada» con el motivo y habilitar «Reanudar conexión». Mantener la preferencia pausada para que reabrir la app no inicie trabajo. Un fallo al guardar la reanudación sigue la misma recuperación. La ausencia del sensor tras arrancar sigue la política de reconexión. El inicio ordinario mantiene su entrega posterior al primer dibujo.
4. Autenticar en modo de credencial guardada admitiendo ausencia de código. Requerir código únicamente para el flujo que realmente lo usa. Si falta la credencial o el vínculo requerido, o el sensor la invalida, ofrecer la recuperación de emparejamiento mediante «Editar código». Tratar el rechazo concluyente de la credencial como intervención y evitar la caída a J-PAKE sin código. Resolver este modo en `SessionAttempt`, `FollowupSessionRunner` y autenticación, con la validación existente en los flujos de emparejamiento. Las ausencias, ocupación y cortes recuperables siguen la política de ventanas del coordinador.
5. Mantener la última presentación disponible al pausar y mientras se reconecta. Con lectura anterior, aplicar las reglas actuales. Al arrancar sin lectura, admitir la primera respuesta nueva válida y vigente, mostrar tendencia no disponible y calcular la siguiente ventana con esa lectura. La admisión y la publicación ya configurada en Nightscout deben pertenecer a la generación vigente. Los envíos previamente admitidos siguen su ciclo actual. Si una escritura autenticada duradera ya está finalizando, dejar que la resuelva el propietario de almacenamiento y mantener su arbitraje hasta que sea seguro admitir otro intento. Su finalización no puede iniciar trabajo ni admitir lecturas de la sesión cancelada.
6. Ampliar la presentación periódica con el estado y las acciones del [contrato](contracts/glucose-pause-ui.md). Compartir la confirmación de pausa en G7App para la primera lectura, el seguimiento y la reconexión. Mantener el diálogo como estado local de interfaz. Invocar la pausa únicamente al confirmar y cerrar al cancelar o descartar. Verificar rutas de permisos, actividad recreada y resultados tardíos. La cancelación debe neutralizar la sesión antes de permitir otra, incluso con pulsaciones repetidas.
