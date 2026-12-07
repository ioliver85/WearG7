# Tareas: NEXT-02 — J-PAKE compatible y autenticación aceptada por el sensor

**Fecha**: 2026-10-30 | **Feature**: `specs/004-jpake-sensor-auth` | **Rama Git observada**: `main`
**Entrada**: [spec.md](spec.md), [plan.md](plan.md), [research.md](research.md), [data-model.md](data-model.md), [perfil criptográfico](contracts/crypto-profile.md), [contrato de autenticación](contracts/sensor-authentication.md) y [quickstart.md](quickstart.md).
**Prerrequisito normativo**: constitución 1.0.0 en `.specify/memory/constitution.md`.
**Estado**: implementación parcial; 29/111 casillas marcadas. Limpieza de candidatos catalogados implementada en JVM el 2026-11-01; recuperación/publicación completas y Android real pendientes. Componentes presentes no equivalen a requisitos completos. Sin aceptación física acreditada.

Continuidad de publicación 2026-11-01: cuatro modelos negativos nuevos y suite126
sin fallos; T075 no completada. Decisión revisable en publication-decision.md y
evidencia en validation.md. No cambian garantías ni se habilita el writer.

## Formato y convenciones

Cada tarea usa casilla pendiente, ID único y secuencial, marcador [P] cuando procede, etiqueta de historia solo en fases de historia y rutas de archivo concretas. Todas las rutas de tareas son relativas a `D:/src/WearG7`, salvo wrapper absoluto indicado para ejecutar desde cualquier contexto. Archivos nuevos propuestos no se consideran ya existentes.

[P] autoriza trabajo simultáneo únicamente después de sus prerrequisitos y con sus tareas hermanas indicadas en dependencias; no significa que puedan saltarse gates. Las tareas sin [P] se ejecutan secuencialmente dentro de su fase.

Las pruebas se incluyen porque spec.md exige validación independiente, alteraciones, errores verificables y escenarios de aceptación, y la constitución IV exige regresiones de criptografía/parsers/conexión. Para fallos reproducibles escribir y ejecutar primero la regresión, comprobar que falla por la razón esperada y pasarla con la corrección. Un error de compilación por tipo aún inexistente no es evidencia de regresión de comportamiento; introducir la frontera mínima comprobable cuando haga falta. No afirmar rojo/verde si no se ejecutó.

Las tres historias tienen P1; se ordenan US2 → US1 → US3 por dependencia técnica, conservando sus identificadores originales. US2 protege valores antes de la aceptación de US1; US3 completa integración Android y recuperación. No se promete independencia de despliegue de un cambio criptográfico incompleto: la independencia indicada es de comprobación con dobles/fixtures y cada entrega integrada conserva las garantías previas.

## Fase 1 — Preparación sobre el proyecto existente

Objetivo: fijar una base reproducible sin inicializar de nuevo app ni cambiar dependencias.

- [X] T001 Revisar código, tests y Gradle actuales frente a plan.md y registrar revisión Git, estado inicial y diferencias previstas en `specs/004-jpake-sensor-auth/validation.md`; conservar trabajo ajeno y no tratar clases existentes como trabajo nuevo.

- [X] T002 Ejecutar la base `:app:testDebugUnitTest :app:assembleDebug` con `D:/src/WearG7/gradlew.bat` y JBR compatible según `specs/004-jpake-sensor-auth/quickstart.md`; registrar resultados o bloqueo del entorno en `specs/004-jpake-sensor-auth/validation.md`, sin asumir los resultados históricos.

- [X] T003 Preparar matriz AUTO-C1..C4/A1/A2/B1/L1/S1/U1 y MAN-01..05 en `specs/004-jpake-sensor-auth/validation.md` con campos «caseId, synthetic/physical, referencia/revisión, versión app/reloj/sistema/variante no identificativa, condiciones, esperado/observado, tiempo, resultado» y regla «Solo documentación sin datos personales; versiones o condiciones desconocidas se indican, no se inventan.»; marcar todo no ejecutado como pendiente.

## Fase 2 — Fundamentos compartidos

Bloquea todas las historias. Ampliar las fronteras existentes, con regresiones antes de cada cambio reproducible. Los plazos y la publicación terminal se integran aquí como núcleo común y se ejercitan por fases en US3.

- [X] T004 Ampliar dobles de sesión/almacén y añadir reloj, RNG y controlador de bond de prueba en `app/src/test/java/com/example/wearg7/support/ConnectionFakes.kt` y `app/src/test/java/com/example/wearg7/support/AuthenticationFakes.kt`; contar suscripciones, escrituras, receptores, cierres, guardados y callbacks tardíos, usando barreras y tiempo virtual sin helpers criptográficos de producción como oráculo.

- [X] T005 Ampliar fases, categorías y resultado terminal en `app/src/main/java/com/example/wearg7/protocol/ConnectionFailure.kt` y `app/src/main/java/com/example/wearg7/protocol/G7ConnectionState.kt`; para AuthenticationFailure conservar «fase, categoría, recovery, evidencia estructural opcional» y «Sin secretos, bytes remotos ni identidad personal. La categoría no atribuye causas no probadas.»; cubrir prueba/mensaje inválido, overflow, rechazo, refresh, vía/estado no soportado, bond y almacenamiento sin convertirlos en Platform genérico; distinguir StorageTimeout y AuthenticationTimeout en Persisting. Actualizar las ramas exhaustivas de `app/src/main/java/com/example/wearg7/ui/G7UiState.kt` para conservar compilación y ausencia de falso éxito mientras se completa US1.

- [X] T006 Crear el núcleo de AuthenticationAttempt/deadline y arbitraje terminal en `app/src/main/java/com/example/wearg7/protocol/AuthenticationAttempt.kt` y extender `app/src/main/java/com/example/wearg7/protocol/ConnectionTimeouts.kt`, con tests en `app/src/test/java/com/example/wearg7/protocol/AuthenticationAttemptTest.kt`: campos «attemptId local, fase, startedAtMonotonic, deadline, terminal» y regla «Un intento activo; terminal único; deadline inmutable desde StartingJPake. No persistir id ni reloj monotónico.»; preservar 60 s iniciales, añadir 120 s auth y presupuesto restante min(5 s operación,20 s recepción,restante), sin reinicio por fragmento/fase.

- [X] T007 Introducir enrutador de sesión por fase/canal en `app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt`, sustituir el inbox ilimitado de `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt` y propagar fallos de tryEmit en `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt`; probar cola de 32 eventos, receptor previo al primer envío, overflow explícito y mensajes adelantados/duplicados en `app/src/test/java/com/example/wearg7/protocol/AuthenticationInboxTest.kt`, sin deduplicar fragmentos por igualdad de bytes.

- [X] T008 Adaptar política explícita de canal en `app/src/main/java/com/example/wearg7/bluetooth/GattPlatform.kt`, `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt` y `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt`: Authentication WRITE/INDICATE y CryptoData WRITE_NO_RESPONSE/NOTIFY, CCCD obligatorio, fragmentos hasta20 bytes y separación cancelable mínima40 ms; ampliar `app/src/test/java/com/example/wearg7/bluetooth/GattSessionTest.kt` y `app/src/test/java/com/example/wearg7/bluetooth/GattSessionRaceTest.kt` para capacidades, inicio rechazado, callback, copia de bytes y cierre; no usar fallback de modo ni interpretar callback como aceptación remota.

- [X] T009 Corregir ensamblado de entrada en `app/src/main/java/com/example/wearg7/protocol/PacketAssembler.kt` con regresiones previas en `app/src/test/java/com/example/wearg7/protocol/PacketAssemblerTest.kt`: 160 bytes exactos por ronda, rechazo de vacío/161/exceso y sobrantes, 159 bytes pendientes que fallan al vencer el plazo de fase, reset aislado por fase, sin cambiar la fragmentación válida de salida ni el parser EGV.

## Fase 3 — US2: Rechazar intercambios inválidos (P1)

Objetivo: comprobar dominio, pruebas, serialización y aleatoriedad antes de utilizar valores recibidos. Prueba independiente: AUTO-C1..C4, con esperados fijos calculados fuera del código de producción; todas las alteraciones fallan antes del siguiente envío/derivación. Este incremento es comprobable en motor aislado y todavía no autoriza éxito remoto ni entrega de la aplicación sin US1.

- [X] T010 [US2] Crear generador matemático independiente en `app/src/test/java/com/example/wearg7/support/IndependentJpakeReference.kt` y fixtures sintéticos esperados en `app/src/test/resources/jpake/next02-vectors.tsv`; añadir lector TSV de fixtures en `app/src/test/java/com/example/wearg7/support/Next02VectorFixtures.kt` sin nuevas dependencias; calcular sin G7JPake/ZeroKnowledgeProof/P256 ni sus codecs, usando aritmética/serialización separadas; incluir transcripción completa, ceros iniciales en coordenadas/r/X compartida, signo alto, r=0 como fixture algebraico de desafío controlado y dominio, hashes, R3 y clave; registrar procedimiento y fuentes fijadas en `specs/004-jpake-sensor-auth/validation.md` sin incorporar código/material externo.

- [X] T011 [P] [US2] Escribir primero casos de codificación y dominio de AUTO-C2/C3 en `app/src/test/java/com/example/wearg7/crypto/P256Test.kt` y `app/src/test/java/com/example/wearg7/crypto/PinCodecTest.kt`, consumiendo fixtures T010: puntos inválidos/no infinitos, escalares no normalizados fuera de dominio, unsigned32 con ceros/signo y cuatro cifras ASCII conservadas.

- [X] T012 [P] [US2] Escribir primero fixtures y mutaciones de prueba de AUTO-C1/C3 en `app/src/test/java/com/example/wearg7/crypto/ZeroKnowledgeProofTest.kt`: prefijos uint32BE frente a un byte, client/server, base/público/compromiso/r alterados y ecuación de igualdad; registrar fallo reproducible del prefijo actual.

- [X] T013 [P] [US2] Añadir fuente aleatoria controlada y pruebas AUTO-C4 en `app/src/test/java/com/example/wearg7/crypto/ScalarRandomnessTest.kt`: entregar 0,n,n+1 y muestras válidas; comprobar muestreo por rechazo en1..n-1 y consumo fresco en tercera ronda/nuevos intentos, sin considerar suficiente que dos salidas difieran.

- [X] T014 [P] [US2] Escribir primero transcripción independiente de R3 entrante/saliente y clave exacta AUTO-C1/C2 en `app/src/test/java/com/example/wearg7/crypto/G7JPakeTest.kt` y `app/src/test/java/com/example/wearg7/crypto/SharedKeyDeriverTest.kt`, incluyendo X compartida con cero inicial y rechazo de bases/punto compartido degenerados.

- [X] T015 [US2] Corregir únicamente diferencias de dominio y aleatoriedad en `app/src/main/java/com/example/wearg7/crypto/P256.kt` y validación ASCII en `app/src/main/java/com/example/wearg7/crypto/PinCodec.kt`; rechazar valores recibidos fuera de dominio antes de normalizar, permitir r=0 si verifica y generar secretos/nonces uniformes1..n-1 por rechazo; pasar T011/T013.

- [X] T016 [US2] Corregir hash y validación de prueba en `app/src/main/java/com/example/wearg7/crypto/ZeroKnowledgeProof.kt` según `specs/004-jpake-sensor-auth/contracts/crypto-profile.md`: cuatro items con longitud uint32BE, puntos sin comprimir65, identidad fija de rol y comparación de igualdad; pasar T012 sin adoptar el booleano invertido de la referencia nativa.

- [X] T017 [US2] Retirar nonce fijo de producción y definir bases/identidades de R3 en `app/src/main/java/com/example/wearg7/crypto/G7JPake.kt`: entrante S1+L1+L2 con server, saliente L1+S1+S2 con client, prueba con aleatoriedad fresca e inyectable solo para tests; pasar T013/T014 y revisar ausencia de rutas con material efímero constante.

- [X] T018 [US2] Contrastar `app/src/main/java/com/example/wearg7/crypto/SharedKeyDeriver.kt` contra T014 y conservar su implementación si ya coincide: primeros16 de SHA256(X(K)32) sin quitar ceros; añadir rechazo del punto compartido inválido donde corresponda y dejar evidencia byte a byte en `specs/004-jpake-sensor-auth/validation.md`, sin reimplementar una utilidad correcta.

