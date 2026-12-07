# Tareas

- [x] T001 Extraer certificados públicos y licencia con `tools/import_juggluco_certificates.py`, recursos bajo `app/src/main/resources/juggluco/`.
- [x] T002 Implementar firma inyectable y verificaciones en `app/src/main/java/com/example/wearg7/crypto/G7CertificateAuthenticator.kt`.
- [x] T003 Implementar ventana dúplex y flujo acotado en `app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt` y `CertificateExchange.kt`.
- [x] T004 Integrar ruta y bonding en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`, `RemoteAcceptancePolicy.kt`, estados y trazas.
- [x] T005 Añadir regresiones de flujo, errores, cancelación y firma en `app/src/test/java/com/example/wearg7/protocol/CertificateExchangeTest.kt` y `crypto/G7CertificateAuthenticatorTest.kt`.
- [x] T006 Ejecutar pruebas/ensamblados y comprobar recursos en APK; evidencia en `specs/009-certificate-pairing/validation.md`.
- [x] T007 Aprovisionar firmante de producción bajo la excepción expresa `exception.md`; reintento admitido por la revisión automática.
- [ ] T008 Validar primer vínculo y lectura en reloj/sensor reales; registrar en `specs/009-certificate-pairing/validation.md`.
- [x] T009 Diagnosticar rechazo de confirmación: registrar opcode, longitud, canal y authStatus/bondStatus solo para el frame 05 de tres bytes; probar que el rechazo se conserva y generar APK debug.
- [x] T010 Admitir 05/02/02 solo como ruta de certificados, ligada al recibo del intercambio y Bonded real; probar ausencia de recibo, recibo ajeno y errores; generar APK debug.
- [x] T011 Recibir certificados Crypto antes o sin metadata mediante longitud DER acotada; validar metadata opcional, orden, tamaños, codificación y pruebas; generar APK debug.
- [x] T012 Admitir cierre 0D de nueve bytes como transición opaca, enviar 06/19 y exigir BondReady explícito antes del recibo; probar negativos, privacidad y generar APK debug.
- [x] T013 Conservar el intento durante el diálogo Android con ventana acotada, retorno sin reiniciar, cancelación fuera de ventana y trazas de lifecycle; pruebas y APK debug.
- [x] T014 Precargar la identidad y medir el inicio de la primera escritura.
- [x] T015 Verificar orden y medida con pruebas JVM y compilar debug.
- [ ] T016 Medir el intervalo en reloj y comprobar el resultado del intercambio.
