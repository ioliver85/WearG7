# Validación

1. Con un sensor de prueba activo, abrir la acción y cancelar. Comprobar que la lectura y el seguimiento continúan.
2. Confirmar durante el seguimiento y repetir con la conexión pausada. Verificar el código vacío y que desaparezca la lectura. Probar también con Bluetooth apagado.
3. Reabrir, reiniciar y encender Bluetooth. Comprobar que no se recupera la sesión. Abrir ajustes desde el resultado, retirar el vínculo si figura e iniciar un alta manual.
4. Verificar que la configuración de Nightscout se conserva y no aparecen nuevas lecturas del sensor anterior tras el cierre.
5. Ejecutar `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug`.
