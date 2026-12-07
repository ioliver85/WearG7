# Investigación técnica

## Pausa duradera y frontera de cancelación

**Decisión.** Persistir solo la intención de pausa y gobernar cada transición mediante el propietario de sesión del proceso. Confirmar la pausa después de cancelar y esperar la limpieza.

**Fundamento.** `FollowupSessionStore` serializa entregas en el hilo principal y distingue `Stopping` durante la limpieza. El servicio termina en su bloque de cierre. `FollowupWakeScheduler` y `FollowupAdvertisement` desmontan alarmas, escucha y recursos al cancelar sus corrutinas. La propia actividad puede originar descubrimiento, reintentos y callbacks de permisos, por lo que la barrera también cubre esas entradas. Un resultado tardío debe superar la comprobación de generación justo antes de admitirse.

**Alternativas evaluadas.** `stopFollowup()` sirve como punto de partida para la cancelación, pero su estado vive en memoria y publica una parada recuperable. Una preferencia observada solo desde la pantalla pierde las entradas del servicio y la ventana entre confirmar y terminar la limpieza.

## Primera adquisición tras reiniciar

**Decisión.** Obtener el destino confirmado del proveedor de autenticación y arrancar el coordinador en recuperación dirigida, con una última lectura opcional. Usar un modo explícito de autenticación con credencial guardada.

**Fundamento.** `FollowupSeed` exige `firstReading` y el servicio recibe un código desde el `ViewModel`. `SessionAttempt` lo valida antes de la autenticación. El proveedor ya restaura credenciales confirmadas en su caché y presta claves al intento reservado para el destino exacto. La autenticación guardada requiere vínculo BLE y coincidencia de destino. Exponer solo el metadato confirmado del destino para preparar la sesión, y comprobar de nuevo la credencial en el intento reservado. Los planes y diagnósticos pueden describir el flujo con datos sintéticos.

**Alternativas evaluadas.** Guardar el PIN o la última lectura crearía persistencia de datos adicionales. La búsqueda manual inicial exige código y puede seleccionar otro candidato. Inventar una lectura para formar la semilla alteraría la política de frescura y secuencia. La lectura opcional permite usar el mismo coordinador y adoptar la cadencia al admitir la primera respuesta.

## Estados y admisión

**Decisión.** Mantener la intención persistente independiente de la fase visible. La fase al reanudar se deriva de una entrega real, y los bloqueos reaprovechan las acciones de recuperación.

**Fundamento.** `PeriodicReadingPolicy` compara instante y secuencia contra una lectura anterior y `ReadingFreshness` marca desactualización a diez minutos. Tras reiniciar, la primera lectura debe pasar la validación del protocolo y frescura antes de servir como base. Con lectura viva del mismo sensor, se mantienen las comparaciones existentes. Las pruebas `PeriodicLifecycleTest` y `PeriodicRecoveryTest` aportan puntos de extensión para cancelación y ventanas.

**Alternativas evaluadas.** Mostrar «Reconectando» de forma indefinida tras un bloqueo impediría distinguir una intervención pendiente. Tratar la pausa como un fallo reintentable permitiría que una acción genérica levantase la pausa.

La alternancia real y la disponibilidad del vínculo confirmado tras utilizar el móvil se comprobarán en hardware. El diseño ya contempla el caso en que el vínculo o la credencial deben recuperarse.