- [ ] T019 [US2] Introducir ValidatedRound y ProvisionalSessionMaterial en `app/src/main/java/com/example/wearg7/protocol/ValidatedRound.kt` y `app/src/main/java/com/example/wearg7/protocol/ProvisionalSessionMaterial.kt`: campos «ronda 1..3, publicPoint, proofPoint, response, peerId, validación» y «Solo se construye tras longitud/dominio/identidad/ecuación correctos; asociada a un intento. R3 conserva contexto de bases.»; material con «escalares, código en memoria, rondas, punto compartido, clave candidata de 16 bytes, token local8» y «Nunca pasa a CredentialWriter; no logs/toString de contenido; descartar al terminar y limpiar buffers mutables cuando sea posible.».

- [X] T020 [US2] Ejecutar las pruebas criptográficas independientes T011..T014 y sus correcciones T015..T019 con `D:/src/WearG7/gradlew.bat`; registrar esperado/observado, rojo/verde real y resolución de discrepancias de UNC-02/03/07 en `specs/004-jpake-sensor-auth/validation.md`; gate obligatorio para T021: no integrar mientras exista una discrepancia ni sustituir esperados por salidas de producción.

- [X] T021 [US2] Conectar la validación de R1/R2/R3 antes de usar valores o enviar la ronda local siguiente en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`; sustituir la transcripción autoconsistente inválida y añadir prueba alterada por cada ronda en `app/src/test/java/com/example/wearg7/protocol/G7PairingEngineTest.kt`, comprobando cero derivación/envíos posteriores/guardados tras rechazo y descarte provisional; no etiquetar clave local como aceptación.

## Fase 4 — US1: Confiar en la autenticación anunciada (P1)

Objetivo: completar prueba AES, estado remoto y requisitos de vínculo antes de guardar/anunciar éxito. Prueba independiente: extremo sintético con clave esperada independiente y BondController controlado; AUTO-A1/A2/S1/U1 exige éxito solo en combinaciones permitidas y cero éxito/guardado en las demás. El extremo físico depende de US3 y de las tareas MAN finales.

- [X] T022 [P] [US1] Escribir pruebas de framing/fase de `app/src/test/java/com/example/wearg7/protocol/AuthMessageCodecTest.kt`: tamaños exactos10/17/9/3, 03/05, mensajes bond06 19/FF 06 01/06 00, truncados, extensiones, estado05 adelantado y entradas desconocidas; nunca producir auth/bond por defecto tras parse fallido.

- [ ] T023 [P] [US1] Ampliar primero `app/src/test/java/com/example/wearg7/crypto/AesChallengeTest.kt` con esperado independiente de AES8, clave16/token8/respuesta8, token/clave/respuesta alterados y longitud inválida; exigir que un hash remoto inválido impida responder04.

- [X] T024 [P] [US1] Crear pruebas exhaustivas de la tabla estado remoto×estado Android en `app/src/test/java/com/example/wearg7/protocol/RemoteAcceptancePolicyTest.kt`, con 05 01 01/02, None/Bonding/Bonded, bond3, auth0, desconocidos, certificados bloqueados y bond-ready fuera de ventana; ninguna escritura o vínculo aislado acredita aceptación. Aplicar la precedencia framing/fase→dominio→refresh→rechazo→rama permitida; cubrir las24 combinaciones válidas auth×bond×Android y los casos05 00 03,05 FF 03,05 00 FF con un único resultado; 05 01 00 y mensajes desconocidos no se clasifican como certificados.

- [ ] T025 [P] [US1] Crear regresiones de confianza y reemplazo fallido en `app/src/test/java/com/example/wearg7/storage/CredentialStoreTest.kt` usando frontera de persistencia comprobable: vacío, legado sin marca, registro confirmado, fallo antes/durante reemplazo y recarga; no elevar confianza al migrar ni destruir registro previo ante fallo. Añadir escritor retenido durante5s y hasta deadlineAuth, invalidación por generación y recuperación tras reinicio; una operación abandonada no puede activar su candidato ni sustituir el registro del siguiente intento.

- [ ] T026 [US1] Crear tipos RemoteKeyProof, RemoteAcceptance y AuthenticatedSessionResult en `app/src/main/java/com/example/wearg7/protocol/AuthenticatedSessionResult.kt`: campos «attemptId, tokenCheckPassed, momento de comprobación» y «No contiene bytes para UI; solo válido tras verificar AES del token fresco del intento.»; aceptación con «attemptId, authStatus, bondStatus, policyBranch, receiptPhase» y «Solo desde mensaje válido posterior al desafío respondido; no crear desde callback de escritura.»; resultado con «credencial candidata, RemoteKeyProof, RemoteAcceptance, bondSatisfied» y «Construcción restringida al coordinador que ha comprobado toda la política; dato interno, no registrable.».

- [ ] T027 [US1] Implementar codec puro en `app/src/main/java/com/example/wearg7/protocol/AuthMessageCodec.kt` y órdenes de autenticación en `app/src/main/java/com/example/wearg7/protocol/G7Commands.kt`, pasando T022: validar cabecera/tamaño/fase antes de acceso, token fresco por intento y rechazo explícito de extensión/variante desconocida; sin comandos para datos ni certificados inventados.

- [X] T028 [US1] Completar guardias de longitud y comparación constante en `app/src/main/java/com/example/wearg7/crypto/AesChallenge.kt` conservando AES8 existente y pasar T023; no introducir algoritmos alternativos, guardar tokens ni registrar bytes.

- [X] T029 [US1] Definir puerto BondController y sus estados en `app/src/main/java/com/example/wearg7/bluetooth/BondController.kt`, conectado mediante `app/src/main/java/com/example/wearg7/bluetooth/ConnectionPorts.kt`; para BondRequirement conservar «NotRequired, ExistingRequired, AwaitingReady, Required» y «Derivado de tabla de protocolo y estado Android; no del nombre publicitario.»; para BondObservation conservar «target interno, attemptId, None/Bonding/Bonded, initiatedByAttempt» y «Receptor por intento, dispositivo y generación filtrados. None no demuestra por sí solo rechazo humano.»; usar doble controlado hasta integrar adaptador US3.

- [ ] T030 [US1] Implementar `app/src/main/java/com/example/wearg7/protocol/RemoteAcceptancePolicy.kt` pasando T024 y produciendo solo resultado T026 con prueba AES actual, respuesta04 completada, estado05 permitido y bond satisfecho; marcar certificados/variantes como UnsupportedAuthenticationPath y estado inconsistente/desconocido con causa propia, sin borrar vínculos ni copiar material fijo. Usar solo el desencadenante de certificados05 01 02 con Android None/Bonding en la fase correcta; distinguir CertificatesBranchUnavailable (rama de referenciaR5) de UnsupportedRemoteStatus/UnexpectedMessage, sin reconocer un opcode de certificados ni diagnosticarlo desde bytes desconocidos.

- [X] T031 [US1] Versionar CredentialRecord y confianza en `app/src/main/java/com/example/wearg7/storage/G7Credentials.kt`: «schemaVersion=2, trust, clave16, dirección/nombre existentes» y «En almacén cifrado; trust=RemoteAccepted solo para resultados confirmados. Ausencia de versión/marca → LegacyUnconfirmed.»; conservar campos anteriores, validar longitud de clave y no habilitar atajo de load().

- [ ] T032 [US1] Preparar en `app/src/main/java/com/example/wearg7/storage/CredentialWriter.kt` y `app/src/main/java/com/example/wearg7/storage/CredentialStore.kt` el writer confirmado con recibo verificable, preparación separada del registro anterior y publicación cercada por attemptId/generación según `specs/004-jpake-sensor-auth/contracts/sensor-authentication.md`; usar min(deadlineAuth,inicioPersistencia+5s), invalidación por cancelación/timeout y recuperación sin activar candidatos tardíos. Probar T025 con backend cifrado real en la sonda T033 antes de habilitar el writer; si no se demuestra preservación/publicación cercada, dejar el gate T032/T033 bloqueado y documentar/revisar el mecanismo sin relajar FR-007/008/010. Preparar la nueva vía sin sustituir aún la firma vigente: la sustitución de firmas se integra atómicamente con T034/T035.

- [ ] T033 [US1] Preparar sonda debug de almacenamiento real con datos sintéticos y espacio cifrado aislado en `app/src/debug/java/com/example/wearg7/storage/CredentialStoreProbe.kt`, activación de prueba en `app/src/debug/AndroidManifest.xml` y guía en `specs/004-jpake-sensor-auth/quickstart.md`; ejercitar guardado/recarga/legado/fallo inyectado/reinicio conservando registro previo con CredentialStore real, sin acceder al almacén personal ni añadir dependencias o exponer la sonda en release; registrar solo PASS/FAIL estructural. Incluir barreras de preparación/publicación, timeout/cancelación y reinicio. Después de implementar T032, ejecutar la sonda en un dispositivo/emulador autorizado si es necesario para probar el backend real; sin ese entorno el gate T033 permanece pendiente y no se habilita la nueva vía.

- [ ] T034 [US1] Extender `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt` con token fresco, validación AES, respuesta04, espera05 y política T030; devolver AuthenticatedSessionResult, mantener sesión viva después de R3 y gestionar salida de vía bloqueada; adaptar el extremo de `app/src/test/java/com/example/wearg7/protocol/G7PairingEngineTest.kt` para comprobar el intercambio real completo y no solo longitud de clave. Aplicar el cambio de firma junto con T035 como un único incremento compilable, sin ejecutar la validación de US1 a mitad de la migración.

- [ ] T035 [US1] Actualizar `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt` para aceptar solo retorno confirmado del intento activo, arbitrar con T006 plazo/cancelación/autorización de persistencia y publicar éxito únicamente tras guardado comprobado; actualizar sus llamadores en `app/src/main/java/com/example/wearg7/MainViewModel.kt` y dobles de `app/src/test/java/com/example/wearg7/support/ConnectionFakes.kt`, conservando cierre, admisión sin cola y legado no confirmado. En el mismo incremento T034/T035 migrar todas las firmas, lambdas de CredentialWriter, helpers y expectativas heredadas de G7Credentials/LocalKeyReady en `app/src/test/java/com/example/wearg7/protocol/ConnectionAttemptTest.kt`, `app/src/test/java/com/example/wearg7/protocol/ConnectionAdmissionTest.kt`, `app/src/test/java/com/example/wearg7/protocol/G7PairingEngineTest.kt` y sus consumidores restantes localizados mediante búsqueda; conservar las regresiones anteriores. Compilar todo testDebugUnitTest y pasar las regresiones migradas antes de T037. Persisting continúa cancelable y bajo deadline; solo el recibo vigente permite publicar éxito.

- [ ] T036 [US1] Mapear fases y aceptación real en `app/src/main/java/com/example/wearg7/ui/G7UiState.kt` y actualizar `app/src/test/java/com/example/wearg7/ui/G7UiStateTest.kt`: clave local nunca es éxito, aceptación no significa glucosa ni conexión permanente; conservar entrada/permisos y mensajes españoles, sin nombres/direcciones/bytes del sensor.

- [ ] T037 [US1] Ejecutar integración AUTO-A1/A2/S1/U1 con extremo independiente y controlador de vínculo en `app/src/test/java/com/example/wearg7/protocol/AuthenticationAcceptanceTest.kt`: estado permitido→un guardado/un éxito/cierre; rechazo, token inválido,05 adelantado,solo bond,certificados,legado y fallo de escritura→cero éxito, sin reemplazo indebido; registrar evidencia en `specs/004-jpake-sensor-auth/validation.md` sin afirmar hardware.

## Fase 5 — US3: Terminar y recuperarse con una causa comprensible (P1)

Objetivo: conectar bonding real y garantizar plazos, cancelación y recuperación en cada fase. Prueba independiente: AUTO-B1/L1/U1 con señales y reloj controlados; resultado único, recursos liberados, cancelación visible≤2s y diez reintentos sin acumulación.

- [ ] T038 [P] [US3] Escribir primero casos del adaptador de bond en `app/src/test/java/com/example/wearg7/bluetooth/G7BondManagerTest.kt` con frontera Android comprobable: registro previo a lectura/inicio, carrera antes de retorno, None/Bonding/Bonded, createBond true/false, permisos revocados, objetivo distinto, evento tardío y desregistro único; true no es bond completado.

- [ ] T039 [P] [US3] Escribir regresiones de plazo y arbitraje en `app/src/test/java/com/example/wearg7/protocol/AuthenticationLifecycleTest.kt`: fronteras60/120s, recepción20s/escritura5s, fragmentos sin renovación, aceptación simultánea con timeout/cancelación y autorización de persistencia, resultado único y sin guardado si gana cancelación. Añadir cancelación con writer retenido, límite local5s, guardado iniciado a119s/vencido a120s y recibo antiguo entregado durante otro intento; comprobar cero activaciones tardías y conservación/recarga del registro previo.

- [ ] T040 [P] [US3] Escribir pruebas de mensajes de cada categoría/recuperación y cancelación voluntaria en `app/src/test/java/com/example/wearg7/ui/AuthenticationRecoveryTest.kt`: fase y causa conocida/desconocida, no atribuir PIN/rechazo humano sin evidencia, errores de almacenamiento/overflow/certificados y retorno editable sin reconexión automática.

- [ ] T041 [US3] Convertir `app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt` en adaptador de BondController con frontera de plataforma en `app/src/main/java/com/example/wearg7/bluetooth/BondPlatform.kt`; registrar ACTION_BOND_STATE_CHANGED antes de consultar/iniciar, filtrar objetivo/generación y esperar Bonded; createBond público API30–36 y LE/cancelBondProcess con guardia API37; cancelar solo proceso iniciado por el intento y retirar receptor una vez, sin reflexión/unbond/autoaceptar; pasar T038.

- [ ] T042 [US3] Inyectar adaptador real de bonding a la sesión/motor mediante `app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt`, `app/src/main/java/com/example/wearg7/bluetooth/ConnectionPorts.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt`, sin exponer BluetoothDevice a criptografía ni tratar cierre GATT como reversión del vínculo; preservar permisos de NEXT-01.

- [ ] T043 [US3] Integrar budget T006 en cada fase de `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`, `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt` y `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt`: iniciar120s al aceptar StartingJPake sin ampliar60s previos, operaciones/recepción min(límite,restante), espera humana dentro de plazo y vencimiento con fase precisa; pasar T039 sin aumentar límites para ocultar fallos. Incluir Persisting y su deadline min(global,inicio+5s); autorización de guardado no es terminal ni desarma cancelación/deadline. Fase y causa distinguen StorageFailure, StorageTimeout y AuthenticationTimeout.

- [X] T044 [US3] Extender el patrón de cómputo cancelable de `app/src/main/java/com/example/wearg7/protocol/SessionPreparation.kt` a verificación/R3/derivación en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`; ampliar `app/src/test/java/com/example/wearg7/protocol/SessionPreparationTest.kt` con cálculo retenido no cooperativo, abandono temprano, descarte de resultado tardío y capacidad uno/sin cola, sin bloquear UI ni multiplicar trabajadores.

