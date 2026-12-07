# Guía de validación

## Prerrequisitos

Implementación de 013, SDK/JDK configurados como en proyecto, fixtures sintéticos existentes. Para prueba física: reloj Wear OS y sensor del propietario; no incorporar códigos, identificadores ni glucosa personal a los documentos. Registrar versión de APK/commit, reloj y condiciones sin datos privados.

## Comprobaciones automatizadas

Desde D:\src\WearG7:

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

Esperado: suite completa anterior y nuevas pruebas pasan; APK debug generada. Resultado de implementación: ambos comandos pasan; suite final de 345 pruebas sin fallos. Evidencia y límites en [validation.md](validation.md).

1. Ejecutar regresiones de FirstGlucoseFlowTest, FirstGlucoseLifecycleTest, AutoReconnectionTest, RecoveryIsolationTest, autenticación y almacenamiento existentes sin cambiar expectativas iniciales.
2. Probar ambas órdenes de doble hito: dibujo antes de fin de job y fin de job antes de dibujo. Cero runner calls hasta ambos; fallo/cancelación inicial nunca arranca seguimiento.
3. Reloj virtual: primera lectura con edad conocida y tres posteriores separadas 300000 ms; verificar fórmula de agenda y ausencia de deriva. Valor igual con nuevo tiempo sí actualiza. Cambiar reloj civil no cambia agenda.
4. Duplicados, anteriores, tendencia ausente, datos inválidos y sin avance: preservar último tiempo; umbral 599999/600000 ms; no renovar presupuesto con duplicados.
5. Silencio y desconexión: adquisición regular de hasta 120 s. En reconexión, comprobar que la búsqueda dirigida sigue abierta tras más de diez minutos, ignora candidatos ajenos y una lectura nueva restablece la cadencia.
6. Detener en espera, acquire, conexión, publicación y devolución de candidato: reserva/cierre una vez, cero adquisiciones durante diez minutos simulados, StoragePending no se oculta.
7. Ocultar y recrear pantalla, doble inicio, doble ack, generación anterior: sin segundo propietario, sin reanudación automática ni cambio de sensor.

## Prueba física

Identificar el reloj con `adb devices -l` y usar la APK correspondiente al commit que se quiera validar. Si hace falta instalarla, compilar y ejecutar `adb -s <destino> install -r app/build/outputs/apk/debug/app-debug.apk`, sustituyendo `<destino>` por el que lista ADB para ese reloj. Abrir WearG7 manualmente.

1. Conectar manualmente igual que en versión previa y observar primera lectura. Confirmar ausencia de pasos/permisos nuevos; si falla, detener validación y registrar regresión sin tocar autenticación como solución automática.
2. Mantener la app visible y el reloj activo durante tres ventanas posteriores de cinco minutos. Registrar por ciclo si aparece una medición nueva sin acción manual. Si el valor es igual, comprobar que la antigüedad vuelve a corresponder a la nueva medición.
3. Antes de iniciar la sesión con la APK debug, abrir otra terminal y ejecutar `adb -s <destino> logcat -T 1 -v brief WearG7PeriodicLatency:D '*:S'`. Por cada lectura posterior que llegue a dibujarse por primera vez, esperar una línea `duration_ms=<duración>`. El límite de SC-001 es de 5000 ms por ciclo. Correlacionar las líneas nuevas con los ciclos observados. Si falta una duración o no se puede asociar al ciclo correspondiente, marcar su latencia como NO EJECUTADA y registrar la cadencia por separado. Guardar únicamente duraciones relativas y resultados.
4. Verificar legibilidad y pulsación de Detener en reloj redondo. Tras detener, comprobar que cesan las adquisiciones y que la lectura conserva su antigüedad.
5. En sesión de prueba controlada, interrumpir la comunicación y comprobar que WearG7 sigue buscando el mismo sensor. Ocultar y volver a abrir durante la reconexión, y verificar que continúa. En otra sesión, pulsar Detener durante la reconexión y verificar que cesa la búsqueda.

Registrar cada caso como PASS/FAIL/NO EJECUTADO. Un PASS JVM no acredita interoperabilidad. La recepción periódica no se considera aceptada hasta completar la prueba física. Referencias: [modelo](data-model.md), [contrato](contracts/periodic-followup.md), [spec](spec.md).

## Estado físico actual

T030/T031/T034 NO EJECUTADAS. La APK debug con T033 está preparada. Comprobar la disponibilidad del reloj y la versión instalada al iniciar la prueba. Véase [validation.md](validation.md).
