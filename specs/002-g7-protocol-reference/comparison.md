# Comparación de Juggluco y WearG7

Fecha: 2026-10-29. Bases fijadas en [sources.md](sources.md). Cada hallazgo tiene una clasificación única. Evidencia: código observado; impactos: inferencias pendientes de pruebas independientes y hardware. No se ejecutaron tests nuevos. «Coincidente» no demuestra interoperabilidad ni origen del código.

## CMP-01

- Elemento: [EL-01](protocol-reference.md#el-01--descubrimiento).
- Clasificación: diferente.
- Externo: [SRC-05](sources.md#src-05) filtra servicio y resuelve callback/dirección/nombre mediante [SRC-03](sources.md#src-03) dexCandidate.
- Local: [SRC-L01](sources.md#src-l01) escanea el mismo servicio, usa LOW_LATENCY y toma primer resultado con límite de 12 segundos.
- Motivo/impacto: el filtro coincide, pero la elección no distingue candidatos como Juggluco. Con más de un sensor cerca podría iniciar el intento con uno distinto; el PIN no convierte el anuncio en identidad confirmada.
- Validación pendiente: escenario de varios candidatos y permisos/Bluetooth, sin adoptar lógica multisensor; [UNC-01](uncertainties.md#unc-01).

## CMP-02

- Elemento: [EL-02](protocol-reference.md#el-02--servicio-y-características).
- Clasificación: coincidente.
- Externo/local: [SRC-01](sources.md#src-01) y [SRC-L02](sources.md#src-l02) coinciden en cinco UUID de servicio/características y servicio de anuncio; validan presencia de cuatro características.
- Motivo/impacto: permite conservar las constantes y la separación de canales; encontrar UUID no confirma identidad ni autenticación.
- Validación pendiente: descubrir servicios reales en la variante objetivo, [UNC-01](uncertainties.md#unc-01).

## CMP-03

- Elemento: [EL-03](protocol-reference.md#el-03--ciclo-de-conexión).
- Clasificación: diferente.
- Externo: [SRC-04](sources.md#src-04) administra GATT persistente/generaciones/reconexión y [SRC-01](sources.md#src-01) recorre autenticación y datos.
- Local: [SRC-L03](sources.md#src-l03), [SRC-L04](sources.md#src-l04) conectan y descubren; la orquestación cierra GATT después de guardar clave. La conexión inicial, escrituras y CCCD no tienen timeout propio; el timeout de servicios de 10 segundos devuelve error sin cerrar directamente, y desconexión no completa todas las continuaciones pendientes.
- Motivo/impacto: la existencia de callbacks no garantiza fin de operaciones ni conexión duradera. Conservar separación scanner/cliente/orquestación y corregir solo sus diferencias en una feature posterior.
- Validación pendiente: fallos, cancelación, recursos y límites antes de sensor; [UNC-01](uncertainties.md#unc-01).

## CMP-04 — Tipos de escritura y suscripción

- Elementos: [EL-04](protocol-reference.md#el-04--suscripción-y-orden), [EL-05](protocol-reference.md#el-05--rondas-y-paquetes-j-pake).
- Clasificación: diferente.
- Externo: [SRC-01](sources.md#src-01) activa notificación crypto e indicación auth; sendpacket selecciona WRITE_TYPE_NO_RESPONSE para crypto, con fragmentos de 20 y pausas. Comandos usan DEFAULT.
- Local: [SRC-L03](sources.md#src-l03) habilita ambos canales y elige indicación si la propiedad está presente; fuerza DEFAULT para todas las escrituras. [SRC-L04](sources.md#src-l04) espera callback en cada fragmento.
- Motivo/impacto: DEFAULT frente a NO_RESPONSE está confirmado por lectura. La suscripción no es literalmente idéntica porque la referencia selecciona por canal y WearG7 por propiedad. No basta cambiar un enum: hay que definir finalización, orden y límites para escrituras sin respuesta.
- Validación pendiente: propiedades GATT y transporte con errores/desconexión; [UNC-01](uncertainties.md#unc-01), [UNC-06](uncertainties.md#unc-06).

## CMP-05 — Serialización criptográfica

- Elemento: [EL-05](protocol-reference.md#el-05--rondas-y-paquetes-j-pake).
- Clasificación: diferente.
- Externo: [SRC-02](sources.md#src-02) usa BN_bn2bin mínimo para coordenadas/escalares en packet de 160; [SRC-07](sources.md#src-07) usa P-256.
- Local: [SRC-L05](sources.md#src-l05) fija 32 bytes por coordenada/escalar, usa 160 exactos y misma curva. [SRC-L07](sources.md#src-l07) descarta sobrantes al completar un paquete; getcert externo puede desbordar el buffer si llegan fragmentos inesperados.
- Motivo/impacto: estructura nominal y comandos coinciden, pero ceros iniciales, límites, puntos inválidos y sobrantes pueden producir comportamientos distintos. No copiar la serialización mínima ni sus defectos.
- Validación pendiente: [UNC-03](uncertainties.md#unc-03), [UNC-06](uncertainties.md#unc-06); pruebas de borde independientes antes de integración.

## CMP-06 — Prefijos del hash

- Elemento: [EL-06](protocol-reference.md#el-06--pruebas-de-conocimiento-y-hash).
- Clasificación: diferente.
- Externo: [SRC-02](sources.md#src-02) setnum/mkhash precede cada entrada por longitud big endian de 4 bytes.
- Local: [SRC-L05](sources.md#src-l05) ZeroKnowledgeProof.withLengthPrefix usa un byte.
- Motivo/impacto: confirmado, produce mensajes de hash diferentes; las pruebas locales que generan y verifican con la misma función no detectan incompatibilidad externa.
- Validación pendiente: vectores independientes y formato definitivo antes de corregir; no se ha ejecutado comparación criptográfica con sensor.

## CMP-07 — Verificación de pruebas recibidas

- Elemento: [EL-06](protocol-reference.md#el-06--pruebas-de-conocimiento-y-hash).
- Clasificación: diferente.
- Externo: [SRC-03](sources.md#src-03) llama verificadores; [SRC-02](sources.md#src-02) usa EC_POINT_cmp==1 y [SRC-11](sources.md#src-11) define igualdad=0. [SRC-01](sources.md#src-01) getcert no usa el retorno booleano.
- Local: [SRC-L04](sources.md#src-l04) pair parsea los paquetes pero no llama verifyPacket; esta función se encuentra en [SRC-L05](sources.md#src-l05) y en pruebas de [SRC-L09](sources.md#src-l09).
- Motivo/impacto: ambos recorridos tienen límites serios; es incorrecto resumir Juggluco como verificación correcta frente a WearG7 sin verificación. En la referencia hay una llamada nativa, una condición contradictoria y un resultado ignorado. En WearG7 hay una utilidad que no controla el flujo.
- Validación pendiente: [UNC-02](uncertainties.md#unc-02), pruebas negativas que impidan continuar con proof alterado.

## CMP-08

- Elemento: [EL-07](protocol-reference.md#el-07--pin-tercera-ronda-y-clave).
- Clasificación: pendiente de verificar.
- Externo/local: [SRC-02](sources.md#src-02), [SRC-03](sources.md#src-03), [SRC-06](sources.md#src-06) frente a [SRC-L05](sources.md#src-l05).
- Motivo/impacto: fórmula de tercera ronda/clave, PIN de cuatro bytes, nonce fijo y truncado SHA-256 a 16 comparten estructura. La equivalencia completa no se acredita por la serialización mínima de X ni se justifica seguridad del nonce. No demuestra copia histórica.
- Validación pendiente: [UNC-03](uncertainties.md#unc-03), [UNC-07](uncertainties.md#unc-07) y aceptación remota UNC-01. Las pruebas de dos partes locales usan la ronda genérica; la prueba del motor verifica clave de tamaño correcto, no igualdad con el extremo remoto.

## CMP-09

- Elemento: [EL-08](protocol-reference.md#el-08--desafío-aes-y-estado-de-autenticación).
- Clasificación: ausente.
- Externo: [SRC-01](sources.md#src-01) requestAuth/ChallengeReply y [SRC-02](sources.md#src-02) AES.
- Local: [SRC-L06](sources.md#src-l06) tiene utilidad AES de bloque duplicado y respuesta de 8 bytes, pero no consumidor en el recorrido; [SRC-L04](sources.md#src-l04) termina tras ronda 3. Búsqueda en app/src/main de AesChallenge y recorrido pair/startDiscovery confirma ausencia de integración, no ausencia de la utilidad.
- Motivo/impacto: clave local se anuncia antes de desafío/respuesta y aceptación remota.
- Validación pendiente: conexión de utilidad, estados válidos/inválidos y reanudación con credenciales; [UNC-01](uncertainties.md#unc-01).

## CMP-10

- Elemento: [EL-09](protocol-reference.md#el-09--certificados-y-desafío-de-firma).
- Clasificación: ausente.
- Externo: [SRC-01](sources.md#src-01) y [SRC-02](sources.md#src-02) implementan ramas de certificados y firma.
- Local: [SRC-L06](sources.md#src-l06) contiene codec ECDSA aislado y autenticador con marcador, sin llamadas desde [SRC-L04](sources.md#src-l04).
- Motivo/impacto: el codec no es una autenticación de certificados; falta resolver esta rama y su procedencia antes de integrarla.
- Validación pendiente: [UNC-04](uncertainties.md#unc-04), [UNC-06](uncertainties.md#unc-06); adopción literal bloqueada, no incorporación de material fijo.

## CMP-11

- Elemento: [EL-10](protocol-reference.md#el-10--bonding).
- Clasificación: ausente.
- Externo: [SRC-01](sources.md#src-01) createBond/bonded con respuestas y callbacks.
- Local: [SRC-L06](sources.md#src-l06) G7BondManager solo consulta bondState, no inicia bonding; la búsqueda en app/src/main no encuentra createBond ni su integración.
- Motivo/impacto: no hay recorrido completo de vínculo Android ni recuperación ante rechazo.
- Validación pendiente: [UNC-01](uncertainties.md#unc-01), sin garantizar que pueda eliminarse el diálogo del sistema.

## CMP-12

- Elemento: [EL-11](protocol-reference.md#el-11--solicitud-de-primera-lectura).
- Clasificación: ausente.
- Externo: [SRC-01](sources.md#src-01) getdatacmd/notificación control/solicitud 4E y [SRC-03](sources.md#src-03) recepción.
- Local: [SRC-L03](sources.md#src-l03) solo integra suscripciones de autenticación; [SRC-L04](sources.md#src-l04) cierra al guardar clave. No hay ruta desde notificaciones a G7EgvParser.
- Motivo/impacto: parser presente no acredita recepción; falta canal y solicitud después de autenticación.
- Validación pendiente: transporte, rechazo y primera lectura real, [UNC-01](uncertainties.md#unc-01), [UNC-06](uncertainties.md#unc-06).

## CMP-13 — Parser de glucosa y validación

- Elementos: [EL-12](protocol-reference.md#el-12--formato-observado-de-glucosa), [EL-13](protocol-reference.md#el-13--tiempo-filtros-y-rechazo).
- Clasificación: diferente.
- Externo: [SRC-03](sources.md#src-03) glucoseinput/actual.
- Local: [SRC-L07](sources.md#src-l07) G7EgvParser parse y pruebas [SRC-L09](sources.md#src-l09).
- Motivo/impacto: coinciden tamaño mínimo, opcode, glucosa de 12 bits y tasa/10; difieren age (segundos en referencia frente a minutos locales), displayOnly/donly (bits altos junto a glucosa frente a bit del byte info), predicción (10 frente a 12 bits) y tratamiento de state con signo frente a unsigned. La diferencia de signo no prueba cuál interpretación externa es correcta. El parser local omite filtros de vida/calentamiento/rango y contexto temporal y considera 0x7F tendencia desconocida; no se demuestra esa convención en la referencia.
- Validación pendiente: [UNC-06](uncertainties.md#unc-06). Los tests locales reproducen sus supuestos de edad/displayOnly; no son vectores independientes del G7 y no justifican mantenerlos. No se modifica el parser en esta feature.

## CMP-14

- Elementos: [EL-11](protocol-reference.md#el-11--solicitud-de-primera-lectura), [EL-12](protocol-reference.md#el-12--formato-observado-de-glucosa), [EL-03](protocol-reference.md#el-03--ciclo-de-conexión).
- Clasificación: ausente.
- Externo: recorrido de datos/vida de conexión en [SRC-01](sources.md#src-01), [SRC-04](sources.md#src-04). No se propone su UI completa.
- Local: [SRC-L08](sources.md#src-l08): GlucoseScreen no se selecciona en G7App y solo muestra ausencia de lectura; G7ConnectionService está vacío; load/clear no se usan desde el flujo. La inspección de navegación/orquestación y búsqueda de llamadas confirma capacidades no integradas.
- Motivo/impacto: faltan presentación mínima, antigüedad visible y continuidad. El estado Emparejado describe clave guardada, no aceptación del sensor.
- Validación pendiente: [UNC-01](uncertainties.md#unc-01) y futuras features específicas. No se cambia arquitectura ni se añaden alarmas/historial.

## Resumen de cobertura y decisiones

Trece elementos EL, catorce hallazgos CMP: las siete etapas están comparadas. Cinco áreas explícitas: hash CMP-06, serialización CMP-05/08, verificación CMP-07, escrituras CMP-04, parser CMP-13. Hay 1 coincidente, 7 diferentes, 5 ausentes y 1 pendiente de verificar. Las utilidades aisladas no se cuentan como recorridos; las diferencias no implican automáticamente que la referencia sea correcta.

Conservar separación Kotlin, UUID contrastados y utilidades que pasen una validación posterior. Los siguientes alcances en [next-features.md](next-features.md) se condicionan a [reuse-assessment.md](reuse-assessment.md) y a las incertidumbres, no autorizan cambios.
