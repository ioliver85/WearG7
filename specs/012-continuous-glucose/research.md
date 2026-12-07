# Investigación

## Decisión: reutilizar recepciones acotadas

Motivo: código actual cierra sesión tras éxito; conservar contrato y agregar coordinación periódica evita prolongar presupuestos de primera lectura. Alternativa: flujo continuo sobre GATT; exige rediseñar presupuesto y desconexiones. Riesgo pendiente: ventanas BLE y temporización reales requieren reloj/sensor.

## Decisión: servicio y propietario de proceso

Investigación delegada de solo lectura confirmó cancelaciones en onStop/onCleared y riesgo de alojar VM en Activity. Se emplea instancia explícita de proceso, servicio como dueño de duración y Activity como observador. START_NOT_STICKY; sin reinicio automático. Alternativa: controlador nuevo separado de VM; mayor reescritura sin necesidad para este alcance.

Android documenta connectedDevice para interacción BLE duradera y sus permisos:
- https://developer.android.com/develop/connectivity/bluetooth/ble/background
- https://developer.android.com/develop/background-work/services/fgs/service-types#connected-device

Servicio se inicia desde la acción visible antes de ocultarse; notificación genérica. No se solicita bloqueo permanente de CPU ni se afirma exactitud durante suspensión. Prueba física debe verificar varios ciclos con pantalla apagada.

## Decisión: tiempo y duplicados

Planificar con elapsedRealtime y edad recibida, no reloj civil. Sembrar política con medición/secuencia anterior; no renovar receivedElapsedMs ante repeticiones. Separar ciclos normales de presupuesto de recuperación.

## Temporización al dormir

La documentación distingue uptime (Handler/delay) de elapsed real time y permite setExact con OnAlarmListener sin SCHEDULE_EXACT_ALARM. Se usa una alarma de proceso cancelable y un wake lock acotado por sesión. Alternativa descartada: bloqueo de CPU permanente durante espera, con gasto evitable. Doze puede aplazar setExact; se declara como limitación de validación física.
https://developer.android.com/develop/background-work/services/alarms