- [ ] T045 [US3] Coordinar bond-ready, espera de Bonded y llegada de05 sin bloquear el enrutador en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt` y `app/src/main/java/com/example/wearg7/protocol/RemoteAcceptancePolicy.kt`; probar en `app/src/test/java/com/example/wearg7/protocol/BondAcceptanceRaceTest.kt` que aceptación antes/después de Bonded respeta la tabla, no duplica createBond ni reutiliza aceptación previa, y falla si la vía exige certificados.

- [ ] T046 [US3] Completar limpieza por fase y prioridad de cancelación voluntaria en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`, `app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt` y `app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt`; pasar T039 con cierre idempotente de GATT/receptor/inbox/temporizadores, descarte provisional y eventos antiguos que no pueden revivir resultado o siguiente intento.

- [ ] T047 [US3] Integrar textos y acciones T040 en `app/src/main/java/com/example/wearg7/protocol/ConnectionFailure.kt`, `app/src/main/java/com/example/wearg7/ui/G7UiState.kt`, `app/src/main/java/com/example/wearg7/ui/ConnectionScreen.kt` y `app/src/main/java/com/example/wearg7/MainViewModel.kt`; conservar control48dp/desplazamiento y cancelar durante bonding/confirmación, sin reintentar automáticamente ni navegar a glucosa.

- [ ] T048 [US3] Limitar diagnóstico del recorrido en `app/src/main/java/com/example/wearg7/logging/G7Logger.kt` y llamadas de `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`: solo fase/categoría/tiempos, sin PIN, clave,token,puntos,identidad o tramas; revisar toString de material/credenciales y evitar nuevas exportaciones; ampliar prueba de mapeo en `app/src/test/java/com/example/wearg7/ui/AuthenticationRecoveryTest.kt`.

- [ ] T049 [US3] Ampliar `app/src/test/java/com/example/wearg7/protocol/ConnectionAttemptTest.kt` y `app/src/test/java/com/example/wearg7/protocol/ConnectionAdmissionTest.kt` con cancelación/desconexión en todas las fases nuevas, callbacks del intento anterior durante el siguiente, lifecycle/salida y diez ciclos con cálculo/bond retenido; comprobar cero acumulación, cierre único y plazo/guardado/terminal; no usar ids locales para afirmar correlación remota inexistente. La migración de firmas y expectativas anteriores se completa en T035; esta tarea añade solo los nuevos casos de lifecycle/carreras, sin posponer aquí arreglos necesarios para compilar T037.

- [ ] T050 [US3] Ejecutar AUTO-B1/L1/U1 y regresiones NEXT-01 mediante `D:/src/WearG7/gradlew.bat`, incluyendo T038..T049; registrar en `specs/004-jpake-sensor-auth/validation.md` qué garantiza el doble y qué falta en Android real, especialmente cancelación del bonding SO en API30–36 y eventos tardíos; no declarar pasada una comprobación no ejecutada.

## Fase 6 — Verificación transversal y aceptación física

La entrega exige separar implementación, pruebas sintéticas y ensayo real. Las tareas físicas no se marcan completas por un APK o un doble: si falta hardware o una variante no es alcanzable, conservar pendiente y explicar el motivo.

- [ ] T051 Ejecutar suite completa y empaquetado con `D:/src/WearG7/gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain`; comprobar informes de `app/build/test-results/testDebugUnitTest/` y APK, y registrar comandos, resultados, advertencias y límites en `specs/004-jpake-sensor-auth/validation.md`, sin instalar/publicar como efecto del build.

- [ ] T052 Revisar diff, privacidad, ausencia de material fijo y cambios fuera de alcance de `app/src/main/`, `app/src/test/`, `app/src/debug/` y `app/build.gradle.kts`; ejecutar diff --check y documentar en `specs/004-jpake-sensor-auth/validation.md` que UUID/filtro de selección/EGV/servicio autónomo y versiones ajenas al cambio se conservan, sin copiar secretos ni registros personales.

- [ ] T053 Ejecutar MAN-01 con reloj elegido y sensor real según `specs/004-jpake-sensor-auth/quickstart.md`, comprobando primero las garantías iniciales pendientes de NEXT-01 y midiendo desde StartingJPake; registrar en `specs/004-jpake-sensor-auth/validation.md` aceptación remota comprobada o error de autenticación verificable, versiones y condiciones no identificativas; un fallo anterior a J-PAKE no acredita el ensayo de autenticación y ausencia de hardware deja SC-004 pendiente.

- [ ] T054 Ejecutar MAN-02/MAN-03 para vínculo existente/nuevo y rama de certificados/variante cuando sean alcanzables, según `specs/004-jpake-sensor-auth/quickstart.md`; registrar en `specs/004-jpake-sensor-auth/validation.md` aceptación exigida además de Bonded, diálogo manejado por usuario, limitación de certificados y ramas no ensayadas; no alterar sensor ni copiar material para forzar un camino.

- [ ] T055 Ejecutar MAN-04 de cancelación en rondas/confirmación/bonding, desconexión y diez ciclos siguiendo `specs/004-jpake-sensor-auth/quickstart.md`; medir recuperación≤2s y anotar eventos de vínculo SO posteriores en `specs/004-jpake-sensor-auth/validation.md`, sin tratar esos eventos como aceptación del intento cancelado.

- [ ] T056 Ejecutar MAN-05 en tamaños redondos192/227dp y condiciones API30/API31+ disponibles, y ejecutar la sonda real de almacenamiento T033 conforme a `specs/004-jpake-sensor-auth/quickstart.md`; registrar legibilidad, controles48dp, causas/recuperación y preservación cifrada en `specs/004-jpake-sensor-auth/validation.md`; mantener pendientes los dispositivos/variantes no comprobados y no usar el almacén personal para pruebas destructivas.

- [ ] T057 Revisar cobertura FR-001..014/SC-001..005 y constitución I..V en `specs/004-jpake-sensor-auth/validation.md`, actualizar `specs/004-jpake-sensor-auth/quickstart.md` con comandos realmente válidos y cerrar solo con evidencia; distinguir ensayo real terminado con error de interoperabilidad acreditada, conservar incertidumbres/bloqueos y tareas físicas pendientes y no crear commit, remoto ni publicación sin instrucción.

## Dependencias y orden de ejecución

```text
T001 → T002 → T003
  → T004 → T005 → T006 → T007 → T008 → T009
  → US2: T010 → {T011,T012,T013,T014} → T015 → T016 → T017 → T018 → T019 → T020[gate] → T021
  → US1: {T022,T023,T024,T025} → T026 → T027 → T028 → T029 → T030 → T031 → T032 → T033[gate real] → {T034+T035 incremento atómico} → T036 → T037
  → US3: {T038,T039,T040} → T041 → T042 → T043 → T044 → T045 → T046 → T047 → T048 → T049 → T050
  → T051 → T052 → {T053,T054,T055,T056} → T057
```

Las llaves indican candidatas simultáneas, no nuevos agentes obligatorios. Dentro de las llaves finales no se usa [P]: las comprobaciones comparten reloj/sensor y validation.md y se coordinan de forma secuencial para evitar interferencias y conflictos de evidencia.

- Fundamentos T004..T009 requieren preparación T001..T003 y bloquean las tres historias.
- T011..T014 requieren fixtures T010 completos y son archivos distintos; T015..T020 corrigen y verifican esas pruebas en secuencia. Si fixtures/reference discrepan, no marcar T020 ni avanzar a T021: investigar, registrar discrepancia y corregir contrato/plan con evidencia antes de integrar.
- US1 requiere US2 validada. T032/T033 forman un gate de almacenamiento: T032 implementa y verifica la vía aislada con dobles; T033 prepara/ejecuta la sonda, prueba publicación cercada/preservación con almacenamiento cifrado real y cierra el gate previo a T035. T034/T035 migran motor, máquina y todos sus tests como incremento compilable; T037 no depende de T049 para compilar. Un doble de vínculo no acredita el adaptador Android. Si falta entorno para la sonda, conservar pendiente este gate sin reemplazarlo por un doble.
- US3 requiere US1; T041 implementa la plataforma de T029 y T042 la conecta. T045 garantiza que esperar bonding no impida recibir05. No habilitar un atajo de certificados para superar un ensayo.
- Cada tarea de implementación requiere las pruebas previas de su área. Hasta completar T050 no se considera lista la entrega integrada; no reducir MVP omitiendo verificación o terminación.
- T051/T052 bloquean instalación/ensayo físico. T053..T056 requieren dispositivo/condiciones de su caso y procedimiento de quickstart; si una falta, continuar la documentación y otras verificaciones posibles, manteniendo la tarea pendiente.
- T057 puede recibir un informe intermedio con pendientes, pero no cerrar la feature como completada mientras falten verificaciones requeridas. Sin hardware no se cumple SC-004. Un error anterior a autenticación no reemplaza una prueba de autenticación real.

## Oportunidades de ejecución en paralelo

| Historia | Prerrequisito | Tareas independientes y archivos separados |
| --- | --- | --- |
| US2 | T010 | T011 dominios/codecs; T012 hash/prueba; T013 RNG; T014 R3/clave. |
| US1 | T021 | T022 codec; T023 AES; T024 tabla; T025 almacén. |
| US3 | T037 | T038 bond Android; T039 plazo/carreras; T040 mensajes/recuperación. |

Ejemplo US2: preparar en paralelo los tests de `crypto/P256Test.kt` y `crypto/ZeroKnowledgeProofTest.kt` tras generar fixtures; integrar correcciones secuencialmente desde T015.
Ejemplo US1: preparar `protocol/AuthMessageCodecTest.kt` y `storage/CredentialStoreTest.kt` simultáneamente sin tocar sus implementaciones hasta tener las fronteras necesarias.
Ejemplo US3: preparar `bluetooth/G7BondManagerTest.kt` y `protocol/AuthenticationLifecycleTest.kt` con los dobles ya disponibles, sin editar a la vez G7StateMachine.
No paralelizar tareas que editen el mismo archivo, aunque pertenezcan a historias distintas; no inferir autorización para incorporar código externo o publicar por trabajar simultáneamente.

## Criterios independientes por historia

