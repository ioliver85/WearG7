# Decisiones

- Usar los ajustes Bluetooth del reloj. La API pública de retirada de vínculo en CompanionDeviceManager requiere una asociación y una versión reciente de Android. La app admite desde API 30 y su alta actual no crea esa asociación. [Android Developers](https://developer.android.com/reference/android/companion/CompanionDeviceManager#removeBond(int))
- Borrar el selector persistente tras desactivar el seguimiento. Eliminar solo el código de la interfaz o la credencial anterior del formato legado permitiría recuperar la credencial publicada.
- Cancelar el envío en curso cuando sea posible. Una petición ya entregada al servidor conserva los efectos que tuviera.
