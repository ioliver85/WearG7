# Validación de recuperación — 2026-11-04

## Progreso

Referencia fijada Juggluco d8233ce3fe18ae57031a670c0c23677426733830. onDescriptorWrite elige autenticación con clave guardada cuando hay vínculo; resetCerts/dexResetKeys descartan material local y desconectan. No se ha encontrado un comando especial de reset remoto. Se han usado como referencia técnica, sin copiar implementación de Juggluco a producción.

Primeras siete regresiones: seis fallaron por las capacidades ausentes antes de implementar; después las siete pasan. Pruebas adicionales de helper y recuperación/publicación pasan. La primera suite completa ejecutó 363 pruebas con un fallo: el fixture de terminalJourneyPreservesLocalEvidence asumía motor sin recuperación y ahora agotaba el ciclo nuevo; se añade automaticRecovery=false solo en ese fixture para comprobar su propósito original, sin cambiar aserciones. PairingRecoveryTest comprueba por separado cierre, destino, intentos nuevos, tres reintentos, agotamiento y cancelación. No es un fallo de la comprobación criptográfica ni se han relajado expectativas de aceptación.

Se mantienen hash de FirstGlucoseReceiver, G7EgvParser y GlucoseAdmissionPolicy de 013. Cambios nuevos limitados a selección/reutilización de credencial confirmada y recuperación; sin nuevas versiones/dependencias, permisos, borrados ni manipulación de vínculos.

Pendiente suite/build final, preparación APK, instalación si existe conexión ADB y prueba física. ADB y mDNS no muestran reloj en este momento. No se acredita conexión recuperada ni primera lectura por pruebas JVM.

## Resultado final

Suite final `:app:testDebugUnitTest` PASS: 364 pruebas, cero fallos, errores y omitidas. `:app:assembleDebug` PASS; ejecución conjunta final BUILD SUCCESSFUL en 1m21s. Catorce pruebas nuevas en ConfirmedCredentialCacheTest, ResumePublicationTest, SavedAuthenticationTest y PairingRecoveryTest. JDK del jbr de Android Studio, sin cambiar configuración Gradle/JDK permanente.

La prueba adicional de rechazo remoto de clave reutilizada falló antes de añadir SavedCredentialRejected; después pasa en suite completa. La evidencia mantiene categoría de rechazo remoto: solo habilita invalidación y reconexión, nunca aceptación. También se prueban pérdida de vínculo después de token válido y rechazo remoto tras token válido: ambos siguen impidiendo aceptación.

Cobertura: trust Legacy/RemoteAccepted; dirección distinta; reserva obligatoria y no ofrecer credencial durante almacenamiento incierto; copia defensiva e invalidación; publicación confirmada reemplaza caché y publicación incierta no ofrece clave previa. Helper borra bytes prestados al terminar e invalida destino rechazado. Ruta saved omite rondas pero exige token/aceptación/vínculo. Ruta sin clave/vínculo inicia intercambio completo. Recuperación conserva endpoint, crea AuthenticationAttempt nuevo y cierra GATT antes de siguiente sesión; tres reintentos, agotamiento, cancelación y fallos no elegibles probados.

El seguimiento 013 conserva su suite y usa helper/caché en sesiones posteriores. FirstGlucoseReceiver.kt, G7EgvParser.kt y GlucoseAdmissionPolicy.kt mantienen los hashes originales. AES, PIN, matemáticas J-PAKE y pruebas de cero inicial no se han cambiado. No se añaden servicios, permisos, dependencias ni persistencia de glucosa.

La caché de credencial confirmada es efímera de proceso; invalidarla no borra registro cifrado ni vínculo. Tras reiniciar el proceso puede comprobarse una vez la credencial histórica, siempre con prueba nueva. Si no sirve se invalida y se rehace intercambio. Desinstalar elimina datos locales y esa reutilización no está disponible. Con vínculo ausente se usa J-PAKE aunque exista registro. No reconstruir claves perdidas ni aceptar claves alternativas.

## Artefacto e instalación

APK: app/build/outputs/apk/debug/WearG7-015-recover-pairing.apk
SHA256: 7DD1E97B36168EAA85C3794A7A3E95AB8B2A08CD8A22A6703F55FF2DA679DD6E

T009 parcialmente realizada: APK identificada preparada; instalación pendiente porque `adb devices` y mDNS no detectan reloj. No se han borrado datos, desvinculado sensores ni instalado por desinstalación. Para actualizar, usar `adb install -r` sobre el paquete existente con esta APK, conservando datos y vínculo.

T010 pendiente: requiere conectar manualmente en reloj/sensor y observar autenticación/primera lectura y tres ventanas. Si sigue fallando, registrar resultado de recuperación acotada sin declarar restaurada la conexión. La comparación con Juggluco y las pruebas JVM no demuestran por sí solas que se haya resuelto la discrepancia del sensor del propietario.

Constitución I–V revisada tras implementación: cambio justificado por fuente y delta; comprobaciones/datos íntegros; secreto solo en almacenamiento cifrado existente y copia efímera; verificación proporcional con hardware pendiente; sin lógica BLE en UI y recuperación acotada. No hay nuevas excepciones. No existe extensions.yml ni hooks; sin remoto ni publicación. `git diff --check` PASS.
