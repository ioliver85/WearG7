# Investigación — Recuperación del seguimiento

## Recuperación al arrancar el reloj

**Decisión** · Recibir `BOOT_COMPLETED` con `RECEIVE_BOOT_COMPLETED` y solicitar el servicio `connectedDevice` mediante `startForegroundService` cuando la intención guardada sea activa. Configurar el receptor para el broadcast del sistema y comprobar la acción. Prevalidar bajo goAsync acotado y llamar siempre a finish. Revalidar dentro del servicio antes de iniciar BLE. Una llamada aceptada a startForegroundService exige promoción inmediata también cuando una pausa invalidó la entrega entre la solicitud y su recepción. Verificar con una prueba de plataforma la revocación de permisos durante esa carrera.

**Motivo** · La documentación de Android contempla el arranque desde ese broadcast. `connectedDevice` mantiene sus permisos de servicio y requisitos Bluetooth. El arranque ordinario permite acceder al almacenamiento protegido por credenciales tras el desbloqueo. La entrega puede diferirse por restricciones del sistema y puede coincidir con la apertura tras salir del estado de detención.

**Alternativas** · Usar `LOCKED_BOOT_COMPLETED` exigiría diseñar acceso antes del desbloqueo. Un trabajador periódico añade latencia y otra ruta de arranque.

- [Excepciones de arranque en segundo plano](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start)
- [Tipos de servicio y requisitos](https://developer.android.com/develop/background-work/services/fgs/service-types#connected-device)
- [Restricciones de arranque de Android 15](https://developer.android.com/about/versions/15/behavior-changes-15#fgs-boot-completed)
- [Contrato de BOOT_COMPLETED](https://developer.android.com/reference/android/content/Intent#ACTION_BOOT_COMPLETED)

## Bluetooth restaurado con WearG7 cerrada

**Decisión** · Separar los requisitos de promoción de los de adquisición. Para un seguimiento Activo con permisos Bluetooth concedidos, admitir o conservar el servicio en primer plano aunque la radio esté apagada. Mantener únicamente un receptor dinámico en espera. Al recibir ON, volver a pasar por el propietario de sesión. Pausar cancela esa espera y una nueva entrega comprueba la pausa antes de activar BLE.

**Motivo** · La promoción de connectedDevice puede satisfacerse con el permiso Bluetooth concedido. Activar la radio es un requisito para adquirir lecturas. Un receptor dinámico del servicio ya promovido evita depender de que un broadcast implícito de estado arranque la app desde cero. Verificar en Pixel Watch 3 que la promoción con la radio apagada, la espera y la reactivación funcionan en la versión probada.

- [Requisitos de connectedDevice](https://developer.android.com/develop/background-work/services/fgs/service-types#connected-device)
- [Excepciones para broadcasts implícitos](https://developer.android.com/develop/background-work/background-tasks/broadcasts/broadcast-exceptions)

## Recreación de proceso

**Decisión** · Usar `START_STICKY` para arranques elegibles del servicio y resolver la entrega nula desde el estado persistido. Determinar la elegibilidad sin esperar la recuperación asíncrona de credenciales dentro de `onStartCommand`. Si fallan la autorización o la promoción, finalizar explícitamente y exponer la causa. Si solo se pierde Bluetooth, aplicar la espera descrita arriba. La actividad visible ofrece recuperación cuando vuelve a haber permisos o Bluetooth. La ventana antes de que Android permita ejecutar WearG7 queda fuera de la medición.

**Motivo** · La recreación de un servicio sticky admite un intent nulo y se distingue de un nuevo arranque en segundo plano. Los identificadores de entrega actuales se pierden con el proceso. La detención forzada requiere reapertura según el alcance acordado.

**Alternativas** · Redelivery de un identificador en memoria no reconstruye la sesión. El escaneo y las alarmas del coordinador se usan para ventanas de una sesión en ejecución.

- [START_STICKY](https://developer.android.com/reference/android/app/Service#START_STICKY)
- [Promoción del servicio](https://developer.android.com/develop/background-work/services/fgs/launch)
- [Errores de plazo de promoción](https://developer.android.com/develop/background-work/services/fgs/troubleshooting#internal-exception-foregroundservicedidnotstartintimeexception)

## Asociación y frescura

**Decisión** · Usar la identidad opaca de la publicación de credenciales aceptadas, resuelta desde el candidato efectivamente recuperado. Migrar el booleano de pausa anterior de manera conservadora. Reconstruir la adquisición con credenciales guardadas y sin lectura ni reloj monotónico persistidos.

**Motivo** · El destino BLE por sí solo permitiría reactivar una sesión antigua tras volver a emparejar el mismo destino. `AuthenticationProcessProvider` recupera las credenciales y ya tiene arbitraje para el acceso. El coordinador parte de una semilla sin lectura. El paquete expresa la antigüedad en segundos. Usar su estimación monotónica con el margen conservador de un segundo definido en el plan y verificar el límite y la cadencia en reloj.

**Alternativas** · Vincular al último dispositivo por dirección deja sin resolver el reemplazo de credenciales. Persistir muestras y plazos amplía el tratamiento de datos y trasladaría tiempos inválidos tras reiniciar.
