# Guía de validación prevista

Esta guía describe el diagnóstico implementado y sus comprobaciones. La evidencia
automatizada y la validación física se distinguen en el registro de ejecución al final.
Contrato: [contracts/logcat-events.md](contracts/logcat-events.md).
Modelo: [data-model.md](data-model.md).

## Requisitos y preparación

PowerShell desde la raíz del repositorio, JDK compatible con el proyecto, SDK Android
y reloj autorizado para ADB. Usar fixtures sintéticos en pruebas; no añadir capturas
personales al repositorio. Comprobar `adb devices -l`; seleccionar el serial correcto
con `adb -s SERIAL` en cada comando si existe más de un dispositivo.

```powershell
Set-Location 'D:\src\WearG7'
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat '-Pandroid.onlyEnableUnitTestForTheTestedBuildType=false' :app:testDebugUnitTest :app:testReleaseUnitTest :app:assembleDebug :app:assembleRelease
```

La ruta de JDK es la instalación local observada; ajustarla si cambia. El argumento
Gradle habilita también las pruebas JVM release para esta ejecución, conservando la
configuración del proyecto. El test del observador exclusivo debug se sitúa en
`app/src/testDebug/java/com/example/wearg7/FirstGlucoseEvidenceObserverTest.kt`.
No instalar
una APK release no firmada ni reemplazar datos de aplicación para esta comprobación.

## Verificación automatizada al implementar

| Caso con dobles/reloj falso | Evidencia esperada | Criterios |
| --- | --- | --- |
| Recorrido con todas las fases alcanzables | Fases iniciadas/finalizadas y terminal único | SC-001 |
| Rechazo de cada prerrequisito y almacenamiento | Causa sin intento Bluetooth | SC-002 |
| Búsqueda 90 s, repeticiones y cierre en tick | Heartbeat y deduplicación; nada activo tras cierre | SC-003 |
| Desconexión, cancelación y timeout en distintas fases | Causas distintas, limpieza sin doble terminal | SC-002/006 |
| Dos recorridos y ciclo de recuperación | Parentesco correcto y espera distinta de búsqueda | SC-004 |
| Publicación termina después de cancelación | Operación original resuelta sin reabrir recorrido | SC-004/006 |
| Callbacks tardíos y fallo de cierre | Descartes acotados y resultado de liberación | SC-002/006 |
| Sentinelas sensibles y excepciones sintéticas | Ningún valor prohibido serializado | SC-005 |
| Sink que lanza excepción y modo no-op | Mismos resultados, sin emisión deshabilitada | SC-005/006 |

Revisar llamadas Log/G7Logger, allowlist y construcción debug/release. Los stubs JVM
no prueban salida Android; verificar el wiring de BuildConfig por variante y captura
de la versión de distribución cuando exista APK firmada disponible, sin alterar datos.

## Captura en el reloj

Instalar solo la APK debug autorizada en el dispositivo seleccionado:

```powershell
adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
adb -s SERIAL logcat -v threadtime -s WearG7:D '*:S'
```

También puede usarse Android Studio con `tag:WearG7` y nivel Debug o superior.
Iniciar captura antes de pulsar conectar. Detener con Ctrl+C. No hace falta vaciar
el buffer de otros procesos. La instalación no valida interoperabilidad.

1. Mantener búsqueda sin candidato durante 90 segundos: observar SCAN_START y
   señales cada 30 s ±5 s en condiciones normales. Cancelar y comprobar cierre,
   ATTEMPT_END/JOURNEY_END y ausencia de actividad del intento cerrado.
2. Provocar un rechazo de prerrequisitos mediante controles normales del reloj:
   observar causa, sin inicio de escaneo. Restaurar la condición al terminar.
3. Con sensor disponible, observar solo fases realmente alcanzadas: conexión,
   servicios, rondas, aceptación, publicación y primera lectura. Si falla, identificar
   la última fase y causa; no declarar completadas las posteriores.
4. Si ocurre desconexión recuperable, comprobar RECOVERY_WAIT y numeración; no
   forzar otro sensor ni alterar credenciales para fabricar este caso.
5. Repetir un inicio y distinguir el nuevo recorrido. Revisar visualmente que no
   aparezcan nombres, direcciones, PIN, paquetes o información de glucosa.

Fallos de almacenamiento, callbacks tardíos y estados no alcanzables con seguridad
se prueban con dobles. No corromper almacenamiento del reloj para generar evidencia.

## Registro de evidencia y pendientes

Registrar para cada caso: fecha, variante, versiones de app/reloj, escenario,
resultado esperado/observado y procedencia (JVM, emulador o dispositivo físico).
No registrar ID o datos del sensor. Distinguir bloqueo del entorno de fallo funcional.

