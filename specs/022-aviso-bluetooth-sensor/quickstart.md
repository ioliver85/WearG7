# Validación del aviso de Bluetooth

Ejecutar estas comprobaciones después de implementar el plan. Se necesita el entorno Android del proyecto y un reloj Wear OS con ADB para las pruebas físicas. Para validar la conexión, preparar un sensor de prueba y otro dispositivo que pueda usarlo.

## Pruebas JVM y APK

Desde la raíz del repositorio:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Esperar cero escaneos antes de confirmar o al cancelar y un solo arranque al confirmar con requisitos válidos, incluso con doble pulsación. Probar la concesión de permisos asociada a la acción manual, la devolución duplicada, la ausencia de intención manual y un cambio de requisitos durante el aviso. Las pruebas de seguimiento deben cubrir que una restauración o reconexión automática nunca presenta el aviso.

## Prueba en el reloj

```powershell
adb devices
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

Abrir WearG7 en el reloj e iniciar un emparejamiento manual con un código válido.

1. Con el sensor en uso en otro dispositivo, comprobar el [contrato del aviso](contracts/aviso-busqueda.md). Apagar el Bluetooth del otro dispositivo, pulsar **Buscar sensor** y observar que el escaneo comienza en ese momento. Registrar por separado el resultado de conexión.
2. Con el sensor disponible, comprobar que se puede continuar directamente. Provocar un resultado de búsqueda sin éxito y usar el reintento manual para comprobar que el aviso vuelve a aparecer.
3. Repetir con **Cancelar** y con el gesto de volver. En ambos casos debe regresar a la pantalla de origen sin mostrar progreso de búsqueda.
4. Repetir con permisos pendientes. Tras concederlos, debe aparecer el aviso antes del escaneo. Comprobar también retorno desde ajustes y Bluetooth del reloj desactivado mientras el aviso está abierto.
5. Con seguimiento previamente configurado, provocar una pérdida de conexión y comprobar que el intento automático de recuperación transcurre sin aviso.
6. En una pantalla pequeña, comprobar la lectura completa y ambas acciones. Mostrar el texto sin explicaciones a cinco personas sin conocimientos técnicos. Al menos cuatro deben identificar qué Bluetooth apagar y cuál debe seguir encendido.

7. Repetir la búsqueda manual con el otro dispositivo aún conectado y pulsar **Buscar sensor**. Comprobar que empieza el escaneo y se muestra el resultado habitual del intento.

Registrar resultados y condiciones de cada prueba física sin anotar códigos, identificadores ni lecturas personales.

## Resultado de implementación del 2026-11-15

- `testDebugUnitTest` y `assembleDebug` completados. 418 pruebas aprobadas, sin fallos ni omisiones. `git diff --check` pasó.
- T011 pendiente. ADB no mostró ningún dispositivo conectado. Quedan por comprobar la interacción y legibilidad en el reloj, la búsqueda con y sin el otro dispositivo conectado, la recuperación automática física y la comprensión del aviso por cinco personas.
