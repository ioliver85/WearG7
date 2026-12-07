# Conectar y usar G7 Direct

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
| Las lecturas llegan al reloj pero no a Nightscout | Revisa la conexión a Internet del reloj y sigue la [guía de Nightscout](nightscout.md). |

[Consejos de Dexcom para problemas de emparejamiento del G7](https://www.dexcom.com/es-us/faqs/why-is-my-display-device-still-searching-for-sensor-and-not-pairing)
