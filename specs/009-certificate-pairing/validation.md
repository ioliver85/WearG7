# Validación y límites

## Implementado

- Dos certificados públicos de Juggluco importados desde la revisión fijada en `provenance.json`, con licencia y atribución.
- Firmante P-256 inyectable: desafío de 16 bytes, SHA-256/ECDSA y salida fija de 64 bytes `r || s`.
- Verificación de correspondencia entre clave privada proporcionada y clave pública, sin escribirlas en logs. El proveedor de referencia carga el scalar compartido autorizado en `exception.md`.
- Lectura DER acotada, sin bytes sobrantes; verificación de posesión separada de la confianza PKI.
- Cuatro pruebas criptográficas con claves generadas durante la ejecución, una de carga del proveedor de referencia y tres de intercambio completo/fallos/cancelación. El transporte simulado usa la identidad de referencia como par; no constituye un oráculo independiente del sensor real.
- Ruta `auth=1,bond=2` integrada tras pruebas J-PAKE/AES: dos intercambios DER, desafío/firma y confirmación explícita antes de solicitar vínculo. Se conserva la exigencia final de Android Bonded.
- Trazas de fases CERTIFICATES y CERTIFICATE_CHALLENGE, canal, opcode y longitud; sin bytes de certificados, firmas o desafíos.

## Pendiente

La importación inicial del scalar fue rechazada automáticamente. Tras la autorización expresa de `exception.md`, se repitió la misma importación con revisión y fue admitida. Ambas APK incluyen ese recurso compartido, extraíble como se autorizó.

La firma remota del nonce, el orden de la cadena y los formatos exactos del desafío/confirmación siguen requiriendo validación en reloj/sensor reales. No se puede afirmar autenticación completa ni recepción de glucosa. El código de Juggluco no valida todos esos campos; WearG7 exige cadena internamente coherente y firma remota válida, con fallo explícito si el sensor usa otro formato. La confirmación admite 0D/00, 0D/00/02 y los tres patrones BondReady existentes; no admite cualquier mensaje como éxito.

Referencias fijadas: [DexGattCallback.java](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/dex/java/tk/glucodata/DexGattCallback.java), [ecJPake.cpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/ecJPake.cpp). El ejemplo nativo de desafío usa opcode 0C, estado 00 y 16 bytes; getchallenge calcula SHA256 de esos 16 bytes y devuelve r||s.

## Regresión corregida

La primera suite completa detectó una aserción que contaba cualquier paquete cuyo primer byte era `04` como respuesta de autenticación. Un fragmento criptográfico puede empezar por ese valor. La aserción ahora exige también el canal Authentication, conservando la comprobación de que no se envía la respuesta sin evidencia de escritura completada.

## Ejecución del 2026-11-03

Ejecución final de `gradlew.bat -Pandroid.onlyEnableUnitTestForTheTestedBuildType=false :app:testDebugUnitTest :app:testReleaseUnitTest :app:assembleDebug :app:assembleRelease`: BUILD SUCCESSFUL; 301 pruebas debug y 296 release, cero fallos; lint vital release correcto. Comprobada la presencia y longitud de ambos certificados y del scalar autorizado de 32 bytes, además de licencia, NOTICE y ambos manifiestos de procedencia en ambas APK, sin imprimir los bytes.

El plazo del vínculo tras certificados usa el tiempo restante del intento, evitando que la ventana de confirmación previa lo corte; no amplía el límite absoluto de 120 segundos. Las pruebas de intercambio usan reloj real, coherente con el ejecutor criptográfico externo, y un transporte nuevo por intento.

T008 sigue pendiente: prueba de primer vínculo y primera lectura en reloj/sensor físicos. `adb devices -l` no mostró dispositivos conectados. Procedimiento: `quickstart.md`. No se ha instalado ni probado la APK en el reloj en esta ejecución.

## Registro físico posterior y diagnóstico de confirmación

El registro aportado posteriormente por el propietario muestra conexión y servicios
correctos, las tres rondas J-PAKE completas y VERIFYING completada. En CONFIRMING
se rechaza UNSUPPORTED_REMOTE_STATUS, antes de CERTIFICATES. No permite determinar
si se trata de un opcode desconocido, un patrón BondReady no admitido o campos
de estado fuera de dominio, porque la traza anterior no incluía esos metadatos.
Se cierra la conexión de forma controlada; el fragmento no contiene un crash del proceso.

