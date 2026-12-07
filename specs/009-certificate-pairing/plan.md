# Plan

Mantener Kotlin, corrutinas, Bouncy Castle y dependencias actuales. Fuentes públicas
fijadas: Juggluco d8233ce3fe18ae57031a670c0c23677426733830, DexGattCallback.java
(askcertificate, sendcertthread, authenticate, certs) y ecJPake.cpp (getchallenge).
Flujo adaptado con límites y sin sus bucles indefinidos ni volcados de material.

Extraer certificados públicos DER y licencia GPLv3 como recursos reproducibles.
Importar el scalar compartido solo bajo la excepción autorizada en `exception.md`,
sin imprimirlo; `G7CertificateIdentity.reference` valida su correspondencia antes
de usarlo. G7CertificateAuthenticator recibe PrivateKey externa,
valida su correspondencia con el certificado cliente y firma SHA256/ECDSA P256
en formato r||s; tests con claves generadas. Verifica firma remota usando el DER
recibido y nonce fresco. Validar coherencia entre certificados recibidos, sin inventar
una raíz PKI que no está provisionada. Conservar J-PAKE y prueba AES como prerrequisitos.

Inbox: ventana dúplex exclusiva de certificados y recepción por un propietario;
cancelar/join lector de aceptación antes del intercambio. Comandos 0B índice y
longitud LE, metadata y cert remoto antes de cert local; comando 0C y nonce, firma
remota crypto y reto auth; firmar reto, enviar firma y 0D/00/02; esperar listo remoto.
Restaurar recepción de aceptación y pedir bonding solo después de ese listo.

Puertas constitucionales: evolución incremental, estados explícitos, sin material
personal/logs sensibles, pruebas proporcionales y limpieza limitada. El firmante de
producción usa el recurso compartido autorizado; no se marca interoperabilidad.

Diagnóstico tras prueba física: el registro muestra UNSUPPORTED_REMOTE_STATUS en
CONFIRMING, antes de certificados. Añadir metadatos tipados antes del parser;
authStatus y bondStatus solo se extraen de 05 con longitud 3, sin volcar bytes
desconocidos ni modificar las reglas de aceptación. Probar estados fuera de dominio,
opcode desconocido y BondReady no admitido; generar APK de diagnóstico.

La captura siguiente identifica 05/02/02. En Juggluco, sendcertthread pone
newcertificates=true al pasar de la tercera ronda a RequestAuth; ChallengeReply
dirige el caso no aceptado directamente al intercambio de certificados. Adaptar
auth=2/bond=2 mediante un recibo CertificateCompletion ligado por identidad a
ResponseCompletion. RemoteAcceptance conserva ese recibo; confirm verifica su
vinculación antes de permitir la rama auth=2 con Bonded. Nunca basta un booleano
de estado remoto ni Bonded previo para saltarse certificados. Regresiones para
recibo ausente/ajeno y fallo de firma en auth=2.

La prueba física entra en CERTIFICATES pero entrega Crypto antes de metadata.
Reemplazar el orden auth-primero por ensamblado DER acotado: longitud definida
canónica leída incrementalmente, metadata opcional antes/durante los fragmentos
y concordancia de tamaños. Rechazar longitudes indefinidas/no mínimas, exceso,
metadata duplicada/incorrecta y DER inválido. Mantener plazo por certificado y
verificaciones de cadena/firma. Añadir evidencias cerradas para distinguir errores
de longitud, metadata y codificación sin imprimir bytes.

La siguiente captura completa certificados/cadena y verifica la firma del sensor,
pero responde al cierre 0D/00/02 con opcode 0D y longitud 9. Juggluco avanza a
GetData y envía 06/19 sin interpretar ese payload. Admitir estrictamente esa
forma como transición de fase, sin asignar significado a su cola opaca. Para
crear CertificateCompletion exigir además uno de los BondReady ya reconocidos
tras 06/19. Se mantienen plazo absoluto, firma válida y Bonded Android final.
Probar ausencia/forma incorrecta de BondReady, ack mal formado y privacidad de cola.

El propietario informa que WearG7 reaparece sobre la pantalla Bluetooth. El log
aportado no alcanza el diálogo; la causa visual no está demostrada. Sí se observa
en código que Activity.onStop llama a stop, cancela GATT y puede cerrar el diálogo.
Añadir consulta de ventana de sistema en SessionAttempt/G7StateMachine (autenticación
viva, estado AuthenticationProgress y fase CertificateChallenge/Bonding o Bonding
Android observado). MainViewModel separa onHostStarted/onHostStopped de stop forzado:
retiene solo esa ventana, observa su fin y deja 1 s para volver antes de cancelar
si sigue oculto. El watchdog original sigue activo, sin renovar deadlines ni
relanzar Activity. isFinishing y onCleared cancelan siempre. Trazar Activity
start/resume/pause/stop y SYSTEM_UI_HANDOFF con enums, sin datos del dispositivo.
Pruebas de retorno, Home fuera de ventana, fin oculto, cancelación, limpieza y timeout.

## Precarga y medida

Preparar la identidad mediante SessionPreparation dentro del presupuesto del
intento. Si falla la carga, comunicar el fallo si se requieren certificados.
Usar la marca monotónica de recepción GATT para el campo durationMs del evento
de inicio de escritura. La medida termina antes de invocar el transporte.
Comprobar orden y duración en JVM y comprobar el corte en reloj y sensor.
