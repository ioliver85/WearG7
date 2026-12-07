# Contrato de interfaz

La pantalla mantiene los tres datos de una única lectura validada mientras cambia el estado de seguimiento. Nueva lectura reemplaza todo junto. No fabricar tiempos ni tendencia. Estados: esperando próxima lectura, actualizando, reconectando, detenido/error; aviso desactualizada desde diez minutos.

Servicio no exportado, tipo connectedDevice, permisos FGS y FGS_CONNECTED_DEVICE. Inicio desde app visible con permisos BLE concedidos. Notificación sin datos personales, abrir app y detener. Detener/destrucción cancela trabajo y libera recursos. Ocultar, salir o recrear Activity no detiene recepción. Sin arranque en boot ni reinicio sticky.