| Historia | Casos | Criterio de aceptación del incremento |
| --- | --- | --- |
| US2 | AUTO-C1..C4, T020/T021 | Bytes/hash/R3/clave coinciden con esperados independientes; pruebas alteradas, dominios inválidos y mensajes incompletos fallan antes del uso; RNG fresco y sin nonce fijo. |
| US1 | AUTO-A1/A2/S1/U1, T037 | Solo prueba AES actual + estado remoto permitido + vínculo satisfecho construye resultado; guardado comprobado antes de éxito; legado/fallo/rechazo/certificados nunca producen éxito ni reemplazo indebido. |
| US3 | AUTO-B1/L1/U1, T050 | Bond público asíncrono, recepción concurrente de estado, resultado único, tiempos60/120/20/5s, cancelación≤2s, recursos liberados y diez ciclos sin acumulación, con causas/acciones comprensibles. |

El hardware complementa estas pruebas: T053 confirma aceptación real o error verificable; T054..T056 contrastan ramas disponibles, ciclo de vida, UX y almacenamiento real. Se documenta lo no alcanzado. No se afirma que un PASS de doble equivalga al comportamiento de Android/sensor.

## Trazabilidad de requisitos y criterios

| Requisito | Tareas principales |
| --- | --- |
| FR-001 | T010..T021 |
| FR-002 | T010..T012, T014..T020 |
| FR-003 | T013,T015,T017,T020 |
| FR-004 | T022..T030,T034..T037 |
| FR-005 | T024,T029,T030,T038,T041,T042,T045,T054 |
| FR-006 | T005,T026,T035,T036,T040,T047 |
| FR-007 | T006,T032,T033,T039,T043,T050,T053 |
| FR-008 | T007..T009,T032,T033,T039,T041..T046,T049,T055 |
| FR-009 | T005,T024,T030,T040,T047,T048,T056 |
| FR-010 | T019,T025,T026,T031..T035,T037,T056 |
| FR-011 | T003,T019,T026,T048,T052,T056,T057 |
| FR-012 | T024,T030,T034,T037,T054 |
| FR-013 | T001,T002,T036,T042,T047,T049..T052 |
| FR-014 | T003,T020,T037,T050..T057 |

SC-001: T024,T037,T045,T049; SC-002: T010..T021,T022..T024; SC-003: T006,T039,T043..T046,T049,T053,T055; SC-004: T053 y, si la ruta se alcanza, T054; SC-005: T040,T047,T048,T052,T056. El mapa indica dónde comprobar cada criterio, no que ya se haya cumplido.

## Estrategia de implementación incremental y MVP

1. Preparación/fundamentos sobre el código existente; no scaffolding, migración de stack ni nueva biblioteca.
2. US2 con oráculo independiente y gate criptográfico ejecutado; solo entonces integrar validación en el motor.
3. US1 completa confirmación y confianza con dobles de vínculo. Permite demostrar el comportamiento de aceptación sin esperar al hardware, pero no acredita interoperabilidad ni constituye por sí sola una entrega final.
4. US3 conecta Android y cierra las garantías de recuperación. Mantener los límites y la privacidad desde los fundamentos, sin acumular deuda que permita falso éxito.
5. Ejecutar verificación completa y ensayo físico sin reintentos automáticos ni datos personales en el repo.

**MVP sugerido**: una única ruta de autenticación del perfil candidato con comprobación de pruebas, confirmación remota, vínculo cuando sea alcanzable y salida de error verificable para vías bloqueadas; incluye fundamentos + US2 + US1 + US3 y la aceptación física correspondiente. No hay un MVP seguro de éxito remoto que omita US2 o la terminación de US3. Excluir glucosa/4E, histórico, reconexión autónoma, multisensor, nube, material de firma no autorizado y publicación.

## Resumen y validación del documento

57 tareas: preparación3, fundamentos6, US2=12, US1=16, US3=13 y verificación transversal7. Once tareas de pruebas con [P], en tres grupos sin conflictos de archivos tras sus gates. Estado actualizado en las casillas, con ID T001..T057 sin duplicados, etiqueta de historia en las fases correspondientes y ruta concreta.

Sin hooks before_tasks/after_tasks: `.specify/extensions.yml` ausente al generar y revisar. El análisis y las correcciones aprobadas precedieron esta ejecución. La continuación depende del gate T032/T033; este documento no autoriza publicación ni da por pasadas pruebas pendientes.

## Estado de ejecución — 2026-10-30

30/57 tareas completadas: T001..T024 y T026..T031. T025 permanece parcial:
confianza/metadata comprobadas; reemplazo y recuperación real sin acreditar.
T032/T033 no superan todavía el gate de publicación cercada; no se habilita el
writer nuevo ni se ejecuta la integración dependiente T034/T035. El análisis y
la propuesta de decisión están en [storage-gate.md](storage-gate.md).

Ver validation.md:94 pruebas JVM sin fallos/errores, BUILD SUCCESSFUL y APK debug.
Ese resultado no implica autenticación remota integrada ni aceptación física.
No se ha ejecutado ninguna tarea MAN ni instalado el APK en reloj/sensor.

## Phase 7: Convergence

Evaluación de 2026-10-30 tras implementación parcial. Única modificación de esta
pasada: este apéndice; texto y casillas previos conservados. Intención normativa:
spec.md, plan.md, T001..T057 y constitución1.0.0. La propuesta de separar aceptación
y persistencia NO está aprobada y no sustituye el contrato vigente.

Inventario revisado: FR-001..014; SC-001..005; US1/AC1..4, US2/AC1..3,
US3/AC1..4; seis casos límite; las57 tareas independientemente de sus casillas;
cinco principios constitucionales. Doce decisiones del plan: stack/alcance,
gate criptográfico, resultado confirmado, AES/tabla cerrada, inbox acotado,
política GATT, adaptador de vínculo, publicación cifrada cercada, plazos/cancelación,
trabajador único, UI/diagnósticos y evidencia sintética/física.

Hallazgos:4 missing,9 partial,1 contradicts,0 unrequested;3 CRITICAL,9 HIGH,
2 MEDIUM. No se observa una violación constitucional adicional demostrada.
Evaluación del código/pruebas presentes, sin comparación Git ni historial;
no se ejecutaron Gradle ni pruebas físicas en esta pasada documental.

Estas tareas completan trabajo anterior; sus referencias no autorizan duplicar
implementación ya satisfecha al ejecutarlas. Los IDs siguen gravedad, conservando
dependencias: T061/T062 cierran T025/T032/T033 antes de habilitar writer e integrar
T058/T060 (T034/T035 atómicamente). Preparar regresiones antes de las correcciones.
T063..T068 completan garantías de integración. T069 requiere T051/T052 y hardware;
ausencia de entorno deja pendientes sin sustituir evidencia real por dobles.

- [ ] T058 CRITICAL [F01] Completar T023/T026/T027/T030/T034/T035/T037 en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`, `AuthenticatedSessionResult.kt` y pruebas del motor: token8 fresco,02→03/AES válido→04 realmente completado→05 permitido; restringir el resultado al coordinador del intento activo. Una etiqueta AuthPhase.Acceptance no prueba que04 se haya enviado. Mantener sesión viva, devolver resultado confirmado y probar hash inválido→cero04,05 adelantado, rechazo, refresh y rama exacta de certificados. Evidencia: el motor retorna G7Credentials tras R3; los componentes de aceptación no se invocan. Integrar atómicamente con T060 después de T061/T062. per FR-004/012,US1/AC1/AC3/AC4,plan: confirmación y resultado remoto (missing)

- [ ] T059 CRITICAL [F02] Completar T038/T041/T042/T045 en `app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt`, `BondPlatform.kt`, `G7GattClient.kt`, `ConnectionPorts.kt` y pruebas `G7BondManagerTest.kt`/`BondAcceptanceRaceTest.kt`: receptor previo a consulta/inicio, filtro objetivo/generación, vínculo existente, resultado Bonded comprobado, permisos/guardias API y desregistro único; coordinar05 concurrentemente. Evidencia: manager solo consulta bondState y las sesiones heredan bondController=null. No reflexión/unbond/autoaceptación/material fijo; cancelar solo vínculo iniciado por el intento. per FR-005/008/012,US3/AC1,plan: adaptador BondController (missing)

- [ ] T060 CRITICAL [F03] Impedir en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt` y `storage/CredentialWriter.kt` guardar clave provisional o reemplazar registro previo sin aceptación: solo resultado confirmado de generación activa y recibo durable vigente autoriza éxito. Evidencia: pair devuelve G7Credentials y se invoca save antes de aceptación; apply sustituye entradas anteriores y elimina metadata de confianza. Completar T019/T031/T035 con firmas y todos los consumidores/tests LocalKeyReady migrados junto a T058 en incremento compilable, tras T061/T062; sin vía paralela de guardado provisional ni elevación del legado. per FR-010,US1/AC2,caso límite: credenciales anteriores (contradicts)

- [ ] T061 HIGH [F04] Completar T025/T032 en `app/src/main/java/com/example/wearg7/storage/CredentialWriter.kt`, `CredentialStore.kt` y `app/src/test/java/com/example/wearg7/storage/CredentialStoreTest.kt`: preparación aislada, publicación cifrada condicionada por generación/cancelación y min(deadlineAuth,inicioPersistencia+5s), recibo y recuperación preservando registro previo. Evidencia: writer save(Unit), pruebas limitadas a metadata; contraejemplo de espera cancelada no implementa backend seguro. Probar escritor retenido, fallo antes/durante reemplazo, recibo antiguo durante nuevo intento, recarga/reinicio sin activar candidatos abandonados. Demostrar mecanismo en T062 antes de habilitarlo; si no se acredita, revisar mecanismo manteniendo gate y garantías, sin aplicar propuesta no aprobada. per FR-007/008/010,SC-003,plan: almacenamiento y corrección A1 (partial)

- [ ] T062 HIGH [F05] Crear y ejecutar T033 en `app/src/debug/java/com/example/wearg7/storage/CredentialStoreProbe.kt`, manifiesto debug y `specs/004-jpake-sensor-auth/quickstart.md`: espacio cifrado sintético aislado, barreras de preparación/publicación, guardado/recarga/legado/fallo/timeout/cancelación/reinicio y preservación previa; sin exposición en release. Evidencia: app/src/debug y la sonda no existen. Tras T061, probar en dispositivo/emulador autorizado y registrar PASS/FAIL estructural en validation.md; sin entorno mantener gate pendiente, no sustituir por dobles. per FR-007/008/010,plan: gate backend real,T033/T056 (missing)

- [ ] T063 HIGH [F06] Completar T006/T039/T043/T046 conectando `app/src/main/java/com/example/wearg7/protocol/AuthenticationAttempt.kt`, `G7StateMachine.kt`, `G7PairingEngine.kt` y `bluetooth/GattSession.kt`:120s desde StartingJPake, recepción≤20s, operación≤5s y Persisting≤min(global,inicio+5s), sin renovar por fase/fragmento y con terminal único/cancelación. Evidencia: watchdog inicial se cancela al comenzar J-PAKE y AuthenticationAttempt no tiene consumidores productivos. En remainingMs usar una sola lectura monotónica para comprobar/calcular, sin presupuesto positivo al cruzar deadline entre lecturas; probar esa frontera y carreras aceptación-timeout-cancelación-writer. per FR-007/008,SC-003,US3/AC2/AC3,plan: presupuesto temporal (partial)

- [X] T064 HIGH [F07] Completar T044 en `app/src/main/java/com/example/wearg7/protocol/SessionPreparation.kt`, `G7PairingEngine.kt` y `app/src/test/java/com/example/wearg7/protocol/SessionPreparationTest.kt`: aislar verificación/R3/derivación en trabajador capacidad uno/sin cola; cálculo no cooperativo retenido, abandono visible≤2s, descarte tardío y diez reintentos sin acumulación ni bloqueo UI. Evidencia: solo createSession usa preparation.compute; resto del cálculo sigue síncrono en la coroutine llamadora. Liberar referencias/buffers provisionales sin prometer borrado físico BigInteger. per FR-008,SC-003,US3/AC3,plan: trabajador criptográfico (partial)

