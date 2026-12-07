# Investigación — NEXT-03

Consulta: 2026-11-02. Investigación documental y revisión de código; sin pruebas físicas. Se distribuyó investigación de protocolo e integración entre agentes según la skill speckit-plan. Las decisiones siguientes resuelven el diseño; sus límites no constituyen validación del dispositivo.

## Fuentes primarias

- P1: [Juggluco java.cpp](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/main/cpp/dexcom/java.cpp), glucoseinput/actual 81–187 y dexcomProcessData 193–222. Revisión fijada d8233ce3fe18ae57031a670c0c23677426733830; coincide con el estudio previo. Formato, segundos, filtros observados; no es especificación oficial.
- P2: [Juggluco DexGattCallback.java](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/dex/java/tk/glucodata/DexGattCallback.java), 123–129, 634–643, 710–716 y callbacks 740 en adelante. Canal control notify y solicitud 4E con respuesta GATT.
- P3: [xDrip G7 EGlucoseRxMessage.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/app/src/main/java/com/eveningoutpost/dexdrip/cgm/dex/g7/EGlucoseRxMessage.java), 44–74, 96 y 103–104. Revisión fijada c42cf55c6b972215654bc2a34ce563c87a7aa594; coincide en campos, pero valid=true tiene TODO y status se lee sin validación.
- P4: [xDrip CalibrationState.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/app/src/main/java/com/eveningoutpost/dexdrip/g5model/CalibrationState.java), 23, 27–28 y 105–107: warming02, Ok06 y NeedsCalibration07; usable admite06/07.
- P5: [Android SystemClock](https://developer.android.com/reference/android/os/SystemClock): elapsedRealtime es monotónico e incluye suspensión. Se elige para plazos y envejecimiento en producción.
- P6: [Android transferencia BLE](https://developer.android.com/develop/connectivity/bluetooth/ble/transfer-ble-data): descubrimiento y suscripción por características; la confirmación GATT no prueba validez de glucosa.

P1..P4 se consultaron como archivos públicos mediante lectura HTTP por el agente de investigación al fallar la recuperación web. Se usan como evidencia de comportamiento de proyectos independientes, sin copiar implementación ni material criptográfico. Los límites anteriores constan también en specs/002-g7-protocol-reference/protocol-reference.md, EL-11..13.

## D1 — Datos y perfil admitido

**Decisión**: separar RawEgv de ValidatedReading y usar el perfil local explícito de contracts/first-glucose.md: mensaje exacto19, opcode4E, status0, state06, nibble alto de glucosa0, glucosa39..501, dominio temporal coherente. Rechazar otros valores para éxito; warming02 muestra aviso sin glucosa. Mantener info y campos desconocidos opacos. No afirmar que status0 garantice validez ni que estos límites sean normativos o clínicos.

**Razón**: P1/P3 coinciden en formato; P4 respalda estado06 utilizable. Se restringe el conjunto a una intersección documentada y a decisiones conservadoras locales, sin aceptar todo lo que un parser puede decodificar. Se resuelve así la política de FR-004 sin inventar una semántica completa del protocolo.

**Alternativas**: copiar valid=true o admitir cualquier estado se descarta por TODO y falta de filtros. Admitir07 ampliaría interpretación de calibración fuera de esta primera lectura; no se incorpora. Esperar una especificación normativa completa impediría avanzar con un perfil explícitamente limitado; no se anuncia compatibilidad universal. Si el sensor real emite una variante excluida, se documenta como no soportada y requiere revisión del contrato antes de admitirla.

## D2 — Correcciones del parser

**Decisión**: age offset10 son segundos; displayOnly está en bits12..15 del word12; predicción son10 bits y no se expone. Exponer status, sensorSeconds y sequence para validar. No mantener expectativas equivocadas de tests anteriores.

**Razón**: P1/P3 coinciden. El parser local usa minutos, byte18 para displayOnly y máscara12bits para predicción; solo dos pruebas positivas no validan esos supuestos.

**Alternativas**: parchear solo UI deja un timestamp incorrecto y una vía de admisión falsa. Eliminar todas las estructuras existentes no aporta valor: evolucionar parser/modelo y sus tests.

## D3 — Transporte y framing

**Decisión**: control requiere WRITE|NOTIFY y CCCD, notify0100, solicitud byte4E con respuesta. Validar capacidad al preparar control sin modificar requisitos previos de auth. Un callback control completo de19 bytes es una unidad del perfil; no ensamblar fragmentos ni dividir mensajes concatenados. No asumir CRC ni añadirlo a la solicitud.

**Razón**: P2 entrega cada callback al parser, P1/P3 aceptan al menos19. Exact19 es una restricción local de esta entrega, no un tamaño normativo demostrado. Cualquier variante20+ queda excluida y visible como mensaje no admitido; no truncar silenciosamente.

**Alternativas**: reutilizar PacketAssembler de J-PAKE o inventar CRC no tiene evidencia. Admitir longitud arbitraria o buscar4E dentro de payload puede fabricar lecturas.

## D4 — Continuidad y exclusión

**Decisión**: router continuo único por sesión con fases auth/publicación/recepción y cola acotada; no abrir recepción hasta Succeeded verificado en generación activa. Mantener reserva global y watcher de desconexión hasta cierre final.

**Razón**: AuthenticationInbox se cierra en G7PairingEngine al retornar; GattSession termina ante notificación sin suscriptor. Reutilizar inbox estricto sin transición tampoco sirve: rechaza fuera de ventana. AuthenticationProcessProvider ya conserva exclusión mediante reserved hasta release.

**Alternativas**: un segundo collect puede consumir mensajes en fases incompatibles; SharedFlow replay global permitiría reutilizar datos previos. Observar HistoricalConfirmed dispararía recepción tras cancelación y se prohíbe.

## D5 — Plazos y terminales

**Decisión**: FirstGlucoseAttempt separado, elapsedRealtime inyectable, deadline120s incluyendo CCCD/comando; operación<=5s y restante. Cancelar watchdog previo y retirar presupuesto auth tras guardado. Terminal lectura tiene precedencia sobre catch posterior a auth exitosa.

**Razón**: GattSession retiene AuthenticationAttempt.remainingMs, que falla con Succeeded. La máquina actual convierte cancelación tras Succeeded en Authenticated. Ambos puntos requieren regresión de integración.

**Alternativas**: renovar AuthenticationAttempt cambia garantías previas; usar su límite de20s de recepción contradice la espera especificada; reloj civil permite rejuvenecer datos.

## D6 — Resultado y privacidad

**Decisión**: guardar solo en memoria el resultado mientras la pantalla permanezca abierta, con edad monotónica y tick1s. Cerrar GATT tras éxito; volver descarta dato. Modelos con toString redactado, sin logging de payload ni serialización.

**Razón**: FR-011/013 y alcance de primera lectura. MainActivity.onStop y MainViewModel.stop ya brindan cancelación; no hacen falta servicio ni almacenamiento nuevo.

**Alternativas**: recepción continua, historial o SavedStateHandle ampliarían alcance y ciclo de vida de datos personales.

## Resultado y riesgos residuales

Diseño resuelto sin preguntas de producto ni marcadores de aclaración. Perfil deliberadamente limitado: status0 es una restricción local, no demostración de integridad completa; sin evidencia normativa de CRC ni variantes de longitud. La interoperabilidad y el comportamiento temporal real requieren hardware. No se marca como aprobada la validación física de NEXT-02 ni SC-001/005 de NEXT-03.

## Ajustes tras análisis autorizado

I1: latencia desde max(recepción,confirmación), sin ampliar deadline de admisión ni rejuvenecer edad. A1: tabla exhaustiva de orden en contracts/first-glucose.md, comparación ordinaria sin wrap inferido. U1: oráculo independiente y tolerancia exacta del frame en contracts/evidence.md, con mutaciones sintéticas que deben fallar antes del ensayo físico. Estas decisiones sustituyen formulaciones ambiguas previas y conservan el alcance.

