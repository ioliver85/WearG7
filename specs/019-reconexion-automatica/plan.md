# Plan de implementación

Reutilizar el coordinador de seguimiento, el destino de sesión, las alarmas y la escucha BLE filtrada. Mantener el ciclo rápido y su plazo absoluto. Después, programar hasta un intento por ventana estimada, empezando 15 segundos antes, con hasta 45 segundos de escaneo y 120 segundos por intento. Conservar el estado de recuperación hasta admitir una lectura posterior.

El diseño reutiliza las rutas de adquisición y cancelación, conserva admisión y antigüedad, y usa los datos y credenciales existentes. La pantalla indica la reconexión y mantiene las acciones de ajustes. Las pruebas simulan varias ventanas, fallos y plazos. La aceptación de BLE en reposo requiere reloj y sensor.
