# Connect and use G7 Direct

[Español](#español)

## Connect your sensor

1. Put on your watch, move it close to the Dexcom G7 sensor, and check that **Bluetooth** is on. If you have just started a sensor, wait for your usual system to show that it is receiving readings.
2. Open **G7 Direct**. Enter your sensor's four-digit code and tap **Conectar sensor** (Connect sensor). If you see **Buscar sensor** (Search for sensor), tap it to continue.
3. If the watch asks for **Nearby devices** access, allow it. On older versions of Wear OS, Android may ask for **Location** access to scan over Bluetooth. If the app shows **Permitir alarmas** (Allow alarms), follow that prompt to let the watch schedule background scans.
4. If you see a Bluetooth pairing request, check that it belongs to the pairing you just started and tap **Pair** or **OK**. Keep the watch close to the sensor while it waits for the first reading. This can take several minutes.
5. Check that you see a value in **mg/dL** or **BAJO** (LOW), along with the age of the reading when available. Before using G7 Direct as an additional display, check that your usual system is still receiving readings and compare the timestamps on both displays.

## Understand the display

- **Hace …** (… ago) shows how long ago the reading was taken. Once it is 10 minutes old, the tracking screen may show **Lectura desactualizada** (Stale reading).
- **A signed number** next to the glucose value shows the change from the previous reading in mg/dL. It appears when two comparable readings are available.
- **Reconectando** (Reconnecting) or **Sin lectura disponible** (No reading available) means you should wait for a new reading or check the connection. In the meantime, check your usual system.
- **Lectura del sensor perdida** (Missed sensor reading) means an expected update did not arrive. If you see **Activar avisos** (Enable notifications), use it to grant notification permission. Sound and vibration depend on your watch settings.

## Pause tracking or switch sensors

- **Pause and resume with the same sensor.** Scroll to **Pausar conexión** (Pause connection) and confirm. The watch keeps the pairing. Tap **Reanudar conexión** (Resume connection) to start receiving readings again.
- **Switch sensors.** Scroll to **Desemparejar sensor** (Unpair sensor) and confirm. The app stops tracking and clears the saved pairing. If the previous sensor still appears in the Bluetooth device list, use **Ajustes Bluetooth** (Bluetooth settings) to forget it there. Return to G7 Direct and enter the new sensor's code. Your Nightscout settings are kept.

These actions apply to G7 Direct on the watch. Follow your usual system's instructions to start or end a Dexcom G7 session.

## Troubleshooting

| What you see | What to do |
| --- | --- |
| The watch cannot find the sensor | Move the watch closer to the sensor, check Bluetooth, and make sure G7 Direct has the permissions it requests. If other G7 sensors are nearby, try moving away from them while pairing. |
| The app asks you to check the code | Tap **Editar código** (Edit code) and check the four digits on your current sensor's applicator. |
| The reading takes a while to arrive or appears stale | Check that the sensor is sending readings to your usual system. On the watch, check whether tracking is paused and use **Reanudar conexión** (Resume connection) or **Reintentar** (Retry) if available. |
| Your usual app or receiver stops getting readings after you connect the watch | Tap **Pausar conexión** (Pause connection) in G7 Direct and follow your usual system's instructions to restore readings. Compatibility with all combinations of phones, receivers, and pumps remains unverified. |
| Readings reach the watch but do not reach Nightscout | Check the watch's internet connection and follow the [Nightscout guide](nightscout.md). |

[Dexcom guidance on G7 pairing problems](https://www.dexcom.com/es-us/faqs/why-is-my-display-device-still-searching-for-sensor-and-not-pairing)

---

# Español

**Conectar y usar G7 Direct**

## Conecta tu sensor

1. Ponte el reloj, acerca el sensor Dexcom G7 y comprueba que **Bluetooth** está activo. Si acabas de iniciar un sensor, espera a que tu sistema habitual indique que ya recibe lecturas.
2. Abre **G7 Direct**. Escribe el código de cuatro cifras de tu sensor y toca **Conectar sensor**. Si aparece el botón **Buscar sensor**, tócalo para continuar.
3. Si el reloj pide acceso a **Dispositivos cercanos**, permítelo. En versiones antiguas de Wear OS, Android puede pedir **Ubicación** para que funcione la búsqueda Bluetooth. Si la app muestra **Permitir alarmas**, sigue esa opción para que el reloj pueda programar búsquedas en segundo plano.
4. Si aparece una solicitud de emparejamiento Bluetooth, comprueba que corresponde al proceso que acabas de iniciar y toca **Emparejar** o **Aceptar**. Mantén el reloj cerca del sensor mientras espera la primera lectura. Puede tardar varios minutos.
5. Comprueba que aparece una cifra en **mg/dL** o **BAJO**, junto con la antigüedad de la lectura cuando está disponible. Antes de usar G7 Direct como pantalla adicional, comprueba que tu sistema habitual sigue recibiendo lecturas y compara las horas de ambas pantallas.

## Entiende lo que ves

- **Hace …** indica cuánto tiempo ha pasado desde la lectura. A partir de 10 minutos, la pantalla de seguimiento puede marcarla como **Lectura desactualizada**.
- **Un número con signo** junto a la glucosa es cuánto cambió respecto a la lectura anterior, en mg/dL. Solo aparece cuando hay dos lecturas que se pueden comparar.
- **Reconectando** o **Sin lectura disponible** indican que toca esperar a una lectura nueva o revisar la conexión. Consulta tu sistema habitual mientras tanto.
- **Lectura del sensor perdida** es un aviso de que faltó una actualización esperada. Si ves **Activar avisos**, úsalo para dar permiso a las notificaciones. El sonido y la vibración dependen de los ajustes del reloj.

## Pausa la conexión o cambia de sensor

- **Pausar y volver con el mismo sensor.** Desplázate hasta **Pausar conexión** y confirma. El reloj guarda el emparejamiento. Para volver a recibir lecturas, toca **Reanudar conexión**.
- **Cambiar de sensor.** Desplázate hasta **Desemparejar sensor** y confirma. La app detiene el seguimiento y elimina el emparejamiento guardado. Si el sensor anterior sigue en la lista Bluetooth, puedes usar **Ajustes Bluetooth** para olvidarlo allí. Vuelve a G7 Direct e introduce el código del sensor nuevo. Tus ajustes de Nightscout se conservan.

Estas acciones afectan a G7 Direct en el reloj. Para iniciar o finalizar una sesión de Dexcom G7, sigue las instrucciones de tu sistema habitual.

## Si algo falla

| Lo que ves | Qué puedes hacer |
| --- | --- |
| El reloj no encuentra el sensor | Acerca el reloj al sensor, comprueba Bluetooth y revisa que G7 Direct tenga los permisos que solicita. Si hay otros G7 cerca, prueba a alejarte de ellos durante el emparejamiento. |
| La app te pide revisar el código | Pulsa **Editar código** y comprueba las cuatro cifras del aplicador de tu sensor actual. |
| La lectura tarda o aparece desactualizada | Comprueba que el sensor está enviando lecturas a tu sistema habitual. En el reloj, revisa si la conexión está pausada y usa **Reanudar conexión** o **Reintentar** si aparece. |
| Tu app o receptor habitual pierde las lecturas después de conectar el reloj | Usa **Pausar conexión** en G7 Direct y recupera las lecturas en tu sistema habitual según sus instrucciones. La coexistencia con todas las combinaciones de móviles, receptores y bombas está por comprobar. |
| Las lecturas llegan al reloj pero no a Nightscout | Revisa la conexión a Internet del reloj y sigue la [guía de Nightscout](nightscout.md#español). |

[Consejos de Dexcom para problemas de emparejamiento del G7](https://www.dexcom.com/es-us/faqs/why-is-my-display-device-still-searching-for-sensor-and-not-pairing)