- [ ] T065 HIGH [F08] Completar T007/T008/T009/T019 en `app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt`, `ValidatedRound.kt`, `G7PairingEngine.kt`, `bluetooth/GattSession.kt` y pruebas respectivas: fase/canal/contexto de intento, rechazo de paquetes completos duplicados/adelantados y aislamiento de rondas. Evidencia: inbox solo comprueba UUID; R1/R2 comparten base/rol sin guardia de repetición y sus tests no cubren secuencia. Probar repetición completa, fuera de fase,159 bytes con timeout sin renovación, vacío/exceso, overflow, notificación sin suscriptor, copia/cierre único y política GATT/CCCD/fragmentos≤20/espaciado≥40ms. No deduplicar fragmentos por igualdad de bytes. per FR-001/002/008,SC-002,casos límite: mensajes/intentos,plan: recepción acotada (partial)

- [ ] T066 HIGH [F09] Completar T005/T040/T047 en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`, `G7StateMachine.kt`, `PacketAssembler.kt`, `ConnectionFailure.kt` y `app/src/test/java/com/example/wearg7/ui/AuthenticationRecoveryTest.kt`: ensamblado vacío/exceso→InvalidMessage de ronda, silencio→timeout de fase y no cancelación voluntaria, desconexión/almacenamiento diferenciados y evidencia estructural opcional sin bytes. Evidencia: IllegalArgumentException se mapea a Platform; TimeoutCancellationException de awaitPacket entra en cancelación; activeStage permanece Authentication. Probar causa/acción de cada categoría, sin atribuir PIN/rechazo humano/certificados fuera de evidencia. per FR-009/011/012,SC-005,US3/AC2/AC4 (partial)

- [ ] T067 HIGH [F10] Completar T036/T047 en `app/src/main/java/com/example/wearg7/protocol/G7ConnectionState.kt`, `ui/G7UiState.kt`, `ConnectionScreen.kt`, `MainViewModel.kt` y pruebas UI: confirmación pendiente, vínculo requerido, Persisting, aceptación actual, cancelación y recuperación distinguibles. Evidencia: terminal SharedKeyReady de clave local y AuthenticationProgress genérico, sin estados nuevos integrados. Éxito solo con recibo vigente; conservar español, permisos/entrada, controles48dp/desplazamiento y ausencia de reconexión automática/navegación a glucosa. per FR-006/009/013,SC-001/005,US1/AC1/AC2,US3/AC4 (partial)

- [ ] T068 HIGH [F11] Completar T004/T037/T038..T040/T045/T049/T050 en `app/src/test/java/com/example/wearg7/protocol/AuthenticationAcceptanceTest.kt`, `AuthenticationLifecycleTest.kt`, `BondAcceptanceRaceTest.kt`, pruebas de admisión/cancelación y `support/AuthenticationFakes.kt`/`ConnectionFakes.kt`: contadores, barreras/tiempo virtual, aceptación-timeout-cancelación-guardado, eventos antiguos durante nuevo intento y diez ciclos sin acumulación/cierre duplicado. Evidencia: existen tests puros de AES/política/plazo, faltan suites integradas nuevas y contadores ejercitados en esas carreras. Ruta válida→un guardado/un éxito; rechazo/hash inválido/bond aislado/legado/certificados/fallo→cero éxito/reemplazo. Conservar regresiones NEXT-01; ids locales no acreditan correlación remota ni dobles Android real. per SC-001/002/003,FR-004/005/008/010/013,plan: regresiones integradas (partial)

- [ ] T069 HIGH [F13] Ejecutar T053..T056 tras gates e integración según `specs/004-jpake-sensor-auth/quickstart.md`, documentando en `validation.md`: reloj/sensor reales, aceptación comprobada o error verificable después de iniciar J-PAKE, vínculos/ramas alcanzables,120s globales/cancelación≤2s/diez ciclos y UX192/227dp/API disponibles. Evidencia: MAN-01..05 pendientes, sin aceptación física acreditada. Requiere T051/T052; no alterar sensor ni forzar rutas, y mantener pendientes condiciones/hardware ausentes. Error que cierra ensayo no acredita interoperabilidad. per FR-014,SC-004,US1/AC1/AC4,US3/AC1..4 (missing)

- [ ] T070 MEDIUM [F12] Completar T048/T052 revisando `app/src/main/java/com/example/wearg7/logging/G7Logger.kt`, llamadas de protocolo/toString, main/tests/debug y Gradle: diagnóstico estructural, datos sintéticos, sin PIN/clave/token/identidad/tramas personales/exportaciones; UUID/scanner/EGV/servicio/versiones ajenas conservados. Evidencia: logs actuales del motor son constantes y G7Credentials redacta toString; falta revisión de recorrido integrado y sonda. Añadir verificaciones pertinentes de no exposición y registrar límites en validation.md sin afirmar filtraciones no observadas. per FR-011/013,SC-005,plan: privacidad y alcance (partial)

- [ ] T071 MEDIUM [F14] Completar T003/T051/T057 en `specs/004-jpake-sensor-auth/validation.md` y `quickstart.md`: por caso referencia/revisión, nivel, versiones/variante no identificativas o desconocidas, condiciones, esperado/observado, tiempo/resultado; cobertura FR/SC y constitución I..V. Evidencia: matriz/resultados parciales y ensayos pendientes;94 tests previos no prueban integración final. Ejecutar suite/APK tras correcciones, registrar comandos/resultados/límites y cerrar solo lo acreditado, manteniendo gates/casos no ejecutados. Sin commit/remoto/publicación sin instrucción. per FR-014,SC-002/003/004/005,plan: evidencia reproducible (partial)

## Continuidad de implementación — 2026-10-31

Verificación final recuperada:102 pruebas JVM,0 fallos/errores; BUILD SUCCESSFUL
(20s) con APK debug y manifiesto release. Ocho regresiones adicionales respecto
a las94 anteriores. T006 corregida: lectura única del reloj y terminal inmutable;
T007/T009: repetición de ronda completa, sobrantes ya encolados al completar160,
timeout/ensamblado con fase; T008: límite de20 y pruebas de copia/overflow/cierre.

Reabiertas T003/T004/T005/T007/T019/T023/T026/T027/T030 conforme a carencias de
convergencia: formato completo de evidencia, contadores ejercitados, terminal y
evidencia estructural, enrutamiento completo, material provisional no persistible,
hash inválido sin04 en integración, resultado restringido al coordinador, token
fresco y prueba de04 realmente completado. No basta con que exista una clase.
Estas casillas no se consideran completas por las nuevas regresiones parciales.

T033/T062: sonda negativa debug preparada/compilada y procedimiento en quickstart.
No ejecutada; emulador API37 no operativo y usuario sin dispositivo disponible.
No sustituye mecanismo seguro T032/T061 ni prueba positiva real. Se conserva el
gate previo a T034/T035/T058/T060, sin relajar el contrato ni habilitar writer.
Las tareas finales T051/T052/T057 siguen pendientes como cierre de la feature
integrada, aunque esta revisión parcial tenga suite/build/diff-check correctos.

## T032/T061 — avance de preparación aislada (2026-10-31)

Implementados CredentialCandidateStager, CredentialCandidateBackend y
EncryptedCredentialCandidateBackend en `app/src/main/java/com/example/wearg7/storage/`;
seis regresiones nuevas en `app/src/test/java/com/example/wearg7/storage/CredentialCandidateStagerTest.kt`.
Solo preparación por fichero cifrado nuevo, sin puntero activo ni recibo de éxito.
Worker capacidad uno/sin cola, presupuesto local/global, cancelación y limpieza
de copias. Nuevas rutas llamadas únicamente desde la sonda debug, no desde el motor.

Red real:6 tests/6 fallos con la frontera mínima; green:6/6. Suite completa108
tests sin fallos/errores y APK debug, BUILD SUCCESSFUL. Sonda ampliada con modo
prepare_only y recuperación del previo desde otro proceso, aún sin ejecutar.

T025/T032/T033/T061/T062 permanecen parciales: faltan publicación cercada,
recibo verificable, limpieza/recuperación de huérfanos y prueba cifrada real.
No se marca una tarea completa por su preparación ni se habilita writer.
Ver [storage-preparation.md](storage-preparation.md) y validation.md;21/71 casillas
siguen marcadas. Contrato sin cambios; propuesta de relajarlo no aplicada.

## Phase 8: Convergence

Evaluación del estado presente — 2026-10-31, después de ejecutar implementación
sobre T001..T071. Este apéndice es la única escritura de esta pasada; no cambia
casillas, IDs, texto anterior, código, spec.md ni plan.md. El contrato estricto
continúa vigente; no se aprueba la propuesta de relajación por ejecutar converge.

Inventario:14 FR,5 SC,11 escenarios de aceptación,6 casos límite,71 tareas
independientemente de sus marcas,12 decisiones del plan y5 principios. Decisiones:
stack/alcance, gate criptográfico, resultado confirmado, AES/tabla cerrada,
enrutador acotado, política GATT, bonding Android, publicación cifrada cercada,
plazos/cancelación, trabajador único, UI/diagnósticos y evidencia sintética/física.
Hallazgos:3 missing,11 partial,1 contradicts,0 unrequested;3 CRITICAL,9 HIGH,
3 MEDIUM. No se demuestra una violación constitucional adicional a las carencias
trazadas; la clave local permanece cifrada y la UI no afirma recepción de glucosa.

Los IDs F01..F14 mantienen su origen, con evidencia actualizada; F15 precisa el
ciclo de vida de los candidatos nuevos. Los enunciados antiguos que describían
ausencia de sonda o de guardias ya corregidas no son el estado actual. Hay
preparación cifrada aislada y tests de presupuesto/terminal inmutable, repetición,
truncado/exceso, fragmentación, copia/overflow y cierre: conservarlos, no rehacerlos.
Informes XML existentes:108 tests sin fallos/errores; no se ejecutaron pruebas,
compilación, Git ni hardware en esta evaluación documental.

Las15 tareas siguientes consolidan obligaciones restantes, no15 funcionalidades
nuevas. Implementar cada corrección una vez y contrastar también las tareas previas.
Marcas previas:21/71; tras anexar,21/86. No se deduce cumplimiento de una marca.
Completar primero fundamentos reabiertos T003/T004/T005/T007 y su cobertura;
respetar las dependencias originales. T075/T086 y la prueba positiva T076 deben
cerrar T032/T033/T061/T062 antes de habilitar writer o integrar T072/T074 como
incremento atómico T034/T035. T073/T077..T082 completan bonding/lifecycle/UX;
T083 requiere integración y verificaciones finales T051/T052. Orden de IDs por
gravedad no autoriza saltar esos gates. Sin entorno, conservar prueba real pendiente;
si no se demuestra publicación, revisar mecanismo sin ampliar límites ni asumir
que basta otra ejecución de pruebas de preparación.

- [ ] T072 CRITICAL [F01] Completar el flujo remoto de `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`, `AuthenticatedSessionResult.kt` y sus pruebas: token8 fresco,02→03/AES verificado→04 realmente completado→05 permitido y condición de vínculo satisfecha. Restringir las fábricas al coordinador del intento, rechazar05 adelantado y hash inválido sin responder04, y aplicar únicamente la rama de certificados documentada. Evidencia: el motor sigue devolviendo G7Credentials tras R3; codec/política no se invocan y AuthPhase.Acceptance puede pasarse sin acreditar04. Conservar la validación criptográfica actual. Completar T023/T026/T027/T030/T034/T037/T058 junto a T074 y después del gate. per FR-004/012,US1/AC1/AC3/AC4,plan: confirmación y resultado remoto (missing)

- [ ] T073 CRITICAL [F02] Implementar e inyectar el adaptador de BondController en `app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt`, `BondPlatform.kt`, `G7GattClient.kt`, `ConnectionPorts.kt` y llamadores: observar antes de leer/iniciar, filtrar objetivo/generación, evitar peticiones duplicadas, comprobar Bonded y gestionar permisos/fallo/desregistro/guardias API. Evidencia: manager solo consulta bondState y SessionConnection conserva bondController=null. Mantener recepción05 mientras se espera vínculo, sin autoaceptar, unbond, reflexión ni atajo de certificados. Completar T038/T041/T042/T045/T059 y sus tests de plataforma/carreras. per FR-005/008/012,US3/AC1,plan: bonding Android (missing)

- [ ] T074 CRITICAL [F03] Sustituir la autorización de guardado por clave local en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`, `storage/CredentialWriter.kt`, `CredentialStore.kt` y todos sus consumidores/tests: solo resultado confirmado de la generación activa y recibo de publicación vigente permiten éxito; fallo/rechazo/cancelación no reemplazan el previo. Evidencia: máquina aún llama save(G7Credentials) tras pair; apply reemplaza campos y elimina metadata de confianza, aunque la UI reconozca que no hay aceptación. Conservar legado como no confirmado. Migrar firmas y expectativas LocalKeyReady atómicamente con T072/T034/T035/T060, únicamente tras T075/T076/T086. per FR-010,US1/AC2,caso límite: credenciales anteriores,T019 (contradicts)

