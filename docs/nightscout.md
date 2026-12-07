# Send readings to Nightscout

[Español](#español)

Nightscout lets you view your readings in a web browser. If you already have a Nightscout server, you can have your watch send new readings to it. Setup is optional and uploads are off by default.

## Set up uploads

1. Check that the watch has internet access. Ask whoever administers your server for the base address starting with `https://`, the API mode, and a credential with permission to add readings.
2. On the G7 Direct start or tracking screen, scroll to **Nightscout**.
3. Under **URL base HTTPS** (HTTPS base URL), enter your server address.
4. Under **Modo** (Mode), select **API v3** if you have a **Token de acceso** (Access token) with permission to save readings. Select **API v1** if your server requires its **API_SECRET**. Enter the credential on the watch.
5. Tap **Probar conexión** (Test connection). The app contacts your server without adding test readings. On some servers the app can confirm that the server responds while write access remains unverified.
6. Tap **Activar envío** (Enable uploads) to save the settings and start sending new readings. After the next reading, check that its value and timestamp appear in Nightscout. To save your settings for later, use **Guardar** (Save) with uploads disabled.

[Nightscout security documentation](https://nightscout.github.io/nightscout/security/)

## Check the status of each upload

| Watch status | What it means |
| --- | --- |
| **Enviando** (Sending) | The watch is trying to send the reading. |
| **Enviado** (Sent) | The server confirmed the upload or recognized that it already had the entry. |
| **Sin confirmar** (Unconfirmed) | The watch could not confirm the result. Check whether the reading appears on the server. |
| **Sin envío** (Not sent) | The upload was skipped or rejected. Check your credentials, internet connection, and API mode. |

If the server is unavailable, you can still see readings the watch receives from the sensor. Once the connection returns, the watch will try to send the next valid reading. Earlier readings are not retried as part of that upload.

Use **Desactivar envío** (Disable uploads) to stop uploads and keep the settings. Use **Borrar configuración** (Clear settings) to remove the address and credential from the watch. To delete readings already on the server, use Nightscout. [Privacy and data](privacidad.md)

---

# Español

**Enviar lecturas a Nightscout**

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

Usa **Desactivar envío** para dejar de enviar y conservar la configuración. Usa **Borrar configuración** para eliminar del reloj la dirección y la credencial. Si quieres borrar lecturas que ya están en el servidor, hazlo desde Nightscout. [Privacidad y datos](privacidad.md#español)
