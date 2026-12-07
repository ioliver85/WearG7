# Plan: recuperar emparejamiento

## Contexto e investigación

Kotlin/Android/Wear y versiones actuales, sin nuevas dependencias. Inspeccionados motor, SessionAttempt, proveedor cifrado, reserva de recorrido, puertos BondController y sesiones posteriores 013. Fuentes Juggluco fijadas y consultadas en out/auth-reference; enlaces en research.md de 014. El navegador falla al obtener GitHub; referencia local descargada por HTTPS. No copiar implementación de referencia.

La app guardaba credenciales aceptadas pero las descartaba de memoria tras recuperar y siempre ejecutaba J-PAKE. Se añade caché efímera que solo recibe credenciales RemoteAccepted tras recuperación cifrada seleccionada o publicación confirmada exitosa. Nunca lee otros slots ni ignora almacenamiento incierto.

## Diseño y modelo

ConfirmedCredentialCache posee una copia de una G7Credentials aceptada. copyFor(endpoint) exige igualdad exacta de dirección y devuelve copia defensiva; install e invalidate borran bytes antiguos. Cache sin toString de secretos. La invalidación es de proceso y no elimina historial cifrado; tras reiniciar puede probarse una vez la credencial histórica con nueva verificación antes de pasar al intercambio completo.

CredentialWriter añade resume(endpoint) e invalidateResume(endpoint), por defecto null/no-op para adaptadores existentes. AuthenticationProcessProvider mantiene caché tras recuperación con trust RemoteAccepted y resultado seleccionado; exige reserva propia y coordinator.canAdmit al consultar. Publicar invalida copia previa del endpoint y solo instala otra si AuthenticationTerminal.Succeeded. Cualquier publicación incierta queda sin credencial reutilizable. Delegar esos métodos en wrappers reservados de G7StateMachine y FollowupSessionRunner.

Helper authenticateWithSavedCredentials(session,pin,attempt,writer,change) consulta copia solo con bond Bonded, valida endpoint y tamaño de clave, llama al motor y borra copia al terminar. El motor authenticate admite parámetro opcional savedCredentials; solo con dirección coincidente y Bonded omite J-PAKE y abre AuthenticationInbox para autenticar token y aceptación existentes. Al faltar requisitos mantiene exchange completo. El resultado se copia antes de borrar credencial temporal. El helper invalida caché ante TokenHashMismatch o RemoteRefreshRequired y propaga el fallo: nunca continúa en esa misma conexión.

PairingRecoveryPolicy solo reconoce TokenHashMismatch en VerifyingRemoteKey o RemoteRefreshRequired; se compone con RecoveryPolicy sin cambiar su semántica previa. G7StateMachine admite esas incidencias como inicio de ciclo dirigido (mismo target, RecoveryCycle 3/10min). Cada SessionAttempt crea AuthenticationAttempt y material nuevo; cleanup antes del siguiente. En sesiones 013, el coordinador reconoce la misma política con su presupuesto original, sin recuperación anidada dentro del runner.

La ruta completa sin caché no cambia comandos, matemáticas o recepción. No se modifica BondPlatform ni se usa removeBond por reflexión. No existe reset remoto especial demostrado en la referencia; no inventar comandos. No recuperar en errores de prueba, permisos, almacenamiento o código inválido. No reintentar si se cancela.

## Constitución antes y después del diseño

I: PASS, delta sobre código existente y referencia. II: PASS, checks completos y estados explícitos. III: PASS, copia de credencial ya cifrada solo en proceso, sin nuevos destinos ni logs secretos. IV: PASS de diseño, pruebas previas al cambio y hardware separado. V: PASS, sin nuevo flujo UI, límites/cancelación estructurada. Sin excepciones. El soporte físico está pendiente de comprobación.

## Archivos y verificación

Nuevos: storage/ConfirmedCredentialCache.kt y protocol/PairingRecovery.kt. Cambios: CredentialWriter, AuthenticationProcessProvider, G7PairingEngine, defaults de SessionAttempt/G7StateMachine/FollowupSessionRunner, wrappers reservados y PeriodicGlucoseCoordinator. Pruebas nuevas de caché, autenticación guardada y recuperación. Mantener pruebas existentes sin adaptarlas para ocultar fallos.

Ejecutar :app:testDebugUnitTest y :app:assembleDebug con jbr de Android Studio. Preparar WearG7-015-recover-pairing.apk y SHA256. Instalar con adb install -r si hay reloj accesible, nunca desinstalar ni borrar datos. El propietario inicia conexión manual con su código sin compartirlo. Si persiste mismatch tras recuperación acotada, registrar límite físico y no anunciar conexión restaurada.

## Rechazo posterior de credencial guardada

Juggluco también invalida credencial reutilizada si el token se comprobó pero la aceptación remota posterior la rechaza. Etiquetar ese caso específico dentro de la ruta saved como SavedCredentialRejected, conservar categoría RemoteRejected y permitir invalidación/recuperación dirigida. No ampliar recuperación al rechazo explícito de un J-PAKE nuevo ni a pruebas inválidas. Añadir regresión de helper con token correcto y status de rechazo.
