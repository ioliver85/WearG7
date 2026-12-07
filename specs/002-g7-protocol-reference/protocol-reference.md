# Referencia observada del recorrido G7

Fecha: 2026-10-29. Revisión externa fijada en [sources.md](sources.md). Nivel de todas las observaciones de este documento: **código observado**. Los impactos y recomendaciones son inferencias, no pruebas ejecutadas. No es una especificación oficial Dexcom ni una certificación del sensor. Los datos de formato son estructura del protocolo, no capturas personales.

## EL-01 — Descubrimiento

Etapa: descubrimiento. Propósito: localizar un candidato para un sensor ya configurado en Juggluco. Precondición: permisos/Bluetooth y callback configurado. Entrada: anuncios BLE. SRC-05 Scanner21 crea filtros por getService; SRC-01 getService devuelve servicio `0000febc-0000-1000-8000-00805f9b34fb`. getCallback intenta dirección conocida y luego matchDeviceName; este delega a dexCandidate (SRC-03), que contrasta nombre conocido o prefijos admitidos y sensores conocidos. No autentica por el simple nombre ni demuestra que el primer anuncio corresponda al PIN.

Salida: setDevice y connectToActiveDevice; detiene búsqueda cuando los callbacks tienen dispositivo. Entradas no admitidas: nombre nulo o candidato descartado. SRC-05 registra fallos de scan y contempla relanzamiento; scantimeout=390000 ms y scaninterval=60000 ms son constantes del código, no requisitos para WearG7. Confirmación de identidad y ventanas reales: [UNC-01](uncertainties.md#unc-01).

Fuentes: [SRC-05](sources.md#src-05), [SRC-01](sources.md#src-01), [SRC-03](sources.md#src-03), especialmente dexCandidate 603–711.

## EL-02 — Servicio y características

Etapa: conexión. Propósito: descubrir canales. Precondición: GATT conectado. Entrada: servicios descubiertos. UUID principal `f8083532-849e-531c-c594-30f1f86a4ea5`; características con la misma terminación: control `f8083534`, autenticación `f8083535`, backfill `f8083536`, criptografía `f8083538`. Las formas abreviadas anteriores representan el primer bloque completo del UUID, no servicios BLE cortos de 16 bits.

Salida: cuatro características encontradas. Si falta servicio/característica, discover devuelve false y se desconecta. La presencia de backfill es una condición observada de descubrimiento, no autorización para implementar historial. Fuente: [SRC-01](sources.md#src-01), discover 308–360.

## EL-03 — Ciclo de conexión

Etapa: conexión. Precondición: candidato seleccionado. Entrada/salida: Android connectGatt TRANSPORT_LE y callbacks. SuperGattCallback administra conexión, generaciones, desconexión y cierre; DexGattCallback espera bonding en curso o inicia discoverServices cuando el estado permite continuar. Un fallo de descubrimiento conduce a disconnect. Cierre de DexGattCallback restablece fases/suscripciones y llama a super.close.

No se deduce un único timeout total de autenticación del conjunto inspeccionado: tryer realiza intento inicial más hasta 16 reintentos separados por 20 ms mientras connected; sendcertthread transmite fragmentos con pausas de 40 ms y puede repetir un fragmento fallido mientras conectado. Estos bucles no son un diseño de recuperación a copiar. El callback base añade gestión de reconexión/generación y un fallback si falta callback de desconexión; el funcionamiento físico sigue en UNC-01.

Fuentes: [SRC-04](sources.md#src-04), reconnect/close/connectDevice, [SRC-01](sources.md#src-01) 182–307, 370–417, 621–632, 953–971. Falta de garantías para entradas y tiempos: [UNC-06](uncertainties.md#unc-06).

## EL-04 — Suscripción y orden

Etapa: conexión. Precondición: EL-02 correcto. Primero habilita notificaciones en criptografía; al confirmar escritura CCCD habilita indicaciones en autenticación. Luego inicia ronda 1 o requestAuth si bonded y isAuthenticated. SuperGattCallback comprueba descriptor existente, longitud mínima de valor CCCD y éxito de activación local/escritura; separa APIs antes/después de Android 33.

CCCD es el descriptor estándar `00002902-0000-1000-8000-00805f9b34fb`: notificaciones usan ENABLE_NOTIFICATION_VALUE y autenticación ENABLE_INDICATION_VALUE. Fallo de descriptor puede reintentar la misma escritura desde onDescriptorWrite. Escribirlo correctamente no demuestra autenticación.

Fuentes: [SRC-01](sources.md#src-01) 99–153 y 322–360; [SRC-04](sources.md#src-04) 754–817.

## EL-05 — Rondas y paquetes J-PAKE

Etapa: J-PAKE. Precondición: canales de autenticación/criptografía habilitados, sin atajo de credenciales válido. Las órdenes en autenticación son `0A 00`, `0A 01`, `0A 02`. En cada ronda se recibe un paquete por criptografía; tras las dos primeras se envía el paquete local y se pide la siguiente; tras la tercera se calcula y envía la ronda local y continúa requestAuth.

Formato nominal: 160 bytes = punto público X/Y (64) + punto de prueba X/Y (64) + escalar (32), valores grandes en big endian. Envío: fragmentos de hasta 20 bytes por criptografía, WRITE_TYPE_NO_RESPONSE; comandos por autenticación WRITE_TYPE_DEFAULT. getcert acumula fragmentos y actúa al alcanzar 160. Su arraycopy no comprueba previamente todos los excesos y no valida todos los tamaños; no se adopta esa debilidad como contrato deseado.

SRC-02 serializa con BN_bn2bin de longitud mínima; en ciertos bordes no preserva los anchos nominales. No se afirma equivalencia con padding fijo: [UNC-03](uncertainties.md#unc-03).

Fuentes: [SRC-01](sources.md#src-01) 370–417, 655–695 y 908–921; [SRC-02](sources.md#src-02) tobytes/PCert.byteify y mkround12; [SRC-07](sources.md#src-07).

## EL-06 — Pruebas de conocimiento y hash

Etapa: J-PAKE. Precondición: puntos/parámetros de las rondas. Curva prime256v1/P-256. Para el desafío del proof, SRC-02 concatena tres puntos no comprimidos de 65 bytes y un identificador de parte, cada uno precedido por longitud de 4 bytes big endian; aplica SHA-256 y módulo del orden. Identificador local client; el identificador remoto es una constante distinta en a_bytes/b_bytes. La respuesta usa el nonce menos escalar privado por desafío, módulo del orden.

Recepción: dexPutPubKey exige paquete de 160 bytes e índice 0–2; calcula validate12 o validate3. Sin embargo validateZeroKnowledgeProof compara EC_POINT_cmp con 1, mientras SRC-11 documenta igualdad=0, y Java getcert ignora el retorno de dexPutPubKey. Esto es una contradicción observada: no permite describir la verificación de Juggluco como correcta o efectivamente impuesta. Resultado de sensor no probado: [UNC-02](uncertainties.md#unc-02).

Fuentes: [SRC-02](sources.md#src-02) 255–355, 551–583; [SRC-03](sources.md#src-03) 429–461; [SRC-01](sources.md#src-01) 655–674; [SRC-11](sources.md#src-11) 717–725.

## EL-07 — PIN, tercera ronda y clave

Etapa: J-PAKE. Precondición: dos claves locales y paquetes remotos. El PIN se toma como cuatro bytes desde getDexPin y se convierte a entero positivo en big endian. No se reproduce ningún PIN real. El punto base de la tercera ronda suma el primer punto público local y los dos primeros remotos. Se multiplica por el segundo escalar privado local y el secreto derivado del PIN, módulo del orden. makeRound3Cert usa un nonce fijo también presente en WearG7: su existencia está comprobada, su necesidad no ([UNC-07](uncertainties.md#unc-07)).

Derivación: restar al punto de ronda 3 remoto el segundo punto remoto multiplicado por escalar local×PIN, y multiplicar el resultado por el escalar local. SHA-256 de coordenada X; dexPutPubKey copia los primeros 16 bytes a sharedKey si la validación nativa lo permite. BN_bn2bin sobre un buffer de 32 ceros introduce una diferencia frente a padding izquierdo fijo si X empieza con ceros. Fuentes/formatos no resueltos: UNC-03. Derivar/guardar clave no acredita aceptación remota.

Fuentes: [SRC-02](sources.md#src-02) 437–548 y 813; [SRC-03](sources.md#src-03) 453–457; [SRC-06](sources.md#src-06) getDexPin.

## EL-08 — Desafío AES y estado de autenticación

Etapa: autenticación. Precondición: clave candidata o persistida y canales habilitados. requestAuth envía por autenticación 10 bytes: `02`, ocho bytes aleatorios, `02`. El código espera material de respuesta: compara los ocho bytes desde offset 1 con los primeros ocho de AES-128 de su aleatorio duplicado a 16 bytes. Si no coincide, restablece claves y desconecta/reconsidera candidato. Después cifra los ocho bytes de desafío desde offset 9 y responde `04` más ocho bytes cifrados.

ChallengeReply reconoce longitud de al menos 3 y cabecera `05`, con estado auth y bond. bond=3 lleva a reset; sin certificados nuevos y auth distinto de 1 lleva a reset. auth=1 y bond=1, o bonded y bond=2, conduce a pedir datos; en otra rama se intercambian certificados. No se afirma que estas condiciones cubran todas las variantes ni que las lecturas fuera de longitud estén seguras en todas las ramas. SRC-09 usa SecureRandom.

Fuentes: [SRC-01](sources.md#src-01) 430–438 y 498–579; [SRC-02](sources.md#src-02) encrypt8AES 672–682; [SRC-09](sources.md#src-09). Incertidumbres: [UNC-01](uncertainties.md#unc-01), [UNC-06](uncertainties.md#unc-06).

## EL-09 — Certificados y desafío de firma

Etapa: certificados. Precondición: rama de EL-08 que los solicita. askcertificate usa comando `0B`, índice y longitud de 4 bytes little endian (6 bytes totales). getDexCertSize espera respuesta de 7 bytes, interpreta cabecera `0B`, byte cero, índice y longitud uint16 empaquetada; rechaza longitud de mensaje distinta, cabecera no admitida e índice negativo. No se deduce el significado normativo de bytes restantes. getcert acumula bytes y luego envía certificados locales de la tabla certs.

Tras los dos intercambios envía `0C` más 16 bytes aleatorios; el código de firma procesa 16 bytes de respuesta desde offset 2 con SHA-256 y ECDSA, convierte DER a r/s de 64 bytes y los transmite por criptografía. Después envía `0D 00 02`; ante la respuesta de esa fase pasa a GetData y envía `06 19`.

SRC-02 mkkeyC incorpora material fijo de firma. Los bytes no se reproducen ni se incorporan. Su origen, permiso y necesidad no quedan acreditados por el aviso GPL de programa: [UNC-04](uncertainties.md#unc-04). El código inspeccionado tampoco impone todas las comprobaciones de longitud ni demuestra validación de cadena de certificados. No proponer copiar literalmente este recorrido.

Fuentes: [SRC-01](sources.md#src-01) lencode, askcertificate, SendCertificate1/2, sendkeychallenge, SendKeyChallengeOut y tabla certs; [SRC-02](sources.md#src-02) mkkeyC/getchallenge; [SRC-03](sources.md#src-03) dexChallenger/getDexCertSize.

## EL-10 — Bonding

Etapa: bonding. Precondición: dispositivo conocido y estado Android no bonded. SRC-01 authenticate reconoce ciertas respuestas (`06 19`, `FF 06 01`, `06 00`) y solicita createBond, intentando TRANSPORT_LE por reflexión y luego API disponible. BOND_BONDED llama getdatacmd y puede descubrir servicios de nuevo. Estado BOND_BONDING se trata por separado.

Esto documenta la solicitud desde código, no garantiza ausencia de diálogo del sistema ni experiencia de un solo toque en Pixel Watch. Las acciones de sonido y de eliminación de bond de Juggluco no se incorporan al MVP. Fuente: [SRC-01](sources.md#src-01) 483–514 y 828–885. Pendiente físico: [UNC-01](uncertainties.md#unc-01).

## EL-11 — Solicitud de primera lectura

Etapa: recepción. Precondición: el flujo de autenticación/bonding ha llegado a getdatacmd. Activa notificaciones del canal control; al confirmar su CCCD, escribe `4E` con respuesta GATT. Al recibir una notificación de control, getdata discrimina opcode `4E` y llama dexcomProcessData. Otros canales se despachan a autenticación, criptografía y backfill; `59` pertenece a histórico y no es necesario añadirlo a WearG7 en esta feature.

Salida: resultado decodificado o sin lectura utilizable; activación CCCD o estado GetData por sí solos no son primera glucosa. Fuente: [SRC-01](sources.md#src-01) 126–130, 634–653 y 710–768; [SRC-03](sources.md#src-03) 193–222.

## EL-12 — Formato observado de glucosa

Etapa: recepción. Precondición: mensaje de control `4E`. SRC-03 comprueba al menos 19 bytes y utiliza estructura packed para el ABI Android objetivo. Los offsets y little endian se deducen de esa estructura y arquitectura; no constituyen una definición oficial independiente. No se infiere un CRC adicional.

| Offset | Tamaño | Campo observado | Tratamiento observado |
| --- | --- | --- | --- |
| 0 | 1 | type/opcode | Java enruta 4E |
| 1 | 1 | status con signo | No se demuestra filtro completo por status |
| 2 | 4 | secsSinceStart, int32 | Tiempo desde inicio, segundos |
| 6 | 2 | sequence, uint16 | Campo presente |
| 8 | 2 | bogus, uint16 | Nombre del código; significado no resuelto |
| 10 | 2 | age, uint16 | Segundos, restados de tiempo de recepción |
| 12 | 2 | mgdL 12 bits + donly 4 bits | Glucosa y bits altos del mismo campo |
| 14 | 1 | state con signo | Estado presente; significado por variante pendiente |
| 15 | 1 | trend, int8 | Tasa dividida por 10 |
| 16 | 2 | predictedmgdL 10 bits + unknown 6 | Campo presente; no habilita predicciones en UI |
| 18 | 1 | info | No se identifica como displayOnly |

Fuente: [SRC-03](sources.md#src-03) glucoseinput 81–120. Interpretación externa y entradas inválidas: [UNC-06](uncertainties.md#unc-06).

## EL-13 — Tiempo, filtros y rechazo

Etapa: recepción. Entrada: EL-12 y contexto local de inicio del sensor. SRC-03 gettime usa inicio + secsSinceStart − age; actual usa tiempo de recepción − age y ajusta resultado milisegundos con age×1000. Si no hay inicio válido, lo estima desde recepción y secsSinceStart. DEXSECONDS=300 sirve para indexar lecturas, no convierte age a minutos.

El código admite glucosa 39–501 mg/dL, dentro de vida máxima, fuera del calentamiento y con índice menor al máximo de almacenamiento; distingue lectura antigua frente a maxbluetoothage. Son filtros observados, no un rango clínico recomendado ni un contrato definitivo de estados. No se ha trazado un rechazo completo por todos los bits de status/state/donly ni un CRC en este recorrido; documentado como pendiente, sin inventarlo. dexcomProcessData rechaza datos demasiado cortos y contexto nulo.

Fuente: [SRC-03](sources.md#src-03) 128–222. Política definitiva y umbral de antigüedad que deberá usar WearG7: [UNC-06](uncertainties.md#unc-06).

## Resultado del recorrido y límites

La secuencia observada es descubrimiento → GATT/CCCD → J-PAKE si hace falta → AES/estado → certificados/desafío si corresponde → bonding/activación de control → solicitud 4E → recepción y filtros. Las fases no son una secuencia lineal idéntica para todos los estados. La lectura del código no valida el sensor, la autenticación de Juggluco ni las ramas opcionales. Cada decisión no resuelta figura en [uncertainties.md](uncertainties.md); no queda una etapa sin inspección por falta de acceso a fuentes.
