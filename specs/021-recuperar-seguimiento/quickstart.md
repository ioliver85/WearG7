# Guía de validación — Recuperación tras reinicio

## Preparación

Usar un Pixel Watch 3 con depuración ADB, un G7 emparejado disponible y Bluetooth y permisos concedidos. Registrar versión de reloj y app, estado de bloqueo, señal y tiempos relativos, sin códigos, identificadores ni valores de glucosa personales. Desde la raíz del repositorio, tras implementar:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Verificar con pruebas automatizadas migración, escritura fallida, referencia sustituida incluso con el mismo destino, admisión simultánea, pausa durante espera y rechazo de callbacks tardíos. Comprobar la promoción y el reinicio real en el reloj.

## Escenarios

| Criterio | Ejecución | Resultado esperado |
|---|---|---|
| SC-001, reloj | Establecer seguimiento, anotar una lectura admitida como referencia temporal y ejecutar `adb reboot`. Desbloquear si se requiere. Dejar WearG7 cerrada y observar las ventanas con evidencia de admisión. | Lectura nueva del mismo sensor en las dos primeras ventanas completas elegibles y una adicional en la siguiente. |
| SC-001, proceso | En una compilación debug, usar un mecanismo de prueba de terminación del PID propio sin detener el paquete, por ejemplo `adb shell run-as com.example.wearg7 kill -9 PID` si el entorno lo permite. Verificar cambio de PID y dejar la actividad cerrada. | Mismo resultado y sin volver a introducir el código. Si el mecanismo no termina el proceso o Android no lo recrea, registrar el resultado observado y el motivo si se conoce. |
| SC-002 | Confirmar «Conexión pausada», reiniciar y contar tres ventanas. Repetir con pérdida de proceso y reapertura. Probar reanudación con un requisito ausente y repetir con el requisito restaurado. | Cero búsquedas y conexiones hasta reanudar. El fallo de inicio conserva la pausa. |
| SC-003 | Perder el proceso con el sensor fuera de alcance. Esperar tres ventanas y acercarlo. | Estado de espera diferenciado de lectura nueva. Lectura dentro de las dos primeras ventanas completas tras recuperar alcance. |
| SC-004 | Abrir y reabrir WearG7 durante la recuperación. Pausar durante un intento. | Una sola sesión, recursos liberados y cero lecturas tardías tras confirmar la pausa. |
| SC-005 | Reiniciar con Bluetooth apagado y WearG7 activa antes del reinicio. Desde ajustes, activar Bluetooth sin abrir WearG7. Repetir abriendo WearG7 antes de activar para inspeccionar la acción. Volver a probar con pausa confirmada y WearG7 cerrada. En una ejecución adicional con el seguimiento activo y sin reiniciar, apagar y encender Bluetooth manteniendo la app cerrada. | En Activo, una lectura nueva del mismo sensor dentro de las dos primeras ventanas completas y una acción visible en la segunda ejecución. En Pausado, cero búsquedas o conexiones durante tres ventanas. El cambio de radio durante el seguimiento cancela los intentos mientras está apagada y recupera automáticamente al volver a activarla dentro de las dos primeras ventanas completas elegibles. |

Comprobar también «Forzar detención» por separado. Abrir WearG7 y verificar que aplica Activo o Pausado según el estado anterior. Una detención forzada no sirve como prueba de pérdida involuntaria. Registrar los resultados por escenario y dejar como pendientes los que carezcan de evidencia.

## Cómo contar ventanas y verificar la pausa

- Antes de cada ejecución, registrar tres ventanas consecutivas del G7 con un observador BLE pasivo independiente, limitado al sensor de prueba y sin conectarlo. Mantener la captura durante el escenario. Correlacionar los comienzos de ventana con el reloj externo usado para registrar reinicio, desbloqueo, cambio de PID y Bluetooth ON. Usar tiempos relativos y recuentos en el informe.
- Fijar el inicio elegible en el último hito externo necesario: reloj operativo y desbloqueado cuando corresponda, Bluetooth ON, permisos disponibles y sensor al alcance. En la prueba de pérdida de proceso con esos requisitos ya activos, tomar como referencia la terminación confirmada del PID. Contar las ventanas cuyo inicio observado sea igual o posterior a ese hito. Usar señales de admisión de WearG7 únicamente para comprobar el resultado, no para inferir las ventanas que faltaron.
- En la APK debug, disponer de evidencia de cada inicio y final de escaneo, intento y cierre de GATT, y admisión con una identidad de sesión efímera y un orden temporal. Para un reinicio, conservar la captura desde la primera entrega o recuperarla del búfer del reloj y verificar continuidad, con una captura positiva de referencia que demuestre que esos eventos se ven. Durante la pausa, exigir evidencia de que se cargó Pausado y de que la captura cubrió el intervalo completo. Si no se pueden atribuir los eventos a WearG7 o falta evidencia de captura o de ventanas, registrar «no verificable». Una lectura repetida en la interfaz por sí sola tampoco demuestra recuperación.
- Verificar la frescura comparando localmente el orden de la medición posterior con la última anterior al corte y con la siguiente ventana. Registrar solo el resultado de la comparación y la ventana, sin conservar marcas identificativas del sensor ni valores personales.

## Fallos de arranque y comprobación visual

- Forzar en debug la revocación entre la solicitud aceptada y la promoción, con una barrera de prueba o un fallo de promoción equivalente para la regresión. Verificar en el Pixel Watch 3 la revocación real si puede reproducirse. Comprobar cero actividad BLE, liberación de la reserva, ausencia de excepciones sin controlar y ANR, pausa confirmada intacta si aplica, y recuperación desde la acción disponible al devolver el permiso. Si no se reproduce la carrera real, registrar por separado el resultado de la inyección y la comprobación física pendiente.
- En el Pixel Watch 3, mostrar «Reconectando», «Conexión pausada» y fallo de reanudación. En cada estado, leer el mensaje y el motivo sin texto cortado, localizar la acción y ejecutarla con un toque. Verificar que el estado y la acción de recuperación siguen visibles aunque no haya lectura. Repetir la comprobación de diseño en pantallas redondas de 192 y 227 dp, con dispositivo o emulador según disponibilidad, y registrar el tamaño, resultado y entorno por separado.