Estado al planificar: revisión documental realizada; nuevas pruebas de diagnóstico,
ensamblados para esta funcionalidad y captura física pendientes. Las 258 pruebas y
APK del cambio previo de trazas parciales no validan este contrato ampliado.
Una matriz con casos pendientes no equivale a interoperabilidad demostrada.

## Registro de ejecución — 2026-11-03

Base observada antes de implementar: G7Logger de texto libre; trazas parciales de
scanner/SessionAttempt y algunas rondas, sin correlación completa ni cobertura de
publicación tardía. Se han normalizado esas llamadas a eventos tipados bajo WearG7.
No se añade dependencia ni cambia Gradle, selección, protocolo, plazos o política
de recuperación. La sobrecarga diagnóstica de scanner se activa por interfaz explícita
para preservar overrides existentes y delegación Kotlin de los dobles de prueba.

Evidencia nueva: DiagnosticModelTest, DiagnosticScanTest, DiagnosticJourneyTest,
DiagnosticPhaseCoverageTest, DiagnosticPrivacyTest, DiagnosticVariantTest,
DiagnosticPlatformTest, DiagnosticRecoveryTest y el caso nuevo de StoragePublicationGateTest.
Cubren orden concurrente, actividad preparada antes de cierre, deduplicación acotada,
rechazos iniciales, dos recorridos, rondas reales con vectores sintéticos, primera
lectura, callbacks ambiguos, cierre fallido, recuperación y confirmación tras cancelar.
Se conservan los fixtures y pruebas anteriores de selección, tiempos y publicación.

ADB no detecta dispositivos autorizados. T037 permanece pendiente: no hay captura
física de 90 segundos, autenticación real, recepción real ni prueba física de release.
La APK release se ensambla sin instalarla ni sustituir credenciales de firma.
No se guardan capturas personales ni material de sensor en esta evidencia.

Revisión constitucional: evolución incremental; resultados de fase y lectura separados;
payload tipado sin datos personales y barrera release; evidencia por variante y pendientes
físicos declarados; heartbeat hijo del escaneo y limpieza acotada, sin cambios visuales.
La búsqueda global de llamadas Log/G7Logger en main deja únicamente el adaptador de
salida Android con barrera BuildConfig.DEBUG; no quedan llamadas de texto libre.

Resultado final: **281 pruebas debug y 276 release**, cero fallos y cero errores.
Ambas variantes pasan su comprobación BuildConfig y el modo no-op. La diferencia
de cinco pruebas corresponde al observador exclusivo debug trasladado a testDebug;
Git confirma contenido idéntico al archivo anterior. Ensamblados debug y release
completados, incluido lintVitalRelease, con BUILD SUCCESSFUL (55 s en la última ejecución).
Artefactos: `app/build/outputs/apk/debug/app-debug.apk` y
`app/build/outputs/apk/release/app-release-unsigned.apk`.

Durante la ejecución se corrigió una regresión de delegación de sobrecargas de
scanner detectada por tres pruebas antiguas; las pruebas originales pasan sin
modificar sus expectativas. La compilación inicial de DiagnosticModelTest falló
por ausencia de la API antes de implementarla. La primera ejecución de release
requirió habilitar sus tareas JVM y separar la prueba exclusiva debug; también hubo
un fallo interno transitorio de lint, ausente en las ejecuciones finales.

Las ampliaciones de carreras se concentran en DiagnosticPlatformTest y la observación
de bonding en G7BondManager.kt (ObservedBondController), propietarios reales de la
implementación actual. No fue necesario modificar la interfaz BondController ni
AndroidBondPlatform para observar solicitud, resultado y liberación.

Estado: **37 de 38 tareas completadas**; T037 sigue abierta por falta de dispositivo
autorizado. SC-001 a SC-006 tienen evidencia automatizada y revisión del contrato;
su demostración física, incluida la ausencia de trazas en release instalada, sigue
pendiente. No se afirma interoperabilidad con un sensor real.

## Ampliación de evidencia de autenticación — 2026-11-03

T039–T042 completadas. AUTH_FAILURE añade evidence, expectedChannel y receivedChannel
tipados, con NONE para ventana cerrada y UNKNOWN para canal no reconocido. Se emite
fuera del cerrojo del inbox, antes de limpiar, relanzando el mismo ConnectionFailure.
No se guardan paquetes, UUID, PIN o claves. Los canales sin snapshot se omiten.

