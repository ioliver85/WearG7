# Investigación de seguimiento en segundo plano

## Servicio y propiedad de sesión

**Decisión** Promover el servicio existente a primer plano de tipo `connectedDevice` mientras la actividad esté visible. Declarar `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_CONNECTED_DEVICE`, con permisos BLE según versión. Usar `START_NOT_STICKY` y rechazar comandos sin una entrega viva. En API 30, prever `ACCESS_BACKGROUND_LOCATION` limitado con `maxSdkVersion=30` para el descubrimiento en servicio, con explicación y concesión separadas de la ubicación de primer plano. Reservar ese permiso al seguimiento periódico y validar la ruta en esa versión. Desde API 31 usar los permisos de dispositivos cercanos existentes.

**Motivo** El seguimiento depende del proceso y de la radio BLE y el usuario lo inicia desde la pantalla. En Android 12 y posteriores el arranque de un servicio de primer plano desde segundo plano está restringido.

**Alternativas** Un coordinador en el ViewModel depende de su ciclo de vida. WorkManager tiene una periodicidad mínima de 15 minutos y puede diferirse. Una asociación con CompanionDeviceManager cambiaría el flujo de emparejamiento y depende del comportamiento de direccionamiento del sensor.

[BLE en segundo plano](https://developer.android.com/develop/connectivity/bluetooth/ble/background) · [Tipos de servicio](https://developer.android.com/develop/background-work/services/fgs/service-types#connected-device) · [Restricciones de inicio](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start) · [Permisos BLE](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions) · [Trabajo periódico](https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work#schedule_periodic_work)

## Reposo y ventanas del sensor

**Decisión** Usar `AlarmManager.setExact(ELAPSED_REALTIME_WAKEUP, …, OnAlarmListener, Handler)` en el servicio activo para el siguiente vencimiento. Mantener una única alarma y cancelarla con el mismo listener. Usar `elapsedRealtime()` para contrastar la hora real al despertar. Para el trabajo BLE en curso, mantener un bloqueo parcial con expiración por el presupuesto del intento y liberación explícita. Preservar el filtro de UUID ya presente y la comprobación del objetivo. Validar la entrega de alarmas, la detección filtrada y el plazo en el reloj con pantalla apagada y en reposo prolongado.

**Motivo** Una espera de corrutina por sí sola no despierta la CPU. La vida del listener queda ligada al proceso. En API 30 y desde API 34, esta variante no requiere el permiso especial de alarmas exactas. Para API 31–33, la referencia de la sobrecarga documenta el requisito histórico de `SCHEDULE_EXACT_ALARM` salvo exención. Declararlo con `maxSdkVersion=33` y comprobar el acceso en esas versiones. Si falta o la llamada produce `SecurityException`, conservar la lectura y ofrecer Ajustes con un inicio explícito al volver. Desde API 34, la continuidad de la alarma depende de que el servicio siga activo. El filtro evita la suspensión que aplica Android a escaneos sin filtrar al apagar la pantalla. Un servicio activo no garantiza entrega puntual en Doze. El reloj puede diferir la alarma y los bloqueos parciales pueden perder efecto. Si se supera un plazo durante la suspensión, cancelar o rechazar trabajo y resultados vencidos al recuperar ejecución. Registrar el retraso y comprobar si se pierden ventanas o permanece un escaneo registrado más allá del plazo.

**Alternativas** Las alarmas que admiten ejecución en Doze tienen cuotas incompatibles con una garantía cada cinco minutos. Mantener la CPU despierta durante toda la espera afectaría el objetivo de consumo. El escaneo persistente con `PendingIntent` también afectaría el requisito de inactividad entre ventanas y complicaría la cancelación por sesión. La conexión GATT permanente cambiaría el patrón de sesiones validado en 013 y requiere evidencia de que el sensor la admite.

[Alarmas y permisos](https://developer.android.com/develop/background-work/services/alarms) · [Sobrecarga con listener](https://developer.android.com/reference/android/app/AlarmManager#setExact(int,%20long,%20java.lang.String,%20android.app.AlarmManager.OnAlarmListener,%20android.os.Handler)) · [Doze](https://developer.android.com/training/monitoring-device-state/doze-standby) · [Escaneo BLE](https://developer.android.com/reference/android/bluetooth/le/BluetoothLeScanner) · [Wake locks](https://developer.android.com/develop/background-work/background-tasks/awake/wakelock/set)

## Control externo y fallos de plataforma

**Decisión** Entregar al sistema una notificación silenciosa local de estado. El seguimiento arranca automáticamente tras la primera lectura si se cumplen los requisitos de adquisición, con independencia de que Android muestre el aviso.

**Motivo** Android permite algunos servicios de primer plano aun con notificaciones denegadas, pero su aviso puede quedar fuera del panel de notificaciones. El control genérico del sistema puede terminar el proceso completo sin callback. El indicador es informativo y el sistema controla si lo muestra.

**Alternativas** Depender del administrador de tareas dejaría sin verificar la acción en Wear OS. Las alertas con sonido o que despiertan la pantalla carecen de función en este indicador de estado.

[Permiso de notificaciones](https://developer.android.com/develop/ui/compose/notifications/notification-permission) · [Detención desde el sistema](https://developer.android.com/develop/background-work/services/fgs/handle-user-stopping)

## Recuperación y consumo

**Decisión** Limitar el camino periódico a búsquedas dirigidas acotadas, con las pausas y la estimación descritas en el plan. Mantener las rutas manuales separadas. Medir el coste de reposo mediante dos sesiones comparables de ocho horas y diagnosticar con tiempos, estados y recuentos sin datos personales.

**Motivo** El historial de 013 muestra un caso compatible con intentos fuera de la ventana de anuncio. Reservar una oportunidad para la siguiente ventana reduce ese riesgo. El límite total incluye intentos y pausas y evita la búsqueda indefinida actual.

**Alternativas** Tres intentos seguidos pueden concentrarse fuera de la ventana. La búsqueda sin plazo de T036 puede mantenerse activa en ausencia prolongada del sensor. Una única prueba corta con pantalla apagada solo comprueba continuidad inicial.

[Validación de 013](../013-periodic-glucose-update/validation.md)
