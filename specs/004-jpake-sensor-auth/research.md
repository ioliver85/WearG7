# Estado vigente: continuidad B revisada el 2026-11-02

D1..D10 registran investigación y decisiones históricas A; D11 prevalece en persistencia. D12..D15 actualizan inventario, integración y evidencia sobre código actual. Los estados «no implementado»/«gate pendiente» de D11 describen su fecha, no el cierre posterior T121/T122.

## D12 — Conservar componentes y cerrar diferencias

**Decisión**: continuar T126..T145 sin reabrir T112..T125. Conservar las rondas verificadas, fixtures, codec/política, AES estricto, preparación/publicación cifrada y adaptador de vínculo aislado.
**Razón**: inspección de G7PairingEngine, G7StateMachine, MainViewModel, storage y tests el2026-11-02; el árbol local contiene trabajo posterior a HEAD. La lista activa tiene14/34 completadas, no una aplicación integrada.
**Alternativas consideradas**: recrear utilidades desde el plan original, usar solo HEAD o contar presencia de clases como tarea completada; descartadas porque pierden trabajo o exageran evidencia. No hay cambios de plataforma ni nuevas dependencias que investigar.

## D13 — Evidencia de respuesta AES completada

**Decisión**: el coordinador del intento es la única vía de producción para crear resultado confirmado después de comprobar token fresco, completar write04, recibir05 permitido y satisfacer vínculo. La recepción registra ventana al llegar; una fase pasada al parser o `receiptPhase == Acceptance` no prueba envío04.
**Razón**: AuthenticatedSessionResult.confirm utiliza actualmente esa fase como `responseSent`; RemoteAcceptance.receive acepta fase del llamador. AuthenticationInbox controla ventanas de rondas y aún no representa esta frontera de autenticación. T127/T128 deben probar callbacks antes del retorno suspendido,05 anterior/posterior y cero04 tras hash inválido. Referencia de mensajes: contrato local sensor-authentication y fuentes R4/R5 ya fijadas; no se redefine protocolo.
**Alternativas consideradas**: booleano libre, buffer de05 adelantado para aceptarlo después o segunda suscripción; descartadas por falsa evidencia o carreras. Una capacidad interna ligada al intento y al evento de terminación del transporte no inventa un autenticador remoto ni garantiza protección contra toda inyección.

## D14 — Propiedad y admisión globales

**Decisión**: proveedor único por proceso con applicationContext, recuperación IO compartida y reserva atómica de autenticación antes de búsqueda; conservar coordinador final existente. El bloqueo cubre sesión y operación pendiente; no hay cola. onStop/onCleared cierran sesión y espera, no worker final. Proceso nuevo recupera control antes de admitir.
**Razón**: MainViewModel.Factory hoy construye CredentialStore por ViewModel; G7StateMachine solo protege su propia instancia. CredentialPublicationCoordinator.canAdmit indica disponibilidad de publicación, pero no reserva la fase previa de autenticación entre dos pantallas. T130 define regresiones y T131/T132 las hacen pasar, sin prerrequisito circular de lifecycle verde antes de implementar propietario.
**Alternativas consideradas**: coordinador por ViewModel, worker en viewModelScope o comprobar canAdmit sin reserva; descartadas porque recreación o dos llamadores pueden abrir sesiones competidoras. No se crea servicio ni reconexión.

**Comprobación local del SDK**: `platforms/android-37.0/android.jar`, inspeccionado con javap, expone createBond(), createBond(int) y cancelBondProcess(); `sources/android-37.0/android/bluetooth/BluetoothDevice.java` documenta solicitud asíncrona y cancelación con permiso privilegiado solo si la app no inició bonding. T133/T134 extienden mínimamente BondPlatform para intentar cancelación solo de solicitud propia en API37, con guardia y manejo de false/seguridad/indisponibilidad sin impedir cierre local. No solicitar privilegios nuevos ni garantizar cancelación efectiva del sistema; API30–36 solo cierre local. El adaptador actual aún no implementa esa operación.

## D15 — Gate de almacenamiento y límites de validación

