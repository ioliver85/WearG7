# Plan de respaldo de la alarma GATT

## Resumen

`PeriodicGlucoseCoordinator` programa la misma alarma a la hora nominal más diez segundos. Si se registra la escucha, compite con esa alarma. Si falla el registro o la entrega BLE, se conserva la hora del respaldo. El ganador cancela el otro trabajo antes de iniciar el intento.

## Contexto técnico

Wear OS, Kotlin, corrutinas, PendingIntent y AlarmManager existentes. Se distingue el respaldo con referencia de la recuperación sin referencia al pedir la conexión al ejecutor. El puerto GATT reutiliza la búsqueda por dispositivo vinculado de la función 027 y selecciona `autoConnect=false` para la alarma. Se conserva la cota de conexión directa y el vencimiento de la ventana. El receptor exige `ScanResult.isConnectable` además de sus filtros vigentes.

## Constitución

I. Reutilizar el servicio, los puertos y la sesión. II. Conservar la autenticación, la admisión y los plazos de lectura. III. Registrar modo y tiempos sin datos del sensor. IV. Verificar con tiempo virtual y registrar las comprobaciones físicas. V. Conservar interfaz y mecanismos de cancelación.

## Código afectado

`PeriodicGlucoseCoordinator.kt`, `FollowupAdvertisement.kt`, `FollowupSessionRunner.kt`, `SessionAttempt.kt`, `ConnectionPorts.kt` y `G7GattClient.kt`. Las pruebas usan los dobles y el reloj virtual existentes.