- [ ] T075 HIGH [F04] Completar T025/T032/T061 sobre la preparación existente en `app/src/main/java/com/example/wearg7/storage/CredentialCandidateStager.kt`, `EncryptedCredentialCandidateBackend.kt`, `CredentialWriter.kt`, `CredentialStore.kt` y pruebas de almacenamiento: diseñar e implementar la publicación durable cercada por generación, cancelación y min(deadlineAuth,inicioPersistencia+5s), con recibo verificable y registro anterior recuperable. Evidencia: el adaptador solo crea ficheros prepared; no hay publicación ni recibo. No reimplementar preparación ni tratar PreparedCredentialCandidate/attemptId como recibo. Probar fallos y barreras en cada frontera, escritor antiguo liberado durante otro intento,119→120s y reinicio, sin activación tardía. Si el mecanismo no acredita las garantías, mantener gate pendiente y documentar/revisar mecanismo sin relajar contrato. per FR-007/008/010,SC-003,plan: almacenamiento y corrección A1 (partial)

- [ ] T076 HIGH [F05] Ampliar y ejecutar la sonda existente `app/src/debug/java/com/example/wearg7/storage/CredentialStoreProbe.kt` después de T075/T086: probar publicación positiva/fallos reales, cancelación/deadlines, preservación y recarga en proceso nuevo, con espacio cifrado aislado y resultados estructurales. Evidencia: hay modos negativo/prepare_only/recover, pero están sin ejecutar y la relectura STAGER_ENCRYPTED_RELOAD es del mismo proceso; no acredita publicación ni reinicio. Mantener exclusión de release y ampliar quickstart/validation con condiciones realmente ensayadas. Sin dispositivo/emulador operativo, conservar T033/T062 pendiente sin usar los tests dobles o resultados esperados como observados. per FR-007/008/010,plan: gate backend cifrado real,T033/T056/T062 (partial)

- [ ] T077 HIGH [F06] Integrar `app/src/main/java/com/example/wearg7/protocol/AuthenticationAttempt.kt` en G7StateMachine, G7PairingEngine y GattSession:120s desde StartingJPake, operaciones≤5s/recepción≤20s dominadas por restante y Persisting≤min(global,inicio+5s), con arbitraje único y cancelación activa. Evidencia: el núcleo y el stager aislado usan presupuestos; la máquina solo cancela el watchdog inicial y el recorrido activo no usa el plazo de autenticación. Conservar lectura única/terminal inmutable ya corregidos y completar T039/T043/T046/T063 con carreras integradas, sin ampliar límites ni aceptar solo un id como prueba de persistencia. per FR-007/008,SC-003,US3/AC2/AC3,plan: presupuesto y terminal (partial)

- [X] T078 HIGH [F07] Completar T044/T064 en `app/src/main/java/com/example/wearg7/protocol/SessionPreparation.kt`, `G7PairingEngine.kt` y sus tests: ejecutar verificación/R3/derivación mediante espera cancelable y capacidad uno/sin cola; retener cálculo no cooperativo y comprobar abandono≤2s, descarte tardío y diez ciclos sin acumular tareas/trabajadores. Evidencia: compute solo envuelve createSession en el motor; que el stager ya tenga otro trabajador acotado no corrige la criptografía síncrona. Preservar fórmulas/vectores existentes y limpiar material mutable al terminar. per FR-008,SC-003,US3/AC3,plan: trabajador criptográfico (partial)

- [ ] T079 HIGH [F08] Completar el enrutamiento por fase/canal/intento en `app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt`, `G7PairingEngine.kt`, `ValidatedRound.kt` y pruebas: rechazar eventos adelantados también durante escrituras locales y antes de autorizar la siguiente ronda/fase AES. Evidencia: existen guardias de160 bytes y repetición completa, pero receive compara UUID y ensureRoundBoundary solo examina la cola al terminar la recepción; un paquete que llegue mientras se transmite R1 puede quedar para R2. Añadir esa regresión con barreras y ventanas de fase, sin deduplicar fragmentos por contenido ni inventar correlación remota. Conservar todos los tests actuales de truncado/exceso/overflow/copia/fragmentos/cierre. Completar T007/T019/T065. per FR-001/008,SC-002,casos límite: secuencia e intentos,plan: enrutador acotado (partial)

- [ ] T080 HIGH [F09] Completar T005/T040/T047/T066 en `app/src/main/java/com/example/wearg7/protocol/ConnectionFailure.kt`, `AuthenticationInbox.kt`, `G7PairingEngine.kt`, `G7StateMachine.kt`, `bluetooth/GattSession.kt` y pruebas de recuperación: conservar fase precisa, categoría/cause conocida o desconocida, recuperación y evidencia estructural opcional sin bytes. Evidencia: truncado/exceso ya son errores tipados de ronda; las rutas de receive/overflow del inbox y escrituras GATT aún usan Authentication genérico, y activeStage no sigue las rondas. Probar esos caminos y categorías nuevas, sin atribuir código/rechazo humano/certificados sin evidencia y sin volver a implementar correcciones ya pasadas. per FR-009/011/012,SC-005,US3/AC2/AC4 (partial)

- [ ] T081 HIGH [F10] Completar T036/T047/T067 en `app/src/main/java/com/example/wearg7/protocol/G7ConnectionState.kt`, `ui/G7UiState.kt`, `ConnectionScreen.kt`, `MainViewModel.kt` y tests: confirmación/vínculo/guardado pendientes, aceptación actual tras recibo y cancelación/error con recuperación distinguibles. Evidencia: sigue SharedKeyReady como terminal local y la cancelación vuelve a Idle; no hay recorrido de aceptación integrado. Mantener honestidad de clave local, español, permisos/entrada, controles48dp/desplazamiento y ausencia de glucosa/reconexión automática. per FR-006/009/013,SC-001/005,US1/AC1/AC2,US3/AC4 (partial)

- [ ] T082 HIGH [F11] Completar T004/T037/T038..T040/T045/T049/T050/T068 en `app/src/test/java/com/example/wearg7/protocol/AuthenticationAcceptanceTest.kt`, `AuthenticationLifecycleTest.kt`, `BondAcceptanceRaceTest.kt`, pruebas de admisión/cancelación y dobles de support: contadores ejercitados, barreras/reloj virtual, carreras aceptación-timeout-cancelación-publicación y eventos viejos durante nuevo intento. Evidencia: stager tiene seis tests y existen tests de componentes; faltan suites completas de aceptación/bonding/lifecycle. Comprobar un éxito/un guardado solo con aceptación+recibo, cero éxito/reemplazo indebido en los demás casos y diez ciclos sin acumulación; conservar regresiones NEXT-01 y distinguir dobles de Android real. per SC-001/002/003,FR-004/005/008/010/013,plan: verificación integrada (partial)

- [ ] T083 HIGH [F13] Ejecutar T053..T056/T069 con reloj/sensor reales tras integración y T051/T052, siguiendo `specs/004-jpake-sensor-auth/quickstart.md` y registrando evidencia en validation.md: aceptación comprobada o error verificable después de iniciar autenticación, ramas de vínculo/certificados alcanzables, plazos/cancelación/diez ciclos y UX192/227dp/API disponibles. Evidencia: MAN-01..05 siguen pendientes; pruebas JVM y sonda preparada no acreditan SC-004. No forzar rutas ni alterar sensor, mantener condiciones no alcanzadas pendientes y separar ensayo terminado con error de interoperabilidad acreditada. per FR-014,SC-004,US1/AC1/AC4,US3/AC1..4 (missing)

- [ ] T084 MEDIUM [F12] Cerrar T048/T052/T070 revisando `app/src/main/java/com/example/wearg7/logging/G7Logger.kt`, llamadas/tipos del recorrido integrado, sonda debug y configuración: diagnósticos solo de fases/resultados/tiempos, fixtures sintéticos, sin secretos/identificadores/tramas personales/exportaciones; conservar UUID/scanner/EGV/servicio/versiones ajenas al alcance. Evidencia: logs actuales del motor son constantes y nuevos slots redactan toString, pero falta revisión final de integración y release. Añadir verificaciones pertinentes y registrar resultados/límites sin atribuir filtraciones no observadas. per FR-011/013,SC-005,plan: privacidad y alcance (partial)

- [ ] T085 MEDIUM [F14] Completar T003/T051/T057/T071 en `specs/004-jpake-sensor-auth/validation.md` y quickstart.md: por caso nivel/referencia/revisión, versiones/variante no identificativas o desconocidas, condiciones, esperado/observado, tiempo y resultado; cobertura FR/SC y constitución. Evidencia: matriz resumida y verificaciones parciales documentadas, sin evidencia completa por caso ni entrega integrada;108 resultados XML existentes no la sustituyen. Tras las correcciones ejecutar suite/APK y comprobaciones finales pertinentes, registrar límites/gates y cerrar solo lo acreditado. No instalar/publicar/crear commit ni remoto como efecto del build. per FR-014,SC-002/003/004/005,plan: evidencia reproducible (partial)

- [ ] T086 MEDIUM [F15] Completar el ciclo de vida de preparación en `app/src/main/java/com/example/wearg7/storage/CredentialCandidateStager.kt`, `EncryptedCredentialCandidateBackend.kt`, recuperación de CredentialStore y pruebas de almacenamiento: retirar candidatos abandonados/huérfanos con alcance y trabajo acotados, preservando activo, previo recuperable y preparación de otro intento. Evidencia: se crean ficheros UUID cifrados pero no existe descarte/recuperación de candidatos; un trabajador terminado después de cancelar puede dejar su fichero sin entregar slot al llamador. Probar cancelación/fallo parcial/liberación tardía/reinicio y limpieza sin resurrección, sin persistir attemptId/reloj ni activar prepared; verificarlo también en T076 antes de habilitar la vía. Es el subcaso de descarte/recuperación de T025/T032/T046/T061, no nueva finalidad de persistencia. per FR-008/010,plan: ciclo de vida y preservación,T025/T032/T046/T061 (partial)

## Phase 9: Convergence

Evaluación del estado actual — 2026-11-01. Fuentes de intención: spec.md,
plan.md y las86 tareas existentes; constitución1.0.0 como restricción. Revisados
14FR+5SC+11 escenarios de aceptación (30),6 casos límite,12 obligaciones del plan
(stack existente, perfil criptográfico, confirmación, codec, recepción, GATT,
bonding, presupuesto, trabajador, almacenamiento, UI y evidencia) y5 principios
constitucionales. Resultado:13 hallazgos,3 missing/9 partial/1 contradicts;
3CRITICAL/7HIGH/3MEDIUM. No se halló ampliación de alcance que requiera tarea
unrequested ni se atribuye una violación constitucional no observada.

Esta evaluación no ejecuta Git, pruebas ni compilación. XML disponibles:
126 tests,0 fallos/errores; son evidencia existente de componentes, no ejecución
nueva ni cierre integrado. Se conservan sin reabrir T003/T004/T005/T007: matriz
por caso, contadores ejercitados, metadatos/textos de errores y ventanas de ronda
ya implementados. También se conservan criptografía independiente, guardias de
dominio, aleatoriedad, límites del ensamblado, copia, overflow y cierres. Las
descripciones antiguas de T079/T080 sobre ausencia de ventanas/fases han quedado
superadas por el código; su resto se integra en F01/F08/F09, sin rehacerlo.

Las tareas siguientes consolidan trabajo pendiente, no funcionalidades nuevas ni
una autorización para repetir implementaciones ya correctas. Marcas previas25/86;
al anexar25/99. Cumplir cada obligación una vez y contrastar sus referencias
anteriores. T090/T099 y la prueba positiva T091 deben cerrar T032/T033 antes del
incremento atómico T087+T089 (T034/T035). T088/T092..T095 completan el recorrido;
T096 requiere integración y verificaciones finales. La preparación y los modelos
negativos de publicación no sustituyen un mecanismo positivo ni demuestran
imposibilidad universal. Sin hardware, mantener pendientes sonda/ensayo real.

Rige el contrato actual: Persisting cancelable,120s globales y5s locales,
recibo durable vigente, preservación previa y ausencia de activación tardía.
La propuesta de “guardado pendiente de comprobar” no está aprobada y no se
convierte en requisito por invocar converge/implement. Si no se acredita el
mecanismo, registrar el bloqueo y continuar el trabajo independiente permitido;
no habilitar writer ni relajar garantías silenciosamente.