**Decisión**: reconocer G-ANDROID PASS registrado para el backend ensayado el2026-11-01, con16 escenarios/40 comprobaciones y recuperación en proceso nuevo. T131 sigue exigiendo los demás prerrequisitos; no repetir íntegramente T114..T122 por planificar. Si se cambia el mecanismo, revalidar la evidencia afectada antes de integrar.
**Razón**: cierre T121/T122 de validation.md y evidence/storage-android.json. Los primeros siete ensayos y sus intentos inconclusos no son el resultado final. No se ejecuta de nuevo la matriz durante esta planificación.
**Alternativas consideradas**: mantener gate pendiente por párrafos históricos, asumir PASS universal o usarlo como evidencia de sensor/UI; descartadas. La aceptación física y tamaños del reloj siguen pendientes. Opción B mantiene escritura incierta y bloqueo sin duración máxima garantizada.

# Investigación de NEXT-02

**Fecha**: 2026-10-30. **Base local**: HEAD `1aab5226a781974a3692c03c45191a5b61a353aa`, rama Git `main`.
Investigación documental y diseño, sin ejecución de vectores ni hardware. El campo BRANCH del script devuelve `004-jpake-sensor-auth` como identificador de feature por fallback; no es la rama Git real.

## Fuentes verificadas

- **R1**: [RFC 8235](https://www.rfc-editor.org/rfc/rfc8235.html), §§3 y 6: prueba Schnorr sobre curvas, validación y aleatoriedad. No define el formato Dexcom.
- **R2**: [RFC 8236](https://www.rfc-editor.org/rfc/rfc8236.html), §§3.2 y 5: bases de J-PAKE y diferencia entre clave derivada y confirmación explícita.
- **R3**: xDrip revisión `c42cf55c6b972215654bc2a34ce563c87a7aa594`, fijada mediante API pública el 2026-10-30. [Calc.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/libkeks/src/main/java/jamorham/keks/Calc.java), [Packet.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/libkeks/src/main/java/jamorham/keks/Packet.java), [JECPoint.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/libkeks/src/main/java/jamorham/keks/JECPoint.java), [Curve.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/libkeks/src/main/java/jamorham/keks/Curve.java), [Util.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/libkeks/src/main/java/jamorham/keks/util/Util.java). Lectura de revisión fijada realizada por HTTPS, sin incorporación de archivos.
- **R4**: [Plugin.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/libkeks/src/main/java/jamorham/keks/Plugin.java), [Config.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/libkeks/src/main/java/jamorham/keks/Config.java) y [AuthStatusRxMessage.java](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/libkeks/src/main/java/jamorham/keks/message/AuthStatusRxMessage.java). Las identidades ASCII se obtienen de las asignaciones y del codec de Config/Util, no de una suposición del nombre del dispositivo.
- **R5**: [DexGattCallback.java de Juggluco](https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/dex/java/tk/glucodata/DexGattCallback.java), requestAuth/authenticate/ChallengeReply/bonded: revisión del estudio previo, releída por HTTPS en las secciones de autenticación. No se reprodujo material de firma/certificados.
- **R6**: [AuthChallengeRxMessage.java de xDrip](https://github.com/NightscoutFoundation/xDrip/blob/c42cf55c6b972215654bc2a34ce563c87a7aa594/app/src/main/java/com/eveningoutpost/dexdrip/g5model/AuthChallengeRxMessage.java) confirma cabecera 03 y campos 1..8/9..16. Es un parser g5model: apoyo estructural, no demostración autónoma de G7. R4/R5 confirman el uso de esos campos; la restricción exacta de tamaño es una decisión defensiva del perfil.
- **R7**: [BluetoothDevice.createBond](https://developer.android.com/reference/android/bluetooth/BluetoothDevice#createBond()), [ACTION_BOND_STATE_CHANGED](https://developer.android.com/reference/android/bluetooth/BluetoothDevice#ACTION_BOND_STATE_CHANGED), [cancelBondProcess](https://developer.android.com/reference/android/bluetooth/BluetoothDevice#cancelBondProcess()). Documentación Android consultada el 2026-10-30.
- **R8**: [BluetoothGattCallback](https://developer.android.com/reference/android/bluetooth/BluetoothGattCallback): conservar callbacks modernos y legacy con copias defensivas.
- Contexto local: [comparación](../002-g7-protocol-reference/comparison.md), [incertidumbres](../002-g7-protocol-reference/uncertainties.md), [validación NEXT-01](../003-initial-connection/validation.md), código y pruebas actuales.

Huellas SHA-256 del contenido UTF-8 leído en R3: Calc `C85F54B25FCE890DE2BA493840C03D07147627CDCC74FE77A712CB17D3C3D4DE`; Packet `5F5D1AC1147D2246C24D4EFA3C9E63E4407AEABBACE1ADE8BAD466617DDD4BB0`; JECPoint `CC48060AA2FB792816617338DC602FA83BB5DFE95E669A92480C4F688E078C77`; Curve `A4A3C30027535BB1E5C8BBDB1392E7E08A8E05BE6DEC4328CE3847C567C22E22`; Util `E191FBB89A5A49692D7AFF690784F49FCD2D19918B81095C2C3925E45A2E3166`. Permiten localizar lo observado; no sustituyen vectores.

## D1 — Conservar arquitectura y dependencias

**Decisión**: evolucionar el módulo app, utilidades Kotlin/Bouncy Castle, motor, sesión y máquina actuales. Añadir únicamente fronteras tipadas de aceptación y bonding y un codec de mensajes de autenticación.
**Motivo**: el motor ya intercambia rondas y NEXT-01 ya proporciona propiedad, cancelación y límites. Gradle fija AGP 9.1.1, plugin Compose 2.3.21, Gradle 9.3.1, Java 17, coroutines 1.10.2, BC 1.85.2, minSdk30 y compile/target37. No se propone actualización.
**Alternativas**: JNI/libcrypto, nueva biblioteca BLE o reescritura: complejidad injustificada y condiciones adicionales UNC-05.

## D2 — Perfil criptográfico explícito, con verificación previa al uso

**Decisión**: adoptar como contrato candidato el perfil de [crypto-profile.md](contracts/crypto-profile.md). Hash con prefijos uint32 big endian, campos de ancho fijo, identidades client/server, validación de curva/dominio y ecuación de igualdad. Para R3 entrante usar la base de la contraparte, distinta de la base saliente. La respuesta escalar admite cero pero no n ni valores superiores; los secretos y nonces se eligen en 1..n-1.
**Motivo**: R1/R2 y la referencia independiente R3 concuerdan en las operaciones; el prefijo de un byte local no coincide con R3. La condición invertida de Juggluco no es un verificador válido de referencia.
**Alternativas**: mantener hash autoconsistente local, copiar booleanos nativos o aceptar después de normalizar escalares recibidos: rechazadas porque pueden ocultar incompatibilidades o entradas inválidas.
**Límite**: la representación mínima nativa del estudio no se adopta ni se convierte en modo alternativo automático. UNC-02/03 tienen una decisión de diseño sustentada; su resolución experimental exige la matriz de vectores antes de habilitar el motor corregido.

## D3 — Aleatoriedad fresca y uniforme

**Decisión**: retirar la ruta de nonce fijo de producción y usar SecureRandom inyectable con rejection sampling en 1..n-1 tanto para secretos como para pruebas, incluida R3. No usar reducción modular de una muestra para crear escalares aleatorios.
**Motivo**: R1/R2 y Curve/Calc de R3. No existe evidencia de que el sensor exija un nonce constante. La reducción modular actual introduce sesgo, aunque pequeño.
**Alternativas**: heredar constante, variar solo las dos primeras rondas o considerar suficientes salidas distintas: no satisfacen FR-003.
**Validación**: fuente controlada que entrega 0, n, n+1 y valores válidos; comprobar rechazo y consumo de nuevas muestras. Tests deterministas exclusivamente sintéticos. La ausencia de constante se revisa además en código.

## D4 — Confirmación y tabla de estados cerrada

**Decisión**: tras R3 verificada y enviada, realizar desafío AES fresco y esperar estado remoto; ningún retorno de clave simple puede activar guardado o éxito. Ver [sensor-authentication.md](contracts/sensor-authentication.md).
**Motivo**: R2 explica por qué la clave local no basta; R4/R5 aportan el recorrido observado. Se exige prueba de posesión de la clave actual y respuesta de aceptación correlacionadas por fase/sesión.
**Alternativas**: éxito al enviar R3, aceptar cualquier auth=1, o confiar en BOND_BONDED: rechazadas.
**Límites**: el estado remoto no contiene id local ni MAC adicional documentada; la correlación por sesión/fase y nonce no demuestra protección frente a inyección arbitraria de un atacante en el canal. No afirmar una propiedad de seguridad que no aporta el protocolo observado. Duplicados arbitrarios sin identificador no siempre son distinguibles; cerrar ante ambigüedad, no inventar ids en las tramas.

## D5 — Bonding real, sin prometer eludir certificados

**Decisión**: puerto BondController y adaptador público Android. Registrar receptor antes de leer estado/iniciar; releer tras registro; filtrar dispositivo y generación; esperar BOND_BONDED. createBond=true solo confirma inicio. Una petición remota de bonding reconocida nunca sustituye aceptación.
**Motivo**: R7 y recorrido R5. Para API30–36 usar createBond(); en API37 se puede seleccionar LE mediante API pública y guardia de versión, sin reflexión.
**Alternativas**: polling sin límite, aceptar true, borrar vínculos o autoaceptar diálogos: rechazadas.
**Cancelación**: retirar receptor y cerrar sesión en todos los casos. API30–36 no ofrece aquí una cancelación pública equivalente del proceso de sistema; un bond puede completarse después y se relee en el siguiente intento. API37 permite cancelar solo el proceso iniciado por el intento actual. No prometer que cerrar GATT deshace un vínculo.
**Certificados**: una ruta que necesita certificados continúa bloqueada por UNC-04 y termina UnsupportedAuthenticationPath. No se ha demostrado una ruta universal de primer bonding sin esa fase; la implementación del puerto y sus pruebas no acreditan que un sensor virgen alcance éxito. No copiar material fijo ni añadir un atajo.

## D6 — Sesión acotada y recepción sin pérdida silenciosa

**Decisión**: mantener plazo inicial de 60 s hasta StartingJPake y arrancar en ese hito presupuesto monotónico de 120 s, sin reiniciarlo al cambiar de ronda/bonding. Recepción por fase de 20 s y operaciones GATT de 5 s, siempre subordinadas al presupuesto restante. Preparación y cálculos de rondas/pruebas fuera de UI con capacidad limitada y descarte al cancelar.
**Motivo**: FR-007/008 y límites actuales. La creación inicial ya tiene SessionPreparation; extender el mismo patrón de espera cancelable a cálculos posteriores evita que bloqueen cancelación.
**Recepción**: sustituir el buzón ilimitado y el descarte de notificaciones de otros canales por un enrutador único por sesión con cola acotada de 32 eventos y error explícito en desbordamiento. GattSession tampoco puede ignorar tryEmit=false. Ensamblado crypto de exactamente 160 bytes, exceso y fragmento vacío como error. Plazos absolutos de fase, sin renovación por cada fragmento.
**Alternativas**: Channel.UNLIMITED, ignorar sobrantes, reiniciar timeout con cada notificación o reintentar automáticamente: rechazadas. No se alteran parser EGV ni canales de datos.

## D7 — Credenciales con confianza explícita y guardado terminal

**Decisión**: material provisional solo en memoria. Añadir versión/confianza a metadatos cifrados, conservar formato de clave/dirección/nombre y considerar entradas heredadas sin marca como LegacyUnconfirmed. No usar load() como atajo de autenticación en esta feature; cada intento ejecuta el intercambio completo.
**Motivo**: el código actual guarda claves locales y no distingue confirmación. Migrarlas silenciosamente a confirmadas sería falso.
**Publicación (precisada tras análisis aprobado)**: sustituir retorno libre G7Credentials por AuthenticatedSessionResult. Persisting sigue activo/cancelable dentro de min(deadlineAuth,inicio+5s); autorización no equivale a terminal. Publicar éxito solo tras recibo comprobado vigente. Exigir preparación aislada, publicación cercada por generación, invalidación y recuperación del registro previo sin activaciones tardías. T032/T033 verifican estas propiedades con backend cifrado real antes de T035; no se presupone que la API actual las garantice. Si falla esa demostración, bloquear el gate y revisar el mecanismo sin relajar FR-007/008/010. El contrato precisa arbitraje, categorías y casos de escritura retenida.
**Alternativas**: marcar como confirmadas las entradas actuales, guardar a mitad de intercambio o aplicar cambios asíncronos sin resultado comprobado: rechazadas.
**Privacidad**: no guardar token, PIN ni transcripción. Referencias efímeras descartadas y buffers mutables limpiados cuando sea posible; JVM/BigInteger no garantiza borrado físico de todas las copias.

## D8 — Evidencia y criterios de paso

**Decisión**: tres niveles separados: documental (esta entrega), sintético (futuras pruebas) y físico (futuro ensayo).
**Motivo**: constitución IV y FR-014.
**Gate previo a integración criptográfica**: vectores sintéticos independientes, generados sin invocar utilidades de producción, con fixtures esperados de puntos, hash, prueba, R3 y clave; cubrir ceros iniciales y mutaciones por campo. Registrar fuente, revisión y procedimiento; no basta generar ambos lados con WearG7 ni usar tamaño de clave como oráculo.
**Gate de aceptación real**: reloj/sensor y versiones, condiciones no identificativas, aceptación o error verificable. Si no hay hardware, queda pendiente. Ningún PASS sintético cierra UNC-01.
**Alternativas**: declarar interoperabilidad por clases presentes, tamaños correctos o estudio previo: rechazadas.

## Resultado histórico de fase 0 (D7 reabierto el 2026-11-01)

Las decisiones de diseño quedan determinadas, sin aclaraciones de alcance pendientes. La fase 1 puede describir el perfil candidato y las salidas de error soportadas. No se declara ejecutada la equivalencia criptográfica ni cerradas UNC-01/02/03/07 como validación; se establecen gates comprobables. UNC-04 impide incorporar certificados y UNC-05 sigue condicionando cualquier adaptación/distribución externa. No se descarga ni incorpora código externo al repositorio y no se autoriza distribución.


## Precisiones de clasificación tras análisis aprobado

## D9 — Continuidad y gate de publicación (2026-11-01)

**Decisión**: mantener A y declarar G-PUBLISH abierto. Fase 0 no completada para FR-015; fase 1 es diseño condicionado. No hay pregunta de producto pendiente, sino un mecanismo técnico no resuelto.

**Evidencia**: CredentialStore usa apply; el backend solo confirma prepared con commit; publishSuccess(Long) arbitra memoria. El catálogo ya tiene limpieza acotada: no rehacerla como ausente. Los modelos negativos locales y una revisión especializada de almacenamiento no identifican publicación durable acreditada.

**Fuentes primarias consultadas el 2026-11-01**: [SharedPreferences.Editor](https://developer.android.com/reference/android/content/SharedPreferences.Editor) documenta commit síncrono y apply asíncrono sin notificación de fallos. [AtomicFile](https://developer.android.com/reference/android/util/AtomicFile) protege integridad mediante escritura/sincronización y renombrado, dejando la exclusión al llamador.

**Inferencia**: ninguna de esas garantías por sí sola combina activación durable con generación, cancelación y deadline de autenticación. No se afirma imposibilidad universal.

**Alternativas consideradas**: timeout+commit, marcador final, rollback posterior, generación en otro fichero y bloqueo durante E/S; las variantes modeladas fallan. AtomicFile por sí solo no aporta el arbitraje requerido. La persistencia incierta de B modifica contrato y no se adopta.

**Salida necesaria**: identificar primitiva y punto durable reales; explicar caída por cada frontera, publicación antigua, 5s local, 119→120s global y cancelación visible≤2s; contrastar con barreras y luego con backend cifrado real en proceso nuevo. Si no se acredita, mantener ERROR y no emitir recibo ni habilitar writer. El protocolo figura en plan.md y contracts/credential-publication.md.

### Precisión histórica de clasificación

## D10 — Contraste adicional: transacción SQLite e interrupción

Consulta: 2026-11-01. Fuentes primarias: [transacciones SQLite](https://www.sqlite.org/lang_transaction.html) y [sqlite3_interrupt](https://www.sqlite.org/c3ref/interrupt.html).

**Decisión**: no proponer una migración a SQLite para dar por satisfecho FR-015. No se introduce dependencia ni se cambia cifrado.

**Motivo**: una transacción permite agrupar cambios y serializar escritores, pero no acredita por sí misma que el commit no termine después de un deadline externo. La documentación de interrupt advierte que una operación próxima a terminar puede completarse pese a la interrupción. Por tanto, ni siquiera esa primitiva permite deducir el rollback garantizado de cualquier operación ya iniciada.

**Alternativas**: comprobar generación dentro de transacción mejora la exclusión entre escritores; no elimina por sí solo la ventana entre última comprobación y finalización durable. Persistir una invalidación posterior reintroduce E/S y una frontera de caída. Un timestamp de pared no sustituye el presupuesto monotónico ni prueba cuándo quedó durable el commit. No adoptar ninguna variante sin demostrar esas fronteras.

**Conclusión acotada**: SharedPreferences, AtomicFile y una transacción SQLite con interrupción no aportan, por sus contratos públicos consultados, la garantía conjunta requerida. No se declara imposibilidad de todos los mecanismos. Repetir pruebas que hagan pasar una operación final instantánea ocultaría precisamente la ventana investigada.

**Recomendación para decisión de producto**: B es una salida implementable como diseño candidato sin prometer cancelación de una E/S final ya iniciada. Requiere aprobación expresa y revisión de especificación antes del plan: confirmación remota separada de persistencia, guardado incierto sin éxito final, registros cifrados aislados, conservación del previo y exclusión de nuevas publicaciones hasta resolver la anterior. Sigue pendiente demostrar su recuperación real; no se afirma que B esté implementada ni validada.

### Continuación de la precisión histórica

No hay un mensaje genérico admitido de petición de certificados. La única rama identificada es05 01 02 con Android None/Bonding después del desafío actual, por el flujo observado R5; otra respuesta desconocida no prueba necesidad de certificados. La tabla del contrato valida primero dominios, después refresh/rechazo y finalmente la combinación soportada, con resultados excluyentes. No se incorpora evidencia externa nueva ni se amplía el perfil.

## D11 — Persistencia incierta aprobada

**Decisión**: adoptar B tras aprobación explícita del propietario. Separar terminal de espera y resolución de publicación. FinalWriteInFlight se inicia lógicamente bajo árbitro breve, sin bloqueo durante E/S. Cancelación anterior impide inicio; posterior abandona espera sin prometer rollback.

**Motivo**: representar el resultado real de una E/S final no cancelable sin falso éxito, conservar previo y evitar escritores antiguos mediante admisión exclusiva hasta resolver.

**Diseño elegido**: registros cifrados inmutables y control cifrado versionado con actual/previo/UUID de operación/secuencia durable, usando backend existente. Recibo comprobado vinculado al resultado de commit y recuperación; caché o id numérico no bastan. La recuperación real debe demostrar control válido o previo verificable; de no poder comprobarse, pendiente sin nueva admisión.

**Alternativas**: A conserva el bloqueo investigado; SQLite no aporta por sí mismo cancelación de commit; rollback garantizado y timeout+commit son promesas rechazadas. No cambiar cifrado ni dependencias.

**Límite**: B está aprobado y el diseño descrito; aún no implementado ni validado en Android. Incertidumbre puede bloquear nuevos intentos sin tiempo máximo garantizado, permitiendo salir de pantalla. La aprobación elimina la decisión de alcance pendiente, no el gate experimental.

**Salida**: fase 0 resuelta para el contrato revisado; fase 1 lista para revisar tareas, con G-ANDROID pendiente antes de integración.