AuthenticationFailureDiagnosticTest comprueba canal erróneo/conocido y desconocido,
ventana cerrada, exceso de ronda, cola llena y evidencia sin canales; la traza no
incluye UUID/payload y solo se emite una vez por inbox. La compilación inicial
de las nuevas pruebas falló por ausencia de la API, antes de implementarla.
Resultado final: **284 pruebas debug y 279 release**, cero fallos/errores; ambos
ensamblados y lintVitalRelease correctos (BUILD SUCCESSFUL, 1 min 11 s).

Instalar de nuevo `app/build/outputs/apk/debug/app-debug.apk` y capturar con el filtro
`tag:WearG7`; buscar `event=AUTH_FAILURE` inmediatamente antes de PHASE_END fallido.
El diagnóstico del fallo físico concreto sigue pendiente de esa nueva captura.

## Separación de controles durante rondas — 2026-11-03

T043–T047 completas. RoundControlPolicy clasifica respuestas de AUTHENTICATION solo
cuando la ventana CRYPTO_DATA de una ronda está abierta. Un anuncio ROUND_INFO
estrictamente válido se consume como control auxiliar sin entrar al ensamblador,
sin adelantar autenticación y sin reiniciar plazos. Los demás mensajes se rechazan
con causa explícita. Véase round-control.md para evidencia pública e hipótesis.

RoundControlTest añade cinco pruebas: validación estricta y duplicados por ronda;
intercalado con fragmentos; control fuera de ventana; timeout sin crypto pese a
control válido; y motor real con vectores sintéticos y controles síncronos antes
de las tres rondas hasta aceptación simulada. La primera compilación de estas
pruebas falló por ausencia de las APIs, antes de implementar la corrección.

La suite detectó además un fallo de limpieza en AuthenticationLifecycleTest: se
restauraba Dispatchers.Main antes de terminar los jobs de ViewModel. La limpieza
ahora cancela y espera esos jobs y el scope de proceso antes de resetMain, sin
cambiar código de producción ni expectativas del escenario.

Verificación final con el comando de ambas variantes de esta guía:
**289 pruebas debug y 284 release**, cero fallos/errores; assembleDebug y
assembleRelease correctos, incluido lintVitalRelease. BUILD SUCCESSFUL en 47 s.
git diff --check correcto. APK actualizada en app/build/outputs/apk/debug/app-debug.apk.

Tras instalarla, mantener `tag:WearG7` y buscar AUTH_CONTROL antes de AUTH_FAILURE.
Ejemplo posible (sintético): controlType=ROUND_INFO opcode=11 messageLength=7 status=0.
Si es UNKNOWN se omite opcode por privacidad; no se vuelca el paquete. Un rechazo
con controlType=AUTH_STATUS/BOND_READY/CHALLENGE conserva separación de fases y no
autoriza bonding o persistencia prematuros. La prueba física y la identidad del
mensaje concreto del sensor siguen pendientes; no se promete interoperabilidad.

## UNKNOWN corto pendiente — 2026-11-03

T048–T052 completadas. Referencia y decisión de reutilización en unknown-round-control.md.
Se ha releído el callback y la licencia de Juggluco; no se ha incorporado código,
material de firma o dependencias suyas. La política Kotlin original difiere un
solo UNKNOWN de exactamente 3 bytes por ronda y registra su primer byte unsigned
como opcode. No publica los otros dos bytes ni los interpreta como estado conocido.
Controles conocidos inválidos o prematuros mantienen el rechazo; los demás UNKNOWN
siguen fallando. La primera observación queda PENDING, sin avance, ampliación del
plazo ni persistencia. Una segunda observación desconocida falla explícitamente.

Cuatro pruebas nuevas cubren límites por ronda y formato, separación de la cola
crypto, timeout sin crypto y motor con controles intercalados. La integración
con vectores válidos alcanza aceptación simulada, pero un proof corrupto sigue
fallando con InvalidProof. La compilación previa de las pruebas detectó la ausencia
de deferred antes de implementarlo. No se vuelcan paquetes ni UUID personales.

Verificación final: 293 pruebas debug y 288 release, sin fallos ni errores;
assembleDebug, assembleRelease y lintVitalRelease correctos. BUILD SUCCESSFUL
(1 min 4 s). Comando de ambas variantes descrito al principio de esta guía.
APK actualizada: app/build/outputs/apk/debug/app-debug.apk.

Repetir en el reloj y buscar AUTH_CONTROL con controlType=UNKNOWN, outcome=PENDING,
opcode en decimal y messageLength=3. Si llega crypto válido podrá avanzar; si no,
terminará por el timeout existente. La identidad del mensaje y la corrección física
del emparejamiento no quedan demostradas por las pruebas sintéticas. Las capturas
previas aportan evidencia física parcial (búsqueda, GATT, servicios y rechazo en ronda 1),
no aceptación remota ni glucosa validada. T037 sigue abierta.
