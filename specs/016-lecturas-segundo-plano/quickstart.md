# Guía de validación de lecturas en segundo plano

## Preparación

Usar una APK debug de la implementación, un reloj Wear OS con depuración ADB y un Dexcom G7 disponible para emparejar. Anotar versión de APK, modelo de reloj, versión de Wear OS/API y condiciones de señal y energía. Emplear tiempos relativos, estados y recuentos para documentar resultados.

Desde la raíz del repositorio:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
adb devices
adb -s <reloj> install -r app/build/outputs/apk/debug/app-debug.apk
```

Las pruebas JVM cubren admisión, agenda, número de intentos y vencimientos, entrega una sola vez, detención, cancelación y respuestas tardías. La instalación y la prueba física son comprobaciones separadas.

## Continuidad y reposo (SC-001)

Para el primer ensayo de US1, usar la APK ensamblada tras T012 y antes de integrar T015. Registrar su revisión o hash y conservarla si el reloj aún no está disponible.

1. Abrir WearG7 y obtener la primera lectura. Verificar que el seguimiento inicia tras la entrega y que el indicador aparece si Android permite mostrar la notificación.
2. Cambiar a otra pantalla durante tres ventanas. Al volver, comprobar que la lectura más reciente ya está disponible y la evidencia registra una lectura nueva en cada ventana.
3. Repetir con pantalla apagada, fuera del cargador, reloj quieto y sin interacción. Evitar una conexión de depuración activa que pueda alterar el reposo durante la prueba. Recuperar la evidencia después. Repetir con la actividad recreada y comprobar que existe una sola sesión.
4. Como comprobación diagnóstica aparte, usar las herramientas de estado de energía de Android para observar reposo profundo. Correlacionar `advertisement_offset_ms`, `alarm_delay_ms` y `reading_admitted_elapsed_ms` en `WearG7Followup`. Verificar si el anuncio inicia la adquisición antes de la alarma de respaldo. Restaurar la configuración de prueba al terminar. Registrar las ventanas omitidas y el modo de energía. La ejecución forzada de Doze complementa la prueba en condiciones de uso.

## Corte, detención y permisos (SC-002 a SC-004)

1. Con seguimiento activo, separar el reloj del sensor de forma controlada hasta perder una adquisición. Devolver el reloj al alcance en una ventana dentro del plazo. Verificar lectura nueva y retorno a la cadencia siguiente.
2. Repetir manteniendo el sensor fuera de alcance. Verificar como máximo tres intentos adicionales y detención al alcanzar el primer límite. Comprobar antigüedad original y marca de desactualización a los diez minutos. Volver a la app y comprobar la acción de recuperación manual. Preparar además un intento en curso al vencer el plazo con la pantalla apagada. Registrar por separado el vencimiento, el cese efectivo del escaneo y el cierre de la conexión, cuando exista. Comprobar que se descartan resultados recibidos desde el vencimiento. Usar el tiempo monotónico de `WearG7Followup` (vencimiento y presupuesto del intento) y correlacionarlo con `SCAN_STOP` y `RESOURCE_CLOSE` de `WearG7`. Un cierre con error o sin confirmación requiere comprobación adicional. Si el reposo retrasa la liberación más allá del plazo o impide verificarla, dejar SC-002 pendiente y revisar el mecanismo de cancelación.
3. Desactivar Bluetooth durante la espera y repetir durante adquisición o recuperación. Observar las dos ventanas siguientes. Debe haber cero adquisiciones nuevas y cero resultados tardíos, incluso después de volver a abrir la app. Volver a activar Bluetooth para preparar el siguiente ensayo.
4. Desactivar Bluetooth y comprobar detención y motivo. Repetir con el permiso BLE revocado. En otra ejecución, denegar notificaciones o bloquear el canal antes de iniciar. Tras la primera lectura, comprobar que el seguimiento arranca automáticamente, mantiene la recepción al ocultar la app. Si el sistema mata el proceso al revocar un permiso, comprobar que la siguiente apertura requiere inicio explícito. En API 30 verificar también la concesión y denegación de ubicación en segundo plano. En API 31–33 verificar acceso a alarmas exactas concedido y denegado, incluidos los resultados de volver desde Ajustes. Comprobar que ninguna opción de seguimiento interrumpe la autenticación inicial.
5. Con todos los permisos concedidos y el canal habilitado, simular en debug un fallo al promover el servicio después de mostrar la primera lectura válida. Comprobar que se conserva la primera lectura, que la entrega pendiente se libera, que no se inicia una adquisición periódica y que se ofrece una acción explícita para volver a iniciar. Retirar el fallo simulado y comprobar que esa acción permite una nueva sesión.
   Para inyectar ese fallo una sola vez en la APK debug, abrir la actividad con `adb -s <reloj> shell am start -n com.example.wearg7/.MainActivity --ez debug_fail_followup_promotion true` y realizar la conexión inicial desde el reloj.
6. Forzar el cierre y volver a abrir. Confirmar que WearG7 requiere inicio explícito. Comprobar en el reloj redondo que el indicador y el texto de recuperación son legibles y que no aparece el botón Detener en WearG7 ni en su notificación.

## Consumo en ocho horas (SC-005)

Hacer dos sesiones de ocho horas en el mismo reloj, con pantalla apagada, fuera del cargador y con ajustes, nivel inicial, señal y uso comparables. Fijar el inicio y el fin antes de cada sesión. En la sesión activa, mantener el sensor al alcance y registrar las ventanas previstas, completadas con una medición válida nueva y perdidas. Contar las ventanas omitidas durante el reposo como perdidas. En la otra, forzar el cierre de WearG7 antes de iniciar la medición y mantener Bluetooth con los mismos ajustes. Anotar batería inicial y final y calcular la diferencia entre los descensos en puntos porcentuales. Aceptar la prueba si la sesión activa completa al menos el 95 % de las ventanas previstas (92 de 96 si se prevén 96) y consume como máximo diez puntos porcentuales adicionales. Si la sesión activa termina antes de las ocho horas, registrar el motivo y repetir cuando se pueda mantener la sesión completa.

Consultar el [contrato observable](contracts/seguimiento.md) y el [modelo de datos](data-model.md) para contrastar estados y descartes.