T009 añade AUTH_CONTROL antes del parser en CONFIRMING con opcode, longitud,
canal esperado/recibido y authStatus/bondStatus únicamente para opcode 05 de tres
bytes. Los campos son enteros acotados a 0..255; no se vuelcan bytes desconocidos.
Las pruebas reproducen las tres clases de respuesta no admitida y comprueban que
el rechazo sigue vigente y no se entra en certificados. No cambia la aceptación
del protocolo; es necesaria una nueva captura para resolver la respuesta concreta.

Verificación de T009: `gradlew.bat :app:testDebugUnitTest :app:assembleDebug`,
BUILD SUCCESSFUL, 302 pruebas sin fallos y APK debug actualizada. La regresión que
contaba tres controles desconocidos ahora filtra también UNKNOWN para no contar
la nueva observación de estado de confirmación. No se repitieron release ni la
prueba física en esta modificación de diagnóstico.

## Estado 05/02/02 observado posteriormente

La nueva captura del propietario identifica opcode 05, longitud 3, authStatus=2
y bondStatus=2. El rechazo era local: el dominio de autenticación estaba limitado
a 0..1 y la ruta de certificados solo comprobaba auth=1. La conexión, J-PAKE y
la verificación AES se completan antes de ese rechazo; no hay todavía intercambio
de certificados físico ni lectura acreditados.

Contraste con la revisión fijada de Juggluco: sendcertthread establece
newcertificates=true al pasar de Round3 a RequestAuth. En ChallengeReply,
`!newcertificates && auth != 1` fuerza reset, pero tras las rondas nuevas el caso
observado continúa por askcertificate(SendCertificate1). WearG7 admite exactamente
auth=2/bond=2 como ruta de certificados, incluso con Android previamente Bonded.
No extiende esa interpretación a otros estados auth=2.

El resultado final exige CertificateCompletion del intercambio firmado, ligado
por identidad al mismo ResponseCompletion y RemoteKeyProof del intento, además
de Android Bonded. Se prueba el intercambio con auth=1 y auth=2, firma inválida
con auth=2, vínculo previo sin saltarse certificados, firmante ausente, recibo
ausente/ajeno y estados Android no vinculados. Permanece pendiente la ejecución
física de esta ruta y de los formatos remotos restantes.

Verificación T010: `gradlew.bat :app:testDebugUnitTest :app:assembleDebug` correcto,
305 pruebas debug sin fallos. También `gradlew.bat
-Pandroid.onlyEnableUnitTestForTheTestedBuildType=false :app:testReleaseUnitTest
:app:assembleRelease` correcto, 300 pruebas release sin fallos y lint vital correcto.
Ambas APK actualizadas; no se ha probado esta corrección en el reloj desde el entorno.

## Orden de recepción de certificados en captura posterior

La siguiente captura alcanza CERTIFICATES con auth=1/bond=2. El primer mensaje
observado allí es CryptoData de 20 bytes y el código lo rechazaba porque esperaba
metadata Authentication antes de cualquier fragmento. La captura demuestra ese
orden inicial; no permite afirmar aún si después habría llegado metadata ni que
el contenido forme un certificado válido.

T011 elimina la obligación de metadata previa. Se ensambla una SEQUENCE DER de
longitud definida y mínima, hasta 4096 bytes, validando la codificación X.509 al
completarla. La metadata del índice actual es opcional antes/durante los datos;
si aparece, es única y su longitud debe coincidir con DER. Se conservan timeout,
control de exceso, cadena y firma del desafío, sin aceptar un mero fragmento como
certificado verificado. Evidencias: CertificateLength, CertificateMetadata y
CertificateEncoding. Cabeceras tardías fuera del intercambio correspondiente se
siguen rechazando, en vez de ignorarlas sin validación.

Regresiones: intercambio completo con Crypto antes de metadata y sin metadata,
tamaño anunciado distinto del DER y lectura incremental de cabeceras DER
incompletas, indefinidas, no mínimas o superiores al límite.

Verificación T011: `gradlew.bat :app:testDebugUnitTest :app:assembleDebug`,
BUILD SUCCESSFUL; 308 pruebas debug sin fallos. Se corrigió un valor esperado del
test DER (3 bytes de cabecera + 255 de contenido = 258), sin cambiar el parser.
APK debug actualizada. Release y ejecución física de T011 no se han repetido;
T008 sigue pendiente.

