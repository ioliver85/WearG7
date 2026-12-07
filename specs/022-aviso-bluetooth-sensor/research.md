# Investigación del aviso de búsqueda manual

## Punto de entrada

**Decisión** Publicar el aviso donde el ViewModel admite una intención manual. Mantener `startDiscovery()` como operación existente de arranque.

**Motivo** `G7App` comparte la acción principal entre varias pantallas. `MainActivity` decide primero si debe restaurar el seguimiento o abrir ajustes. `MainViewModel.primaryAction` distingue editar, corregir requisitos e iniciar una búsqueda. El resultado de permisos también puede iniciar la búsqueda a través de `permissionResult`. Las pruebas `PermissionRecoveryTest` y `ManualSearchLifecycleTest` ya permiten observar la admisión con escáneres de prueba.

**Alternativas valoradas** Interceptar todos los botones de conexión mostraría avisos al abrir ajustes o restaurar. Añadir el aviso en el escáner o en la máquina de estados mezclaría presentación con protocolo.

## Permisos, confirmación y ciclo de vida

**Decisión** Mostrar el aviso cuando los requisitos permiten buscar. Volver a comprobarlos con datos actuales al confirmar. Guardar una intención pendiente en el ViewModel y consumirla al confirmar.

**Motivo** Una concesión de permisos manual puede continuar el flujo aunque la pantalla original haya pasado temporalmente a segundo plano. Mientras el aviso esté abierto pueden cambiar el Bluetooth, los permisos o el estado de una sesión. Un estado en memoria puede sobrevivir a la recreación de la Activity sin persistir una autorización tras la muerte del proceso.

**Alternativas valoradas** Mostrar el aviso antes de pedir permisos implicaría conservar una confirmación durante la interacción del sistema. Un evento de una sola emisión podría perderse durante la recreación de la pantalla.

## Presentación

**Decisión** Diálogo en Compose con contenido desplazable y acciones táctiles existentes, siguiendo el patrón de diálogo ya usado por `MainActivity`.

**Motivo** Permite conservar la pantalla de origen y su código de emparejamiento, con una salida natural mediante el gesto de volver.

**Alternativas valoradas** Un mensaje fugaz ofrece poco tiempo de lectura. Una ruta nueva añadiría navegación para una sola decisión. La legibilidad del diálogo se comprobará en el reloj.

Los reintentos internos de `G7StateMachine` pertenecen al intento ya admitido. La restauración desde `onResume`, cambios de Bluetooth o permisos puede invalidar un aviso pendiente. El cierre del diálogo descarta solo la intención de búsqueda, ya que `cancel()` y `edit()` tienen efectos propios en el seguimiento.
