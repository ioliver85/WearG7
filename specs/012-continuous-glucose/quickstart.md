# Validación

1. Ejecutar .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug con JDK local.
2. Pruebas virtuales: recibir dos lecturas posteriores en dos intervalos; glucosa/tendencia/tiempo actualizados; duplicados no rejuvenecen; corte dirige recuperación al mismo endpoint; detener espera/conexión impide nuevas solicitudes.
3. Reloj/sensor: iniciar visible, esperar primera lectura, apagar pantalla más de diez minutos, volver y comprobar dos mediciones posteriores. Repetir saliendo con Atrás y recreando Activity. Comprobar notificación sin datos y detener.
4. Cortar Bluetooth o alejar sensor, verificar antigüedad conservada y recuperación acotada; agotar/revocar permisos exige intervención. Detener y abrir de nuevo no conecta solo.

No recoger lecturas personales ni identificadores en documentos. Marcar resultados físicos como pendientes hasta ejecutarlos; build/JVM no prueban interoperabilidad.
