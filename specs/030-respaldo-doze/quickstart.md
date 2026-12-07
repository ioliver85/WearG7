# Verificación

Ejecutar `.gradlew.bat :app:testDebugUnitTest :app:assembleDebug`.

En el reloj, con seguimiento activo y pantalla apagada, registrar varias ventanas en Doze. En `WearG7Followup`, seguir el modo de alarma, `alarm_delay_ms`, el resumen BLE, el origen del intento y `reading_admitted_elapsed_ms`. Comprobar la cancelación cuando gana el anuncio o se pausa. Comparar los retrasos con el cierre a +30 s.

La programación indica `alarm_mode=ExactWhileIdle` o `alarm_mode=Exact`. El resumen BLE indica `deliveries`, `late`, `non_connectable` y `accepted`. Una escucha puede abarcar más de una ventana si la alarma se aplaza. Cero entregas significa que WearG7 no recibió informes en esa escucha.

## Resultado del 20 de noviembre de 2026

- 435 pruebas unitarias aprobadas, sin fallos ni omitidas, y APK debug generada.
- Verificados con dobles el respaldo, la selección de una sola alarma, la cancelación y la ventana vencida.
- El Pixel Watch 3 conectado ejecuta API 37. La prueba con la nueva APK en varias ventanas de Doze queda pendiente. El reloj tenía el seguimiento activo con la versión instalada.