## Cierre del desafío observado en la siguiente captura

La captura posterior completa CERTIFICATES y alcanza CERTIFICATE_CHALLENGE.
Se reciben 64 bytes por CryptoData, un reto Authentication 0C de 18 bytes y,
después de la respuesta firmada y 0D/00/02, un mensaje Authentication 0D de nueve
bytes. El código anterior rechazaba su longitud. Haber llegado a esa lectura
implica que pasaron DER/cadena y la verificación local de la firma del sensor;
no demuestra aún aceptación de nuestra identidad por el sensor ni vínculo.

En la revisión fijada de Juggluco, SendKeyChallengeOut pasa a GetData y escribe
06/19 sin interpretar el payload recibido. T012 reconoce únicamente opcode 0D
con longitud 9 en esta fase como aviso opaco, sin extraer ni registrar su cola.
Su significado interno no está establecido por la captura. Tras ese aviso (o
los ack 0D cortos ya admitidos), WearG7 envía 06/19 y exige un BondReady de los
tres patrones existentes antes del recibo CertificateCompletion. Android Bonded
sigue siendo necesario para la confirmación final. Una forma no reconocida
falla con CertificateReady; ausencia de confirmación agota el plazo.

Pruebas nuevas: ack 0D de nueve bytes no publica antes de Bonded; su cola sintética
no aparece en logs; BondReady desconocido o ausente no inicia vínculo; opcode o
longitud de cierre incorrectos no envían 06/19. El transporte simulado anterior
ahora responde explícitamente a 06/19 para comprobar la nueva puerta.

Verificación T012: `gradlew.bat :app:testDebugUnitTest :app:assembleDebug`,
BUILD SUCCESSFUL, 311 pruebas debug sin fallos y APK debug actualizada. Release
y ejecución física no se han repetido en esta modificación. T008 continúa abierta.

## Pantalla Android de vinculación y ciclo de vida

El propietario informa que WearG7 reaparece y no permite pulsar OK en el diálogo
Bluetooth. El archivo aportado en esta ocasión termina en SERVICES, antes del
diálogo, por lo que no demuestra la secuencia causal. En código sí se encontró
un problema: MainActivity.onStop siempre llamaba a MainViewModel.stop, que cancela
el intento/cierra GATT; ObservedBondController.close también cancela una petición
de vínculo propia pendiente. Una pantalla del sistema que cubra la Activity
puede así desencadenar la retirada de la vinculación.

T013 separa ocultación temporal y stop forzado. SessionAttempt permite retener
solo AuthenticationProgress vivo en CertificateChallenge/Bonding, o con Bonding
Android ya observado. MainViewModel mantiene el intento durante esa ventana sin
renovar el watchdog. onHostStarted cancela el cierre diferido y reutiliza el
mismo intento; si la ventana termina y continúa oculto, tras 1 segundo se aplica
el stop normal. isFinishing, cancelación explícita y onCleared siguen cerrando.
El comportamiento fuera de la ventana de vinculación se conserva.

Trazas nuevas: ACTIVITY_START, ACTIVITY_RESUME, ACTIVITY_PAUSE, ACTIVITY_STOP y
SYSTEM_UI_HANDOFF en LIFECYCLE; PENDING indica retención, COMPLETED retorno y
CANCELLED fin oculto. No se registran identificadores ni datos de emparejamiento.

Seis pruebas específicas pasan: ocultar/volver en el mismo intento, gracia al
regresar después del vínculo, cierre si sigue oculto, stop inmediato fuera de
ventana, cancelación/destrucción durante diálogo y plazo absoluto sin extensión.
Son pruebas de ViewModel/sesión; no validan el foco de ventanas de Wear OS.

Referencias Android: [ciclo de vida de Activity](https://developer.android.com/guide/components/activities/activity-lifecycle)
y [createBond](https://developer.android.com/reference/android/bluetooth/BluetoothDevice#createBond()).
La confirmación visual de poder pulsar OK en el reloj sigue pendiente.

Verificación T013: `gradlew.bat -Pandroid.onlyEnableUnitTestForTheTestedBuildType=false
:app:testDebugUnitTest :app:testReleaseUnitTest :app:assembleDebug :app:assembleRelease`,
BUILD SUCCESSFUL. 317 pruebas debug y 312 release sin fallos; lint vital release
correcto y ambas APK generadas. No se ejecutó prueba visual del diálogo en reloj.
