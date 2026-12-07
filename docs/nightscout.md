# Enviar lecturas a Nightscout

Nightscout es un servicio que permite consultar tus lecturas desde un navegador. Si ya tienes un servidor Nightscout, puedes hacer que el reloj le envíe las lecturas nuevas. La configuración es opcional y el envío empieza desactivado.

## Configura el envío

1. Comprueba que el reloj tiene acceso a Internet. Pide a quien administra tu servidor la dirección principal que empieza por `https://`, el modo de API y una credencial autorizada para añadir lecturas.
2. En la pantalla inicial o de seguimiento de **G7 Direct**, desplázate hasta **Nightscout**.
3. En **URL base HTTPS**, escribe la dirección de tu servidor.
4. En **Modo**, elige **API v3** si tienes un **Token de acceso** con permiso para guardar lecturas. Elige **API v1** si tu servidor te pide su **API_SECRET**. Introduce la credencial en el reloj.
5. Toca **Probar conexión**. Esta comprobación contacta con tu servidor sin añadir lecturas de prueba. En algunos servidores, la app podrá confirmar que responde y el permiso para guardar lecturas quedará pendiente de verificar.
6. Toca **Activar envío** para guardar la configuración y empezar a enviar lecturas nuevas. Tras la siguiente lectura, comprueba que valor y hora aparecen en tu Nightscout. Si solo quieres conservar los ajustes para más adelante, usa **Guardar** con el envío desactivado.

[Documentación de seguridad de Nightscout](https://nightscout.github.io/nightscout/security/)

## Lee el estado de cada envío

| Estado en el reloj | Qué indica |
| --- | --- |
| **Enviando** | El reloj está intentando enviar esa lectura. |
| **Enviado** | El servidor confirmó el envío o reconoció que ya tenía esa entrada. |
| **Sin confirmar** | El reloj no pudo confirmar el resultado. Comprueba si la lectura aparece en el servidor. |
| **Sin envío** | El intento se omitió o fue rechazado. Revisa las credenciales, el acceso a Internet y el modo de API. |

Si el servidor falla, puedes seguir viendo en el reloj las lecturas que reciba del sensor. Cuando vuelva la conexión, el reloj intentará enviar la siguiente lectura válida. Los envíos pendientes de lecturas anteriores quedan fuera de ese intento.

Usa **Desactivar envío** para dejar de enviar y conservar la configuración. Usa **Borrar configuración** para eliminar del reloj la dirección y la credencial. Si quieres borrar lecturas que ya están en el servidor, hazlo desde Nightscout. [Privacidad y datos](privacidad.md)