- [ ] T087 CRITICAL [F01] Completar T019/T023/T026/T027/T030/T034/T037/T058/T072 y el resto de T079 en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`, `AuthenticatedSessionResult.kt`, `ValidatedRound.kt`, `ProvisionalSessionMaterial.kt` y pruebas: generar token8 fresco y ejecutar02→03/AES verificado→04 realmente completado→05 permitido con vínculo satisfecho; conservar verificación de rondas y ventanas ya correctas, extenderlas a AES/aceptación/bond-ready y mantener contexto del intento sin inventar identidad remota. Restringir fábricas al coordinador: pasar AuthPhase.Acceptance no demuestra envío04. Identificar solo la rama de certificados documentada, con evidencia estructural de esa rama; negativos sin responder04 ni producir aceptación. Evidencia: motor retorna G7Credentials tras R3; fábricas admiten fase proporcionada por el llamador y no acreditan04. Migrar atómicamente con T089, tras gate T090/T091/T099. per FR-001/004/008/012,US1/AC1/AC3/AC4,plan: confirmación y resultado tipado (missing)

- [ ] T088 CRITICAL [F02] Completar T038/T041/T042/T045/T059/T073 en `app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt`, `BondPlatform.kt`, `G7GattClient.kt`, `ConnectionPorts.kt` y pruebas del adaptador/carreras: observar antes de leer/iniciar, filtrar objetivo/generación, iniciar una vez, comprobar Bonded, gestionar permisos/fallos/desregistro y guardias públicas API30–36/API37. Seguir recibiendo05 mientras se espera vínculo; createBond=true no es éxito, sin reflexión/unbond/autoaceptación ni atajo de certificados. Evidencia: manager solo consulta bondState; sesión ofrece bondController=null y no hay adaptador real. per FR-005/008/012,US3/AC1,plan: bonding Android (missing)

- [ ] T089 CRITICAL [F03] Completar T035/T060/T074 en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`, `storage/CredentialWriter.kt`, `CredentialStore.kt`, MainViewModel y consumidores/tests: aceptar exclusivamente resultado remoto confirmado del intento activo; persistir y anunciar éxito solo con recibo durable vigente, sin reemplazo previo tras rechazo/fallo/cancelación. Migrar firmas y expectativas G7Credentials/LocalKeyReady como incremento compilable con T087 y después de T090/T091/T099, conservando legado no confirmado y regresiones NEXT-01. Evidencia: máquina llama save(credentials) tras pair; store aplica cambios y elimina metadata de confianza aunque UI reconozca ausencia de aceptación. per FR-010,US1/AC2,caso límite: credenciales previas,plan: integración atómica (contradicts)

- [ ] T090 HIGH [F04] Completar T025/T032/T061/T075 en `app/src/main/java/com/example/wearg7/storage/CredentialCandidateStager.kt`, `EncryptedCredentialCandidateBackend.kt`, `CredentialWriter.kt`, `CredentialStore.kt`, `protocol/AuthenticationAttempt.kt` y pruebas: implementar mecanismo real de publicación durable condicionado por generación/cancelación y min(deadlineAuth,inicio+5s), recibo verificable y recuperación del previo. Sustituir el criterio de éxito por mero receiptAttemptId numérico por comprobación del recibo del mecanismo real. Evidencia: solo existen stage/prepared, núcleo publishSuccess(Long) y modelos negativos de commit/marcador/rollback/generación/bloqueo; no hay publicación positiva. Probar fronteras de E/S,119→120s, cancelación, escritor antiguo frente a siguiente intento y reinicio, sin activación tardía. No reimplementar preparación, inventar puerto que asuma la propiedad ni aplicar la propuesta de persistencia incierta sin autorización explícita. Si no se acredita, conservar gate y documentar límite sin afirmar imposibilidad universal. per FR-007/008/010,SC-003,plan: publicación y corrección A1 (partial)

- [ ] T091 HIGH [F05] Completar T033/T056/T062/T076 ampliando `app/src/debug/java/com/example/wearg7/storage/CredentialStoreProbe.kt` y `specs/004-jpake-sensor-auth/quickstart.md` después de T090/T099: añadir pruebas positivas/fallos de publicación, cancelación/deadlines, preservación y recarga en proceso nuevo con backend cifrado real y espacio sintético aislado; ejecutar y registrar solo resultados estructurales observados. Evidencia: sonda negativa/prepare_only/recover existe, sin ejecutar; relectura de preparación en mismo proceso no acredita reinicio/publicación. Mantener exclusión de release y no usar preferencias personales. Sin dispositivo/emulador operativo conservar gate pendiente, sin sustituirlo por126 tests/modelos ni resultados esperados. per FR-007/008/010,plan: gate backend real (partial)

- [ ] T092 HIGH [F06] Completar T039/T043/T046/T063/T077 integrando `app/src/main/java/com/example/wearg7/protocol/AuthenticationAttempt.kt` en G7StateMachine, G7PairingEngine y GattSession: iniciar120s en StartingJPake sin ampliar60s iniciales; GATT≤5s/recepción≤20s dentro del restante, Persisting≤min(global,inicio+5s), cancelación activa y terminal único con prioridad de vencimiento/cancelación/recibo vigente. Evidencia: núcleo y stager aislado usan presupuesto; máquina solo cancela watchdog inicial y no inicia watchdog global del recorrido. Conservar lectura única/terminal inmutable y fases precisas ya corregidas. Probar silencio, límites y carreras de todo el flujo sin ampliar plazos ni aceptar id como recibo. per FR-007/008,SC-003,US3/AC2/AC3,plan: presupuesto (partial)

- [X] T093 HIGH [F07] Completar T044/T064/T078 en `app/src/main/java/com/example/wearg7/protocol/SessionPreparation.kt`, G7PairingEngine y pruebas: envolver también verificación/R3/derivación en espera cancelable con capacidad uno/sin cola; comprobar cálculo retenido no cooperativo, abandono≤2s, descarte/limpieza tardíos y diez ciclos sin acumulación. Evidencia: compute solo envuelve createSession; resto de operaciones criptográficas es síncrono en el llamador. Mantener fórmulas/vectores y no esperar a E/S/cálculo retenido en cancelación. per FR-008,SC-003,US3/AC3,plan: trabajador criptográfico (partial)

- [ ] T094 HIGH [F08] Completar T036/T040/T047/T066/T067/T080/T081 en `app/src/main/java/com/example/wearg7/protocol/G7ConnectionState.kt`, `ConnectionFailure.kt`, `ui/G7UiState.kt`, ConnectionScreen, MainViewModel y tests: estados distinguibles de confirmación/vínculo/guardado, aceptación actual tras recibo y cancelación visible; conservar fase/categoría/recovery/evidencia cerrada y causa desconocida cuando corresponda en las rutas nuevas. Evidencia: metadatos y textos con fase ya existen y máquina sigue rondas; aceptación no se emite y cancelación vuelve a Idle sin estado Cancelado. Probar categorías/acciones del flujo integrado sin atribuir PIN/rechazo humano/certificados sin evidencia. Conservar honestidad de clave local, español, permisos/entrada, controles48dp/desplazamiento y ausencia de glucosa/reconexión automática. per FR-006/009/011/012/013,SC-001/005,US1/AC1/AC2,US3/AC4 (partial)

- [ ] T095 HIGH [F09] Completar T037/T038..T040/T045/T049/T050/T068/T082 con `app/src/test/java/com/example/wearg7/protocol/AuthenticationAcceptanceTest.kt`, `AuthenticationLifecycleTest.kt`, `BondAcceptanceRaceTest.kt` y pruebas de admisión/cancelación: extremo independiente, contadores existentes ejercitados, barreras/reloj virtual y carreras aceptación-timeout-cancelación-publicación; eventos previos durante nuevo intento, lifecycle y diez ciclos sin acumulación/cierre duplicado. Evidencia: hay tests de componentes, ventanas/fases y dobles; faltan suites completas de aceptación/bonding/lifecycle. Válido→un guardado/un éxito solo con aceptación+recibo; hash inválido/rechazo/bond aislado/legado/certificados/fallo→cero éxito/reemplazo indebido. No rehacer contadores ni regresiones correctas; separar dobles de Android real. per SC-001/002/003,FR-004/005/008/010/013,plan: verificación integrada (partial)

- [ ] T096 HIGH [F10] Completar T053..T056/T069/T083 con reloj/sensor reales tras integración y T051/T052, según `specs/004-jpake-sensor-auth/quickstart.md`: aceptación comprobada o error verificable después de iniciar autenticación, vínculo/certificados cuando sean alcanzables, plazos/cancelación/diez ciclos y UX192/227dp/API disponibles. Registrar condiciones/versiones no identificativas en validation.md, sin forzar rutas/alterar sensor. Evidencia: MAN-01..05 pendientes; modelos JVM/sonda preparada no cierran SC-004. Sin hardware mantener pendiente y distinguir ensayo con error de interoperabilidad acreditada. per FR-014,SC-004,US1/AC1/AC4,US3/AC1..4 (missing)

- [ ] T097 MEDIUM [F11] Completar T048/T052/T070/T084 revisando `app/src/main/java/com/example/wearg7/logging/G7Logger.kt`, llamadas/tipos del recorrido final, sonda debug y Gradle: diagnósticos solo de fases/resultados/tiempos, fixtures sintéticos y tipos redactados, sin PIN/claves/token/identificadores/tramas personales/exportaciones. Conservar UUID/scanner/EGV/servicio/versiones ajenas al alcance. Evidencia: llamadas actuales constantes y tipos redactados, pero falta recorrido integrado para revisión final; no se atribuye filtración actual no observada. Ejecutar verificaciones pertinentes al implementar y registrar límites. per FR-011/013,SC-005,plan: privacidad y alcance (partial)

- [ ] T098 MEDIUM [F12] Completar T051/T057/T071/T085 en `specs/004-jpake-sensor-auth/validation.md` y quickstart.md: tras integración ejecutar suite/APK y checks finales, actualizar matriz por caso con revisión/entorno/condiciones/esperado/observado/tiempo, cobertura FR/SC y constitución I..V; cerrar solo con evidencia, manteniendo hardware/gates pendientes. Evidencia: T003 ya prepara15 registros completos y hay126 XML sin fallos, pero no entrega integrada; cabecera de quickstart aún afirma que no existen clases/tests nuevos. Corregir esa descripción histórica sin inventar ensayos ni repetir T003 como trabajo ausente. Sin commit/remoto/publicación sin instrucción. per FR-014,SC-002/003/004/005,plan: evidencia reproducible (partial)

- [ ] T099 MEDIUM [F13] Completar T025/T032/T046/T061/T086 en `app/src/main/java/com/example/wearg7/storage/CredentialCandidateStager.kt`, `EncryptedCredentialCandidateBackend.kt`, recuperación de CredentialStore y pruebas: retirar candidatos abandonados/huérfanos con alcance/trabajo acotados, preservando activo, previo recuperable y candidato de otro intento. Evidencia: se crean ficheros UUID prepared sin descarte/recolección; E/S tardía o fallo parcial puede dejar fichero sin slot entregado. Probar cancelación/fallo/liberación tardía/reinicio/limpieza sin resurrección, incluso pérdida de entrega entre trabajador y llamador, sin persistir attemptId/reloj ni activar prepared. Verificar también con backend real en T091 antes de habilitar la vía. per FR-008/010,plan: descarte y recuperación (partial)


## Phase 10: Convergence

Evaluación actual — 2026-11-01. Intención: spec.md, plan.md y99 tareas existentes;
constitución1.0.0 como restricción. Revisados14FR+5SC+11 escenarios (30),
6 casos límite,12 obligaciones técnicas del plan y5 principios constitucionales.
Resultado:12 hallazgos,3 missing/8 partial/1 contradicts/0 unrequested;
3CRITICAL/6HIGH/3MEDIUM. IDs F01..F13 estables respecto a fase9, con F07 resuelto.
No se atribuye una violación constitucional no observada.

El trabajador ya ejecuta creación, tres verificaciones, derivación y R3 mediante
espera cancelable. Admisión por ticket único, sin encolar cálculos durante trabajo
retenido; slot técnico para relevo tras terminar la operación anterior, un hilo.
Hay limpieza de clave descartada antes de entrega y pruebas de cada cálculo
retenido, diez ciclos/mismo hilo y reintentos rechazados mientras está ocupado.
T044/T064/T078/T093 se consideran satisfechas en este alcance sintético; no
reabrirlas por las descripciones históricas de ausencia de compute. Conservar
también fundamentos T003/T004/T005/T007, perfil independiente, ventanas de ronda,
fases precisas, cola32, copia/overflow/ensamblado y cierres ya comprobados.
Esto no acredita el ciclo completo de aceptación/bonding ni latencia física.

