# Plan

Filtrar el escaneo BLE de bajo consumo por el servicio G7 y el sensor activo. Entregar por PendingIntent explícito a un receptor privado. El receptor entrega al seguimiento activo y la restauración del servicio sigue a cargo de Android.

Con referencia, registrar la escucha al esperar la ventana y competir con la alarma a la hora nominal. El primer resultado cancela la otra espera. Si el registro BLE falla, programar el respaldo para la apertura original. Liberar escaneo, PendingIntent y alarma al cancelar.

El reloj monotónico gobierna la ventana. Se reutilizan conexión, autenticación y admisión. Los diagnósticos solo incluyen tiempos y estados. El cambio no requiere permisos ni dependencias nuevos. Verificar arbitraje, límites y cancelación con tiempo virtual. Comprobar el ensamblado debug y medir anuncios y lecturas en Doze con reloj físico.
