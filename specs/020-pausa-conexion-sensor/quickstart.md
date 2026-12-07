# Guía de validación de la funcionalidad 020

## Preparación

Desde la raíz del repositorio, tras implementar, ejecutar:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Para la validación física, usar un reloj Wear OS accesible por ADB, un móvil y un sensor compatibles, y confirmar una lectura en el reloj antes de empezar. Registrar versiones, condiciones y resultados sin incluir códigos, direcciones ni valores de glucosa.

## Comprobaciones automatizadas

1. Simular pausa con entrega pendiente y reclamada, con alarma o escucha pendiente y durante búsqueda o conexión. Diferir por separado el fin de la adquisición y el desmontaje del servicio. Comprobar que la confirmación de la pausa espera ambos y la escritura. Simular callbacks tardíos y comprobar cero adquisiciones o publicaciones nuevas de la sesión cancelada.
2. Recrear los propietarios con la pausa persistida, sin lectura en memoria y con solicitudes tardías. Verificar que se restaura la pantalla pausada y se bloquean búsqueda manual o automática y callbacks de permisos.
3. Reanudar con credencial confirmada desde proceso nuevo. Verificar búsqueda dirigida al mismo destino, admisión de la primera lectura válida sin línea base y programación de la siguiente ventana. Cubrir credencial inválida, radio desactivada y sensor ocupado. Simular fallo de solicitud o promoción del servicio y de escritura al reanudar. Comprobar motivo, pausa persistida, ausencia de actividad BLE tras reabrir y reintento explícito con el mismo botón.
4. Repetir pulsaciones y pausar durante la reanudación. Inyectar una respuesta tardía en esa misma secuencia. Comprobar que hay una entrega como máximo, que la limpieza precede a otra adquisición y que la respuesta cancelada no llega a la pantalla ni a Nightscout.
5. Verificar estado, acción y frescura, con y sin lectura previa, al cruzar el umbral de diez minutos. Ejecutar las regresiones del flujo normal de emparejamiento y seguimiento.

## Alternancia en reloj y móvil

1. En la pantalla de glucosa, localizar el botón sin ayuda, pulsarlo y comprobar que aparece «¿Pausar la conexión con el sensor?». Dejar el diálogo abierto durante una ventana y comprobar que se admite una lectura. Pulsar «Cancelar» y comprobar que el seguimiento continúa. Volver a abrir el diálogo, confirmar con «Pausar conexión» y esperar «Conexión pausada». Revisar indicación, legibilidad y tamaño táctil en pantalla circular.
2. Con la pantalla apagada, observar tres ventanas consecutivas sin actividad de adquisición de WearG7. Repetir la observación tras cerrar y reabrir la app y tras reiniciar el reloj, usando diagnóstico de actividad sin datos sensibles.
3. Conectar la app del móvil durante la pausa y comprobar que recibe al menos una lectura. Liberar el sensor desde el móvil y pulsar «Reanudar conexión» una vez en el reloj. Comprobar «Reconectando» y dos lecturas nuevas consecutivas sin volver a introducir el código.
4. Repetir mientras el móvil ocupa el sensor o el reloj lo tiene fuera de alcance. Comprobar que el reloj permite abrir y confirmar otra pausa durante la reconexión. Verificar por separado que un impedimento como Bluetooth apagado muestra su acción de recuperación.

Comparar con [criterios de éxito](spec.md) y [contrato de interfaz](contracts/glucose-pause-ui.md). Las comprobaciones automatizadas cubren las transiciones y la cancelación. La alternancia y el cese efectivo de actividad BLE requieren observación en hardware.

## Resultado del 15 de noviembre de 2026

- Línea base de Gradle completada con el JDK de Android Studio. La compilación y las pruebas finales pasaron con 407 pruebas unitarias y la APK debug en `app/build/outputs/apk/debug/app-debug.apk`.
- Las regresiones ejercitan el bloqueo de entregas durante la pausa, el orden de limpieza, el arranque fallido y el reintento, la autenticación dirigida sin PIN, la primera lectura tras reabrir y el rechazo de lecturas tardías antes de publicar en Nightscout.
- T011 y T019 siguen abiertas. ADB no detectó dispositivos conectados ni servicios de depuración inalámbrica. Quedan por verificar el relevo entre reloj y móvil, tres ventanas sin actividad BLE durante la pausa, la persistencia tras reiniciar el reloj y la presentación en pantalla física.