XML existentes inspeccionados:131 tests,0 fallos/errores. No se ejecutaron Git,
pruebas, compilación, sonda ni hardware durante esta evaluación. Los modelos
negativos de publicación y los tests del trabajador no acreditan almacenamiento
cifrado real ni imposibilidad universal de un mecanismo de publicación.

Anexadas12 tareas de remediación, no12 funcionalidades nuevas. Marcas previas29/99;
tras anexar29/111. Resolver cada obligación una vez, contrastando tareas previas;
el resto de T079/T080 se integra con el flujo nuevo, no rehaciendo ventanas/fases.
T103/T111 y la prueba positiva T104 deben cerrar T032/T033/T061/T062 antes de
T100+T102 como incremento atómico T034/T035. T101/T105..T107 completan bonding,
presupuesto y UX/integración; T108 exige integración y verificaciones finales.
Puede avanzarse en trabajo independiente autorizado sin saltar esos gates.
Mantener ensayos reales pendientes si falta entorno y no repetir preparación
como sustituto de publicación/recuperación.

Rige Persisting cancelable,120s globales/5s locales, recibo durable vigente,
preservación previa y ausencia de activación tardía. La propuesta de guardado
incierto sigue sin aprobar y no es fuente de intención. Si no se acredita el
mecanismo, conservar gate y registrar límite; no relajar contrato ni habilitar
writer por una invocación de converge/implement.

- [ ] T100 CRITICAL [F01] Completar T087 y T019/T023/T026/T027/T030/T034/T037/T058/T072 y el resto de T079 en `app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt`, `AuthenticatedSessionResult.kt`, `ValidatedRound.kt`, `ProvisionalSessionMaterial.kt` y pruebas: generar token8 fresco y ejecutar02→03/AES verificado→04 realmente completado→05 permitido con vínculo satisfecho; conservar verificación de rondas y ventanas ya correctas, extenderlas a AES/aceptación/bond-ready y mantener contexto del intento sin inventar identidad remota. Restringir fábricas al coordinador: pasar AuthPhase.Acceptance no demuestra envío04. Identificar solo la rama de certificados documentada, con evidencia estructural de esa rama; negativos sin responder04 ni producir aceptación. Evidencia: motor retorna G7Credentials tras R3; fábricas admiten fase proporcionada por el llamador y no acreditan04. Migrar atómicamente con T102, tras gate T103/T104/T111. per FR-001/004/008/012,US1/AC1/AC3/AC4,plan: confirmación y resultado tipado (missing)

- [ ] T101 CRITICAL [F02] Completar T088 y T038/T041/T042/T045/T059/T073 en `app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt`, `BondPlatform.kt`, `G7GattClient.kt`, `ConnectionPorts.kt` y pruebas del adaptador/carreras: observar antes de leer/iniciar, filtrar objetivo/generación, iniciar una vez, comprobar Bonded, gestionar permisos/fallos/desregistro y guardias públicas API30–36/API37. Seguir recibiendo05 mientras se espera vínculo; createBond=true no es éxito, sin reflexión/unbond/autoaceptación ni atajo de certificados. Evidencia: manager solo consulta bondState; sesión ofrece bondController=null y no hay adaptador real. per FR-005/008/012,US3/AC1,plan: bonding Android (missing)

- [ ] T102 CRITICAL [F03] Completar T089 y T035/T060/T074 en `app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt`, `storage/CredentialWriter.kt`, `CredentialStore.kt`, MainViewModel y consumidores/tests: aceptar exclusivamente resultado remoto confirmado del intento activo; persistir y anunciar éxito solo con recibo durable vigente, sin reemplazo previo tras rechazo/fallo/cancelación. Migrar firmas y expectativas G7Credentials/LocalKeyReady como incremento compilable con T100 y después de T103/T104/T111, conservando legado no confirmado y regresiones NEXT-01. Evidencia: máquina llama save(credentials) tras pair; store aplica cambios y elimina metadata de confianza aunque UI reconozca ausencia de aceptación. per FR-010,US1/AC2,caso límite: credenciales previas,plan: integración atómica (contradicts)

- [ ] T103 HIGH [F04] Completar T090 y T025/T032/T061/T075 en `app/src/main/java/com/example/wearg7/storage/CredentialCandidateStager.kt`, `EncryptedCredentialCandidateBackend.kt`, `CredentialWriter.kt`, `CredentialStore.kt`, `protocol/AuthenticationAttempt.kt` y pruebas: implementar mecanismo real de publicación durable condicionado por generación/cancelación y min(deadlineAuth,inicio+5s), recibo verificable y recuperación del previo. Sustituir el criterio de éxito por mero receiptAttemptId numérico por comprobación del recibo del mecanismo real. Evidencia: solo existen stage/prepared, núcleo publishSuccess(Long) y modelos negativos de commit/marcador/rollback/generación/bloqueo; no hay publicación positiva. Probar fronteras de E/S,119→120s, cancelación, escritor antiguo frente a siguiente intento y reinicio, sin activación tardía. No reimplementar preparación, inventar puerto que asuma la propiedad ni aplicar la propuesta de persistencia incierta sin autorización explícita. Si no se acredita, conservar gate y documentar límite sin afirmar imposibilidad universal. per FR-007/008/010,SC-003,plan: publicación y corrección A1 (partial)

- [ ] T104 HIGH [F05] Completar T091 y T033/T056/T062/T076 ampliando `app/src/debug/java/com/example/wearg7/storage/CredentialStoreProbe.kt` y `specs/004-jpake-sensor-auth/quickstart.md` después de T103/T111: añadir pruebas positivas/fallos de publicación, cancelación/deadlines, preservación y recarga en proceso nuevo con backend cifrado real y espacio sintético aislado; ejecutar y registrar solo resultados estructurales observados. Evidencia: sonda negativa/prepare_only/recover existe, sin ejecutar; relectura de preparación en mismo proceso no acredita reinicio/publicación. Mantener exclusión de release y no usar preferencias personales. Sin dispositivo/emulador operativo conservar gate pendiente, sin sustituirlo por131 tests/modelos ni resultados esperados. per FR-007/008/010,plan: gate backend real (partial)

- [ ] T105 HIGH [F06] Completar T092 y T039/T043/T046/T063/T077 integrando `app/src/main/java/com/example/wearg7/protocol/AuthenticationAttempt.kt` en G7StateMachine, G7PairingEngine y GattSession: iniciar120s en StartingJPake sin ampliar60s iniciales; GATT≤5s/recepción≤20s dentro del restante, Persisting≤min(global,inicio+5s), cancelación activa y terminal único con prioridad de vencimiento/cancelación/recibo vigente. Evidencia: núcleo y stager aislado usan presupuesto; máquina solo cancela watchdog inicial y no inicia watchdog global del recorrido. Conservar lectura única/terminal inmutable y fases precisas ya corregidas. Probar silencio, límites y carreras de todo el flujo sin ampliar plazos ni aceptar id como recibo. per FR-007/008,SC-003,US3/AC2/AC3,plan: presupuesto (partial)

- [ ] T106 HIGH [F08] Completar T094 y T036/T040/T047/T066/T067/T080/T081 en `app/src/main/java/com/example/wearg7/protocol/G7ConnectionState.kt`, `ConnectionFailure.kt`, `ui/G7UiState.kt`, ConnectionScreen, MainViewModel y tests: estados distinguibles de confirmación/vínculo/guardado, aceptación actual tras recibo y cancelación visible; conservar fase/categoría/recovery/evidencia cerrada y causa desconocida cuando corresponda en las rutas nuevas. Evidencia: metadatos y textos con fase ya existen y máquina sigue rondas; aceptación no se emite y cancelación vuelve a Idle sin estado Cancelado. Probar categorías/acciones del flujo integrado sin atribuir PIN/rechazo humano/certificados sin evidencia. Conservar honestidad de clave local, español, permisos/entrada, controles48dp/desplazamiento y ausencia de glucosa/reconexión automática. per FR-006/009/011/012/013,SC-001/005,US1/AC1/AC2,US3/AC4 (partial)

- [ ] T107 HIGH [F09] Completar T095 y T037/T038..T040/T045/T049/T050/T068/T082 con `app/src/test/java/com/example/wearg7/protocol/AuthenticationAcceptanceTest.kt`, `AuthenticationLifecycleTest.kt`, `BondAcceptanceRaceTest.kt` y pruebas de admisión/cancelación: extremo independiente, contadores existentes ejercitados, barreras/reloj virtual y carreras aceptación-timeout-cancelación-publicación; eventos previos durante nuevo intento, lifecycle y diez ciclos sin acumulación/cierre duplicado. Evidencia: hay tests de componentes, ventanas/fases, trabajador completo y dobles; faltan suites completas de aceptación/bonding/lifecycle. Válido→un guardado/un éxito solo con aceptación+recibo; hash inválido/rechazo/bond aislado/legado/certificados/fallo→cero éxito/reemplazo indebido. No rehacer contadores ni regresiones correctas; separar dobles de Android real. per SC-001/002/003,FR-004/005/008/010/013,plan: verificación integrada (partial)

- [ ] T108 HIGH [F10] Completar T096 y T053..T056/T069/T083 con reloj/sensor reales tras integración y T051/T052, según `specs/004-jpake-sensor-auth/quickstart.md`: aceptación comprobada o error verificable después de iniciar autenticación, vínculo/certificados cuando sean alcanzables, plazos/cancelación/diez ciclos y UX192/227dp/API disponibles. Registrar condiciones/versiones no identificativas en validation.md, sin forzar rutas/alterar sensor. Evidencia: MAN-01..05 pendientes; modelos JVM/sonda preparada no cierran SC-004. Sin hardware mantener pendiente y distinguir ensayo con error de interoperabilidad acreditada. per FR-014,SC-004,US1/AC1/AC4,US3/AC1..4 (missing)

- [ ] T109 MEDIUM [F11] Completar T097 y T048/T052/T070/T084 revisando `app/src/main/java/com/example/wearg7/logging/G7Logger.kt`, llamadas/tipos del recorrido final, sonda debug y Gradle: diagnósticos solo de fases/resultados/tiempos, fixtures sintéticos y tipos redactados, sin PIN/claves/token/identificadores/tramas personales/exportaciones. Conservar UUID/scanner/EGV/servicio/versiones ajenas al alcance. Evidencia: llamadas actuales constantes y tipos redactados, pero falta recorrido integrado para revisión final; no se atribuye filtración actual no observada. Ejecutar verificaciones pertinentes al implementar y registrar límites. per FR-011/013,SC-005,plan: privacidad y alcance (partial)

- [ ] T110 MEDIUM [F12] Completar T098 y T051/T057/T071/T085 en `specs/004-jpake-sensor-auth/validation.md` y quickstart.md: tras integración ejecutar suite/APK y checks finales, actualizar matriz por caso con revisión/entorno/condiciones/esperado/observado/tiempo, cobertura FR/SC y constitución I..V; cerrar solo con evidencia, manteniendo hardware/gates pendientes. Evidencia: T003 ya prepara15 registros completos y hay131 XML sin fallos, pero no entrega integrada; cabecera de quickstart aún afirma que no existen clases/tests nuevos. Corregir esa descripción histórica sin inventar ensayos ni repetir T003 como trabajo ausente. Sin commit/remoto/publicación sin instrucción. per FR-014,SC-002/003/004/005,plan: evidencia reproducible (partial)

- [ ] T111 MEDIUM [F13] Completar T099 y T025/T032/T046/T061/T086 en `app/src/main/java/com/example/wearg7/storage/CredentialCandidateStager.kt`, `EncryptedCredentialCandidateBackend.kt`, recuperación de CredentialStore y pruebas: retirar candidatos abandonados/huérfanos con alcance/trabajo acotados, preservando activo, previo recuperable y candidato de otro intento. Evidencia: onDiscard del trabajador ya limpia claves, pero el stager no lo usa para slots ni hay descarte/recolección de ficheros UUID prepared; E/S tardía o fallo parcial puede dejar fichero sin slot entregado. Probar cancelación/fallo/liberación tardía/reinicio/limpieza sin resurrección, incluso pérdida de entrega entre trabajador y llamador, sin persistir attemptId/reloj ni activar prepared. Verificar también con backend real en T104 antes de habilitar la vía. per FR-008/010,plan: descarte y recuperación (partial)
