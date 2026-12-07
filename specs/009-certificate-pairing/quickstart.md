# Prueba en reloj físico

1. Instalar `app/build/outputs/apk/debug/app-debug.apk` en el reloj. Esta ruta no requiere Juggluco ni aplicación de teléfono.
2. Abrir Logcat con filtro `package:com.example.wearg7 tag:WearG7`, o ejecutar `adb logcat -v threadtime WearG7:D *:S`.
3. Iniciar un intento desde WearG7. Tras VERIFYING y CONFIRMING, un primer vínculo `auth=1,bond=2`, o la respuesta `auth=2,bond=2` observada en el reloj, debe entrar en CERTIFICATES y CERTIFICATE_CHALLENGE; después, BONDING y REMOTE_ACCEPTED solo cuando Android informe Bonded. Para `auth=2` se exige el intercambio de certificados incluso con un vínculo Android previo.
4. Si falla, conservar el tramo desde ATTEMPT_START hasta AUTH_FAILURE/ATTEMPT_END. Los mensajes nuevos incluyen canal, opcode numérico y longitud sin el contenido sensible.
5. Comprobar la primera lectura y su procedencia antes de dar por cerrada T008. Un intercambio simulado o una APK compilada no acredita interoperabilidad.

Limitación actual: los formatos remotos de firma, cadena y confirmación deben contrastarse con la respuesta física. Un fallo INVALID_PROOF en CERTIFICATES apunta a coherencia de cadena; en CERTIFICATE_CHALLENGE apunta a la prueba del nonce. INVALID_MESSAGE requiere revisar opcode/longitud/estado del mensaje inmediatamente anterior.

La compilación release no emite estas trazas de diagnóstico; usar debug para esta prueba. No borrar vínculos ni cambiar de sensor como parte de este procedimiento sin una decisión explícita.

En el diálogo de vinculación Android: confirmar OK y comprobar que WearG7 vuelve
al mismo intento. Si el sistema oculta completamente la app, debe aparecer
ACTIVITY_STOP y SYSTEM_UI_HANDOFF PENDING, seguido de ACTIVITY_START y SYSTEM_UI_HANDOFF
COMPLETED al volver. Si solo la pausa, puede aparecer ACTIVITY_PAUSE sin STOP.
Conservar ese tramo y los eventos BOND_STATE si el diálogo vuelve a desaparecer.
