# Decisiones

- **Selección**. Conservar la conexión directa con un anuncio utilizable y usar la espera de Android cuando el intento carece de anuncio. La lista de dispositivos vinculados permite recuperar el dispositivo exacto. [Android BLE en segundo plano](https://developer.android.com/develop/connectivity/bluetooth/ble/background#connect-to-a-device).
- **Plazo**. Acotar la espera a la ventana y a 30 segundos. Una conexión establecida dentro del plazo puede completar el resto de fases con sus límites actuales.
- **Propiedad**. Reutilizar el arbitraje existente y cerrar GATT en cada intento. Retener una sesión entre ventanas exigiría volver a controlar los callbacks y el consumo en reposo.
