# Privacidad y datos

- **Conexión al sensor.** G7 Direct recibe las lecturas por Bluetooth. Los datos necesarios para volver a conectar el sensor se guardan cifrados en el reloj. Puedes eliminarlos desde **Desemparejar sensor**.
- **Lecturas en el reloj.** La app mantiene las lecturas necesarias en memoria para mostrar la última y calcular el cambio respecto a la anterior. Esta versión carece de historial persistente de glucosa.
- **Envío opcional a Nightscout.** Si activas el envío, el reloj transmite las lecturas nuevas admitidas y su hora a la dirección HTTPS que configures, junto con la identificación de la aplicación. La configuración y la credencial se guardan cifradas en el reloj. **Probar conexión** contacta con tu servidor para comprobar el acceso.
- **Lecturas ya enviadas.** Quien administre el servidor puede tener acceso a ellas. Los plazos de conservación, las copias y el acceso dependen de tu servidor Nightscout. Borrar la configuración del reloj elimina los ajustes locales. Las lecturas que ya recibió el servidor se gestionan allí.
- **Informes de errores.** Los informes de GitHub pueden ser públicos. Describe el problema con el texto del aviso y los pasos que seguiste. Mantén en privado las lecturas, las capturas con información personal, el código y el número de serie del sensor, y la dirección y credenciales de Nightscout.
