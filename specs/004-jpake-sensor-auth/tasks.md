# Tareas activas: NEXT-02 — Finalización con persistencia incierta

**Fecha**: 2026-11-02 | **Feature**: 004-jpake-sensor-auth | **Rama**: main.
**Estado de ejecución**: 32/34 completadas; 18 de las20 pendientes iniciales implementadas/verificadas. T140 (revisión visual redonda192/227dp) y T143 (reloj/sensor) siguen pendientes por entorno físico no disponible. Las14 completadas de entrada se conservan literalmente. Evidencia actual en [validation.md](validation.md).
**Entrada normativa**: [spec.md](spec.md), sección «Plan vigente» de [plan.md](plan.md), D11..D15 de [research.md](research.md), precisiones vigentes y modelo B de [data-model.md](data-model.md), [publicación](contracts/credential-publication.md), [autenticación](contracts/sensor-authentication.md), [presentación](contracts/authentication-ui.md), [criptografía](contracts/crypto-profile.md) y [quickstart.md](quickstart.md).

## Continuidad y reglas

Esta es la única lista ejecutable. [Historial íntegro T001..T111](tasks-history-before-option-b.md) conserva texto, IDs y casillas previos sin alterarlos ni dar trabajo por terminado. Sus listas de convergencia y garantías A no se ejecutan. Se conservan los34 IDs T112..T145, el texto y las casillas de las14 completadas T112..T125; se actualiza únicamente el trabajo restante T126..T145 y su orden de dependencias. No renumerar por el orden visual de las historias ni marcar tareas por presencia de clases. Las fases agrupan historias de igual prioridad; el grafo inferior determina ejecución.

**Base de entrada a esta implementación**: G-ANDROID tiene PASS previo T121/T122 en Android17/API37 x86_64,16 escenarios/40 comprobaciones y recuperación en proceso nuevo; no repetir fundamentos como pendientes. T126 y T133/T134 contienen partes implementadas que se completan por diferencias. La opción B y el bloqueo durante publicación incierta se mantienen; el PASS del backend no acredita autenticación/UI/lifecycle ni reloj/sensor. Si cambia el mecanismo de publicación, revalidar casos afectados y matriz completa cuando corresponda antes de usar ese gate.

No inicializar proyecto, actualizar dependencias ni rehacer verificación de rondas, codec, política, catálogo o preparación válidos. Kotlin/Compose, Java17, cifrado y versiones Gradle existentes se conservan. Los nombres nuevos son destinos propuestos; inspeccionar los componentes existentes antes de crearlos.

Todas las rutas son relativas a D:/src/WearG7. Pruebas exigidas por spec y constitución IV: regresiones reproducibles antes de corregir, esperado independiente y evidencia real; no afirmar rojo/verde sin ejecutarlo. Barreras y tiempo virtual; no usar sleeps largos ni material personal. Las tareas [P] permiten trabajo independiente con prerrequisitos cumplidos; no autorizan delegación automática.

## Fase 1 — Preparación sobre el proyecto existente

Objetivo: fijar base y oráculos vigentes sin repetir la preparación histórica.

- [X] T112 Revisar main, diff, app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt, G7StateMachine.kt, storage/, app/src/test/ y app/build.gradle.kts; registrar revisión/base y diferencias restantes en specs/004-jpake-sensor-auth/validation.md. Preservar cambios ajenos y distinguir resultados históricos de nueva evidencia.
- [X] T113 Ejecutar desde D:/src/WearG7 con JBR disponible .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain; actualizar specs/004-jpake-sensor-auth/validation.md y quickstart.md con resultado o bloqueo. Reconciliar AUTO-S1/L1/U1 con B sin convertir los contraejemplos A en fallos del producto ni borrar su evidencia.

## Fase 2 — Fundamentos compartidos: publicación y admisión

Bloquea integración final. El almacén puede probarse mediante resultados sintéticos autorizados solo en tests, sin habilitar el writer de producción.

- [X] T114 Escribir regresiones en app/src/test/java/com/example/wearg7/storage/CredentialPublicationTest.kt y protocol/AuthenticationAttemptTest.kt: inicio lógico final frente a cancelación/5s/119→120s, terminal inmutable, rechazo de id numérico como recibo, cero cola y admisión bloqueada mientras E/S siga pendiente; añadir barreras/contadores mínimos a support/AuthenticationFakes.kt, conservando dobles existentes.
- [X] T115 Introducir los tipos compartidos en app/src/main/java/com/example/wearg7/storage/CredentialPublication.kt y adaptar protocol/AuthenticationAttempt.kt/ConnectionFailure.kt sin romper consumidores: «Completed/Failed/Cancelled/StoragePending; terminal único inmutable», «UUID opaco local, estado, candidato y resolución; no es attemptId remoto», «Una operación final pendiente impide nueva admisión», «ConfirmedHistorical/PreviousRecovered/Unresolved; jamás autentica sesión actual». Separar terminal de espera y resolución de operación; no persistir reloj/id de intento ni construir éxito desde Long.
- [X] T116 Escribir casos de control/recibo/recuperación en app/src/test/java/com/example/wearg7/storage/CredentialPublicationStoreTest.kt y ampliar CredentialStoreTest.kt/PreparedCandidateCatalogTest.kt: vacío, legado, versión válida, preparado no elegible, commit false/excepción con caché modificada, retorno perdido, corrupción de nuevo/control, previo verificable y limpieza que excluya actual/previo/pendiente. Simular caída por frontera, sin atribuir a JVM cifrado Android real.
- [X] T117 Implementar PublicationControl y adaptador en app/src/main/java/com/example/wearg7/storage/EncryptedCredentialPublicationBackend.kt, CredentialPublication.kt y CredentialStore.kt: «Versionado y cifrado; secuencia durable, referencias actual/previo y UUID de operación», «No contiene PIN/token/reloj monotónico», «Evidencia de operación/control durable real; no construido desde Long de intento». Conservar EncryptedSharedPreferences, registros aislados inmutables y campos clave16/dirección/nombre; legacy sin marca sigue LegacyUnconfirmed. Único selector durable; no habilitar aún integración ni promover prepared por orden.
- [X] T118 Implementar coordinador de publicación/admisión en app/src/main/java/com/example/wearg7/storage/CredentialPublicationCoordinator.kt: un trabajador final sin cola, decisión de inicio lógico bajo exclusión breve, commit fuera del bloqueo/UI, cancelación anterior impide inicio y posterior abandona espera≤2s. Confirmación antes de min(deadlineAuth,inicio+5s) permite éxito; igualdad vence. Si empezó y falta confirmación, StoragePending; commit fallido no implica rollback ni caché durable. Pasar T114 sin terminal retroactivo ni nuevos intentos mientras Unresolved.
- [X] T119 Completar recuperación de control/registro y protección de referencias en app/src/main/java/com/example/wearg7/storage/CredentialStore.kt, CredentialCandidateStager.kt, EncryptedCredentialCandidateBackend.kt y PreparedCandidateCatalog.kt. Conservar limpieza acotada implementada; excluir actual/previo/pendiente, cubrir pérdida de entrega/candidato tardío y no borrar para desbloquear. Control no verificable conserva Unresolved; previo verificable recupera aceptación histórica. Pasar T116 sin elevar legacy ni activar prepared.
- [X] T120 Ejecutar app/src/test/java/com/example/wearg7/storage/ y protocol/AuthenticationAttemptTest.kt junto con :app:testDebugUnitTest :app:assembleDebug; registrar fronteras, resultados y límites en specs/004-jpake-sensor-auth/validation.md. No habilitar writer por PASS JVM.
- [X] T121 Ampliar app/src/debug/java/com/example/wearg7/storage/CredentialStoreProbe.kt, añadir CredentialPublicationFaultProbe.kt y specs/004-jpake-sensor-auth/scripts/Test-PublicationStorage.ps1, y actualizar specs/004-jpake-sensor-auth/quickstart.md con espacio cifrado sintético aislado: publicación positiva, fallos por frontera, cancelación,5s,119→120s, retorno perdido, corrupción y recarga en proceso nuevo. Controlar que reinicio sea de proceso, no relectura de caché; mantener exclusión release y resultados estructurales sin credenciales ni datos personales.
- [X] T122 Ejecutar la matriz T121 en dispositivo/emulador Android operativo y registrar versiones/condiciones/esperado/observado en specs/004-jpake-sensor-auth/validation.md y storage-gate.md. G-ANDROID solo PASS con preservación, recibo durable y recuperación observados. Sin entorno o ante fallo, mantener tarea/gate pendientes y bloquear T131/T132; se permite seguir en componentes aislados T123..T130 y T133..T136.

## Fase 3 — US2: Rechazar intercambios inválidos (P1)

Objetivo: conservar criptografía y encapsulación ya verificadas en T123..T125; comprobar su regresión al integrar, sin reabrirlas como trabajo nuevo.
Prueba independiente: fixtures independientes válidos/alterados, cero avance después de prueba inválida; no requiere publicación habilitada.

- [X] T123 [US2] Contrastar app/src/main/java/com/example/wearg7/protocol/ValidatedRound.kt, ProvisionalSessionMaterial.kt y sus tests con contexto de intento y R3: «Solo se construye tras longitud/dominio/identidad/ecuación correctos; asociada a un intento. R3 conserva contexto de bases.»; añadir únicamente regresiones faltantes para cruce de intento, descarte y tipos redactados en app/src/test/java/com/example/wearg7/protocol/ProvisionalSessionMaterialTest.kt y G7PairingEngineTest.kt.
- [X] T124 [US2] Cerrar las diferencias de T123 en app/src/main/java/com/example/wearg7/protocol/ValidatedRound.kt, ProvisionalSessionMaterial.kt y G7PairingEngine.kt; conservar dominio, hash, aleatoriedad, fórmula y perfil de 160 bytes ya validados. «Nunca pasa a CredentialWriter; no logs/toString de contenido; descartar al terminar y limpiar buffers mutables cuando sea posible.» No prometer borrado físico de BigInteger.
- [X] T125 [US2] Ejecutar suites crypto/ y protocol/G7PairingEngineTest.kt bajo app/src/test/java/com/example/wearg7/ y registrar en specs/004-jpake-sensor-auth/validation.md fixtures independientes, ceros/signo, r=0 válido, mutaciones por ronda y RNG fresco. Resolver discrepancias antes de T128; no regenerar esperados desde producción ni repetir utilidades correctas.

## Fase 4 — US1: Confiar en la autenticación anunciada (P1)

Objetivo: aceptación remota actual y guardado separado sin falso éxito.
Prueba independiente: extremo sintético con clave independiente, BondController controlado y backend con recibo verificable; solo aceptación+vínculo+confirmación a tiempo producen un éxito. Android/sensor son validaciones separadas.

- [X] T126 [P] [US1] Completar únicamente las diferencias de app/src/test/java/com/example/wearg7/crypto/AesChallengeTest.kt: conservar vector independiente y negativos existentes; verificar clave16/token8/respuesta8 válidos, alterados y tamaños inválidos con esperado ajeno a helpers productivos. Ejecutar esa clase y registrar resultado real en specs/004-jpake-sensor-auth/validation.md. No tocar el test de flujo en esta tarea; T127 comprueba cero envío04 para permitir paralelismo sin archivos compartidos.
- [X] T127 [P] [US1] Completar regresiones compilables de framing/secuencia en app/src/test/java/com/example/wearg7/protocol/G7ProofFlowTest.kt y app/src/test/java/com/example/wearg7/protocol/AuthenticatedSessionResultTest.kt con transporte controlado: token fresco8,02→03 válido→04 completado→05 permitido; clave/hash/token inválidos producen cero04, cero guardado y cero éxito. Cubrir05 anterior al callback04,05 posterior al callback pero anterior al retorno suspendido, aceptación de otro intento, bond-ready fuera de ventana, tamaños exactos y rama de certificados documentada. Una fase/booleano suministrado al constructor no prueba envío04. Ejecutar y registrar fallos reproducibles que T128/T129 deben corregir, sin ignorar pruebas ni usar producción como oráculo.
- [X] T128 [US1] Tras T125/T126/T127, completar flujo aislado en app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt, app/src/main/java/com/example/wearg7/protocol/AuthenticationInbox.kt, app/src/main/java/com/example/wearg7/protocol/AuthMessageCodec.kt, app/src/main/java/com/example/wearg7/protocol/G7Commands.kt y app/src/main/java/com/example/wearg7/protocol/AuthenticatedSessionResult.kt; adaptar mínimamente app/src/main/java/com/example/wearg7/protocol/G7Transport.kt y dobles si hace falta evento de terminación04. Compartir intento con la máquina, token seguro fresco y evidencia interna ligada a verificación y terminación real04; arbitrar ventana al llegar, con una suscripción/cola32, rechazando05 adelantado sin perder05 inmediatamente posterior. Aplicar «No contiene bytes para UI; solo válido tras verificar AES del token fresco del intento.» y «Construcción restringida al coordinador que ha comprobado toda la política; dato interno, no registrable.» Conservar rondas/limpieza y consumidores compilables hasta T131; no elevar clave local ni guardar por esta vía aislada. Hacer pasar los casos AES/frontera T127; T129 completa vínculo.
- [X] T129 [US1] Completar coordinación de política/vínculo en app/src/main/java/com/example/wearg7/protocol/RemoteAcceptancePolicy.kt y app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt con regresiones en app/src/test/java/com/example/wearg7/protocol/RemoteAcceptancePolicyTest.kt y app/src/test/java/com/example/wearg7/protocol/G7ProofFlowTest.kt: «NotRequired, ExistingRequired, AwaitingReady, Required» y «Derivado de tabla de protocolo y estado Android; no del nombre publicitario.» Conservar24 combinaciones y precedencia dominio→refresh→rechazo→rama;05 y Bonded pueden llegar en ambos órdenes y ninguno basta solo. Recibir05 mientras ensureBonded espera; ready no acepta ni duplica petición. Solo05 01 02/None-Bonding tras desafío válido señala certificados no disponibles; desconocidos no se atribuyen a certificados. Ejecutar pruebas aisladas T127..T129 antes de T131.
- [X] T130 [US1] Definir y ejecutar regresiones compilables en app/src/test/java/com/example/wearg7/protocol/ConnectionAttemptTest.kt, app/src/test/java/com/example/wearg7/protocol/G7PairingEngineTest.kt y app/src/test/java/com/example/wearg7/AuthenticationLifecycleTest.kt, usando barreras y costura mínima de inyección si es necesaria: clave local, rechazo, bond aislado, legacy, certificados, fallo y pendiente dan cero éxito; recibo a tiempo da uno. Cubrir dos entradas/ViewModels compitiendo antes de búsqueda, E/S retenida, onStop, ViewModelStore.clear/onCleared y recreación con proveedor compartido: un worker/coordinador, cero cola/admisión, cierre anterior y terminal inmutable. Tras resolver, observador nuevo ve información histórica y permite un solo nuevo intento, nunca aceptación heredada. Registrar resultados reales y fallos esperados por comportamiento aún ausente; no exigir aquí verde de propiedad T132, ni omitir tests con Ignore. T131/T132 hacen pasar estas regresiones; T139 las repite integradas. Reinicio de proceso sigue separado en T121/T122.
- [X] T131 [US1] Tras evidencia T122 válida, T128/T129/T134/T136 aislados y regresiones T130 definidas/ejecutadas, migrar de forma compilable app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt, app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt, app/src/main/java/com/example/wearg7/storage/CredentialWriter.kt, app/src/main/java/com/example/wearg7/storage/CredentialStore.kt y app/src/main/java/com/example/wearg7/MainViewModel.kt junto con sus consumidores/tests de G7Credentials/LocalKeyReady. Solo resultado confirmado alimenta CredentialCandidateStager/PublicationCoordinator existentes; el mismo AuthenticationAttempt llega a ambos y preparación+publicación comparten los5s, sin reiniciarlos. Sustituir save/apply de clave local como desenlace por recibo/terminal B, mantener CredentialRecord schema2/control schema1, legado sin elevar y previo recuperable; no usar load/clear para autenticar/desbloquear. Hacer pasar regresiones motor/writer T130 y mantener toda configuración compilable. No entregar producto intermedio con coordinador por ViewModel: T132 debe cerrar propiedad/admisión antes de declarar operativo el recorrido.
- [X] T132 [US1] Integrar proveedor único por proceso en app/src/main/java/com/example/wearg7/storage/AuthenticationProcessProvider.kt (nombre propuesto; reutilizar equivalente si existe), app/src/main/java/com/example/wearg7/MainViewModel.kt y app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt. Factory comparte applicationContext, backend/stager/coordinador y reserva global atómica anterior a búsqueda; «Todas las entradas usan adquisición atómica sin cola.» Recuperación IO una sola vez antes de admitir; Empty/LegacyUnconfirmed permiten intercambio nuevo sin elevar confianza, Unresolved bloquea sin borrar. canAdmit de publicación no sustituye reserva de sesión. onStop/onCleared cierran sesión/observación, no worker final; otro ViewModel comparte bloqueo/resolución. Liberar admisión solo tras cerrar sesión y resolver operación; «Unresolved permanece bloqueado». No hay hilo superviviente tras muerte de proceso ni servicio nuevo: recuperar control en el siguiente. Hacer pasar app/src/test/java/com/example/wearg7/AuthenticationLifecycleTest.kt y regresiones T130; registrar evidencia en specs/004-jpake-sensor-auth/validation.md.

## Fase 5 — US3: Terminar y recuperarse con causa comprensible (P1)

Objetivo: presupuesto global, bonding Android, cancelación y UI honesta.
Prueba independiente: silencio, caída, permisos, carreras de bond y guardado retenido; espera acotada con UI libre, cierre único, resolución separada y reintento solo cuando proceda.

- [X] T133 [P] [US3] Completar por diferencias app/src/test/java/com/example/wearg7/bluetooth/G7BondManagerTest.kt sobre ObservedBondController/AndroidBondPlatform existentes: observar antes de leer/iniciar, objetivo/generación ajenos, evento previo al retorno, Bonded existente, createBond=false, permisos y cierre único/tardío. Añadir Bonding→None como fallo observado sin atribuir rechazo humano; «None no demuestra por sí solo rechazo humano.» Probar API30–36 sin cancelación de sistema y API37 cancelación solo de solicitud propia aún activa, con false/seguridad/indisponibilidad sin bloquear cierre ni tocar vínculo ajeno. Ejecutar/registrar casos antes de corregir T134; no rehacer pruebas válidas ni presentar dobles como reloj real.
- [X] T134 [US3] Completar diferencias del adaptador en app/src/main/java/com/example/wearg7/bluetooth/G7BondManager.kt, app/src/main/java/com/example/wearg7/bluetooth/BondPlatform.kt y app/src/main/java/com/example/wearg7/bluetooth/AndroidBondPlatform.kt; conectarlo al dispositivo de app/src/main/java/com/example/wearg7/bluetooth/G7GattClient.kt, app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt y app/src/main/java/com/example/wearg7/bluetooth/ConnectionPorts.kt. «Receptor por intento, dispositivo y generación filtrados.» Esperar Bonded, fallar ante Bonding→None, solicitud única y cierre idempotente; un true solo inicia. Extender puerto para cancelBondProcess público API37 con guardia y solo petición propia; false/seguridad/indisponibilidad no impiden cierre local ni autorizan nuevos privilegios. API30–36 puede continuar vinculando tras salida; ignorar tardíos. Sin reflexión/unbond/autoaceptación. Hacer pasar T133 y tests de cierre de sesión antes de T131.
- [X] T135 [P] [US3] Completar por diferencias app/src/test/java/com/example/wearg7/protocol/AuthenticationAttemptTest.kt y app/src/test/java/com/example/wearg7/protocol/ConnectionAttemptTest.kt con reloj virtual/barreras:60s iniciales,120s desde el hito StartingJPake incluidos cálculos iniciales, GATT≤5s/recepción≤20s dentro del restante, igualdad con deadline vencida y fragmentos/fases sin renovar. Los5s incluyen preparación más publicación, no5s por cada una. Probar silencio, cola32/desbordamiento, desconexión, cómputo retenido, eventos antiguos y diez ciclos con contadores de recursos. Antes de inicio final, cero nueva escritura; después sin recibo, StoragePending inmutable y cancelación≤2s, sin prometer rollback. Ejecutar antes de T136 y registrar resultados; no editar estos tests a la vez que T130.
- [X] T136 [US3] Tras T135 y sin depender de T131, completar presupuesto/cierre aislados en app/src/main/java/com/example/wearg7/protocol/G7StateMachine.kt, app/src/main/java/com/example/wearg7/protocol/G7PairingEngine.kt, app/src/main/java/com/example/wearg7/protocol/AuthenticationAttempt.kt, app/src/main/java/com/example/wearg7/protocol/ConnectionTimeouts.kt y app/src/main/java/com/example/wearg7/bluetooth/GattSession.kt. «Compartir una sola identidad y reloj entre máquina, motor, prueba, stager y publicación.» Capturar startedAt al aceptar StartingJPake, sin retrasarlo por cómputo ni usar segundo contador privado; operaciones usan min(límite,restante), sin renovación por fragmento/fase. Conservar SessionPreparation de capacidad uno/sin cola, descarte tardío y cola32; cierre idempotente GATT/receptor/inbox/timers y prioridad de cancelación sobre fallos de su cierre. StoragePending no se convierte en Platform ni cancela worker final. Mantener consumidores compilables y hacer pasar casos aislados T135 antes de T131; propiedad final en T132 y repetición integrada en T139. Serializar con T128/T129 por archivos compartidos.
- [X] T137 [P] [US3] Añadir escenarios compilables del contrato specs/004-jpake-sensor-auth/contracts/authentication-ui.md en app/src/test/java/com/example/wearg7/ui/G7UiStateTest.kt y app/src/test/java/com/example/wearg7/ui/AuthenticationRecoveryTest.kt: recuperación inicial bloquea conectar; aceptación actual distinta de guardado confirmado/pendiente/fallido; clave/legacy/bond aislados nunca éxito; resolución histórica no transforma StoragePending en Succeeded. Salir es posible mientras E/S sigue retenida y conectar/reintentar sigue deshabilitado con causa; desconocidos no inventan diagnóstico. Cubrir acciones y mapeos exhaustivos; latencia/lifecycle se verifica integrada en T130/T139, tamaño táctil en T140. No navegar a glucosa. Ejecutar antes de T138 sin afirmar verde donde falta implementación.
- [X] T138 [US3] Tras T132/T136/T137, completar presentación en app/src/main/java/com/example/wearg7/ui/G7UiState.kt, app/src/main/java/com/example/wearg7/ui/ConnectionScreen.kt, app/src/main/java/com/example/wearg7/ui/G7App.kt y app/src/main/java/com/example/wearg7/MainViewModel.kt según specs/004-jpake-sensor-auth/contracts/authentication-ui.md: «Guardado pendiente de comprobar», «Comprobando el guardado anterior», aceptación actual/guardado en curso, éxito completo y resolución histórica separados. «Unresolved permanece bloqueado» sin impedir salir; todas las acciones incluidas permisos/reintentar respetan puerta global, no solo el botón. Sin secretos ni referencias internas en Compose; mensajes españoles, acciones≥48dp y contenido desplazable. Hacer pasar T137 y ramas exhaustivas sin elevar resolución Confirmed a éxito de la sesión.
- [X] T139 [US3] Tras T132/T134/T136/T138, ejecutar suites de app/src/test/java/com/example/wearg7/protocol/, app/src/test/java/com/example/wearg7/bluetooth/, app/src/test/java/com/example/wearg7/storage/, app/src/test/java/com/example/wearg7/ui/ y app/src/test/java/com/example/wearg7/AuthenticationLifecycleTest.kt. Verificar ambos órdenes de callback04/05,05 durante bonding, un cierre/suscripción por recurso,60/120/20/5s y cancelación≤2s; dos entradas con reserva anterior a búsqueda, cero cola/admisión durante recuperación/pendiente y lifecycle/recreación con el mismo worker. Tras resolver, terminal inmutable y reintento sin escritor anterior. Registrar AUTO-A/B/L/S/U/LC1 por caso en specs/004-jpake-sensor-auth/validation.md; todos los esperados pertinentes deben pasar antes de T142/T143.
- [ ] T140 [US3] Tras T138, comprobar app/src/main/java/com/example/wearg7/ui/ en reloj/emulador redondo192/227dp: intercambio, bonding, aceptación con guardado en curso, éxito completo, recuperación, error, pendiente/salida y resolución histórica. Registrar en specs/004-jpake-sensor-auth/validation.md y specs/004-jpake-sensor-auth/quickstart.md legibilidad, desplazamiento, controles≥48dp, acciones bloqueadas y versiones realmente ensayadas. Si falta entorno, dejar pendiente; JVM no verifica tamaño táctil ni este cierre visual.

## Fase 6 — Revisión transversal y aceptación física

- [X] T141 Revisar app/src/main/java/com/example/wearg7/logging/G7Logger.kt, app/src/main/java/com/example/wearg7/storage/, app/src/main/java/com/example/wearg7/protocol/, app/src/debug/ y app/build.gradle.kts tras T139: toString/diagnósticos redactados, fixtures sintéticos y ausencia de PIN/claves/token/identificadores/tramas/glucosa en nuevos logs/documentos. No cambiar UUIDs/scanner/parser EGV/servicio/versiones ajenos. Preparar comprobación de exclusión de sondas en clases/manifiesto release que T142 ejecuta; las referencias opacas tampoco se muestran en UI. Registrar hallazgos/resolución en specs/004-jpake-sensor-auth/validation.md.
- [X] T142 Tras T139/T141, ejecutar desde D:/src/WearG7 .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:processReleaseMainManifest :app:compileReleaseKotlin --console=plain con JBR compatible ya instalado. Comprobar XML en app/build/test-results/testDebugUnitTest, APK debug y ausencia de clases y actividades Probe en clases/manifiesto release reales; registrar revisión, entorno, comandos y resultados actuales en specs/004-jpake-sensor-auth/validation.md. Conservar regresiones NEXT-01 y criptografía; no sustituir esta ejecución por161 tests históricos ni afirmar exclusión release sin inspeccionar sus salidas.
- [ ] T143 Ejecutar MAN-01..05 de specs/004-jpake-sensor-auth/quickstart.md tras T139/T140/T142 con reloj y sensor reales: aceptación o error verificable, bonding/certificados solo cuando sean alcanzables, cancelación/plazos y diez ciclos sin forzar rutas ni alterar sensor. Registrar versiones/condiciones no identificativas y resultados; ausencia de hardware mantiene pendiente SC-004.
- [X] T144 Reconciliar specs/004-jpake-sensor-auth/validation.md, specs/004-jpake-sensor-auth/quickstart.md y specs/004-jpake-sensor-auth/storage-gate.md con AUTO/MAN, FR-001..016/SC-001..006, constitución I..V y gates realmente ejecutados. Preservar evidencia previa specs/004-jpake-sensor-auth/evidence/storage-android.json; si el mecanismo cambió o se repite matriz, conservar resultado anterior y registrar nueva revisión/entorno, sin sumar ejecuciones parciales. Separar aceptación histórica, actual, éxito completo, error físico y pendientes; sin hardware T143/SC-004 siguen pendientes, aunque se cierre esta reconciliación documental. No cerrar interoperabilidad por un ensayo con error.
- [X] T145 Revisar diff final de specs/004-jpake-sensor-auth/ y app/src/ contra alcance, formato documental y privacidad; documentar límites remanentes en specs/004-jpake-sensor-auth/validation.md. Sin commit, remoto, publicación o primera glucosa por esta tarea.

## Dependencias y ejecución

Las tres historias son P1. Se conserva el orden US2→US1→US3 de los IDs existentes por continuidad; no cambia su prioridad. US2 ya está completada y se verifica por regresión. US1 se prueba con sensor sintético independiente y US3 con plazos/fallos/lifecycle controlados, pero ambas deben integrarse para entregar una autenticación operativa. No presentar una historia parcialmente conectada como MVP.

Fases1/2 y US2 no se vuelven a ejecutar como pendientes: T112..T125 están completadas. El PASS previo T122 se conserva con alcance documentado. Si se cambia el backend/recibo/recuperación, T131 queda condicionado a revalidación proporcional; no se desmarca evidencia histórica ni se aplica a código modificado sin comprobarlo.

### Prerrequisitos normativos de las pendientes

| Tarea | Prerrequisitos | Condición para continuar |
| --- | --- | --- |
| T126 | T125 | Completar oráculo/negativos AES existentes. |
| T127 | T125 | Regresiones de secuencia compilables y ejecutadas; se admiten fallos de comportamiento para T128/T129. |
| T128 | T126,T127 | Flujo AES y frontera04/05 aislados correctos; política de vínculo completa después en T129. |
| T129 | T128 | Política/recepción concurrente aisladas correctas. |
| T130 | T129,T134,T136 | Definir/ejecutar regresiones de integración y lifecycle; no exige aún proveedor T132 ni su verde. |
| T131 | T122,T128,T129,T130,T134,T136 | Gate backend vigente, aislados correctos y regresiones T130 disponibles; migración compilable, sin habilitar producto intermedio inseguro. |
| T132 | T131 | Propiedad/admisión/recuperación integradas; T130 incluido lifecycle debe pasar. |
| T133 | T115 | Completar regresiones de adaptador existente. |
| T134 | T133 | Adaptador y cierre de sesión correctos con dobles; no acredita sensor. |
| T135 | T115 | Regresiones de presupuesto ejecutadas, sin coincidir con edición T130. |
| T136 | T129,T134,T135 | Presupuesto aislado correcto; ordenar después de cambios compartidos de motor/GATT; no depende de T131. |
| T137 | T115 | Expectativas UI compilables/ejecutadas; T138 hace pasar las ausentes. |
| T138 | T132,T136,T137 | Presentación completa y tests UI correctos. |
| T139 | T132,T134,T136,T138 | Recorrido integrado y lifecycle correctos antes de suite/ensayo físico. |
| T140 | T138 | Revisión visual192/227dp; sin entorno queda pendiente. |
| T141 | T139 | Privacidad revisada; preparar exclusión release. |
| T142 | T139,T141 | Suite/APK y comprobación release actuales correctos. |
| T143 | T139,T140,T142 | Ensayo físico ejecutado en condiciones disponibles; sin hardware sigue pendiente. |
| T144 | T139,T142 | Reconciliar toda evidencia disponible e incluir resultado/bloqueo de T140/T143, sin marcarlas completas por documentar bloqueo. |
| T145 | T144 | Diff/alcance revisados y límites registrados, sin declarar feature cerrada con verificaciones pendientes. |

T130 se marca completada cuando sus regresiones están definidas, compilan y se han ejecutado, con los fallos por implementación ausente registrados. T131 hace pasar las de motor/writer y T132 las de propietario/lifecycle; T139 exige verde integrado. No usar pruebas omitidas ni un error de compilación como sustituto de una regresión ejecutable. Esta distinción evita el ciclo T130→T131→T132→T130.

### Grafo de ejecución restante

```mermaid
flowchart TD
    A[Base T112..T125 completada] --> B[T126 y T127]
    B --> C[T128] --> D[T129]
    A --> E[T133] --> F[T134]
    A --> G[T135]
    D --> H[T136]
    F --> H
    G --> H
    H --> I[T130: definir y ejecutar regresiones]
    I --> J[T131: migración]
    A --> J
    J --> K[T132: propiedad y verde lifecycle]
    A --> L[T137]
    K --> M[T138]
    L --> M
    M --> N[T139]
    M --> O[T140]
    N --> P[T141] --> Q[T142]
    Q --> R[T143: reloj y sensor]
    O --> R
    Q --> S[T144: evidencia y pendientes]
    R -. resultado o bloqueo documentado .-> S
    S --> T[T145]
```

La tabla concreta los prerrequisitos; el grafo agrupa la base completada y muestra el flujo. Un bloqueo físico/visual permite T144/T145 documentales, pero mantiene T140/T143 y los SC afectados pendientes; no convierte el cierre de documentación en cierre de NEXT-02.

G-ANDROID no se cierra con dobles, modelos negativos ni compilación de la sonda. Ante bloqueo de entorno, continuar tareas independientes y reportar las no ejecutadas.

## Ejemplos de paralelismo del desglose (trabajo implementado)

- US2: las tres tareas están completadas; no se propone nuevo paralelismo de implementación. Sus regresiones entran en T142, sin reabrirlas.
- US1: T126 modifica solo AesChallengeTest.kt y T127 solo G7ProofFlowTest.kt/AuthenticatedSessionResultTest.kt; ambos pueden empezar ahora tras T125 y reunirse antes de T128. No mover la comprobación de flujo cero04 a T126, pues compartiría archivo con T127.
- US3: T133 (G7BondManagerTest.kt), T135 (AuthenticationAttemptTest.kt/ConnectionAttemptTest.kt) y T137 (G7UiStateTest.kt/AuthenticationRecoveryTest.kt) pueden empezar ahora con archivos distintos tras T115. También son independientes de T126/T127; no compartir dobles mutables durante sus ediciones. Serializar T128/T129→T136 y T134→T136 porque comparten motor/GATT. T130 se ejecuta después de T136 y no coincide con T135 porque comparten ConnectionAttemptTest.kt. T131/T132 se hacen en secuencia.
- [P] se aplica solo a esas pruebas, no a integración o gates.

## Correspondencia con historial

| Trabajo previo | Sustitución activa sin duplicación |
| --- | --- |
| T001..018,T020..022,T024,T028,T029,T031,T044,T064,T078,T093 completadas | Conservar evidencia/casillas en historial; revisar diferencias T112/T123..T129, no reimplementar. |
| T019 y partes T026/T027/T030/T034/T037/T058/T072/T079/T087/T100 | T123..T132: tipos/flujo/resultado y migración compilable. |
| T025/T032/T033/T046/T056/T061/T062/T075/T076/T086/T090/T091/T099/T103/T104/T111 | T114..T122, preservación y gate B; garantías A de cero finalización tardía retiradas. |
| T038/T041/T042/T045/T059/T073/T088/T101 | T133/T134 y verificación T139/T143. |
| T035/T060/T074/T089/T102 | T130..T132: integración resultado/writer/admisión. |
| T039/T043/T063/T077/T092/T105 | T114/T115/T135/T136: espera acotada y persistencia separada. |
| T040/T047/T049/T050/T065..T068/T080..T082/T094/T095/T106/T107 | T130/T137..T139: pruebas completas y UX. |
| T048/T051..T057/T069..T071/T083..T085/T096..T098/T108..T110 | T140..T145: visual, privacidad, suite, hardware y evidencia. |

Cualquier subcaso previo no enumerado literalmente se contrasta por FR/SC en T112/T144; no reactivar una lista histórica ni asignar dos tareas al mismo cambio. Las dependencias B sustituyen las de A.

## Cobertura y estrategia de entrega

| Alcance | Tareas activas |
| --- | --- |
| FR-001/002/003;SC-002 | T123..T125 y T127..T129; preservar fixtures/crypto existentes. |
| FR-004/005/012;SC-001 | T126..T134 y T139/T143. |
| FR-006/007/008/009/015;SC-003/005 | T114/T115/T118/T130..T140. |
| FR-010/016;SC-006 | T114..T122/T131/T132; recibo, previo, recuperación y pendiente. |
| FR-011/013/014;SC-004 | T112/T113/T140..T145; límites y evidencia física separada. |

MVP sugerido: US1 sobre US2 y fundamentos válidos, incorporando las garantías de cancelación/admisión/UX de US3 necesarias para no entregar un estado falso. No habilitar una porción de aceptación sin persistencia real validada. Incrementos revisables: almacenamiento aislado → flujo sintético → integración tras gate → UI y ensayo real.

### Recuento y comprobación independiente

| Grupo | Total | Completadas | Pendientes | Criterio independiente |
| --- | --- | --- | --- | --- |
| Preparación/fundamentos | 11 | 11 | 0 | Evidencia previa T112..T122; gate backend solo en entorno ensayado. |
| US1, aceptación fiable | 7 | 7 | 0 | Extremo sintético independiente: cero éxito sin prueba04/aceptación/vínculo/recibo vigente y uno con todos; lifecycle T130/T132. |
| US2, intercambio válido | 3 | 3 | 0 | Fixtures independientes válidos/alterados, ceros/dominio/RNG y cero avance indebido; conservar regresión. |
| US3, terminación/recuperación | 8 | 7 | 1 | Plazos/errores/guardado retenido, cierres, dos entradas y recreación; UI española, salida libre y revisión visual separada. |
| Revisión transversal/física | 5 | 4 | 1 | Suite/privacidad actuales, ensayo real o pendiente explícito y trazabilidad FR/SC. |
| Total | 34 | 32 | 2 | IDs y casillas conservados. |

MVP de producto: US1 sobre US2 ya válida, con garantías imprescindibles de US3 de plazos, admisión, persistencia y UI. No entregar solo cálculo AES ni aceptación sin ciclo completo. Incrementos revisables: flujo sintético aislado → adaptador/presupuesto → migración y propiedad → UX/pruebas integradas → ensayo físico. Un ensayo con error verificable satisface solo la alternativa prevista de SC-004, no aceptación/interoperabilidad.

Validación de generación2026-11-02: formato de34 checkboxes, IDs únicos T112..T145, etiquetas de historia/rutas, preservación exacta de14 líneas completadas, cobertura de20 pendientes y grafo sin ciclos. No se ejecutaron pruebas Android ni implementación en este cambio documental. Sin hooks before_tasks/after_tasks: extensions.yml ausente. Siguiente paso: `$speckit-analyze` antes de implementar.


## Estado de implementación B — 2026-11-01

Completadas T112..T125: base, regresiones, tipos, backend/coordinador aislados, protección/recuperación y contexto de rondas por intento. Evidencia y límites en validation.md. ConnectionFailure conserva sus categorías existentes: pendiente es resultado de espera separado, no fallo remoto ni nueva excepción genérica.

T121/T122 completadas:16 escenarios/40 comprobaciones PASS en Android17/API37 x86_64, con fallo real de commit, caída durante XML incompleto, fronteras anterior/posterior, recuperación en proceso nuevo y namespace nuevo por matriz. G-ANDROID PASS en ese entorno; evidence/storage-android.json y validation.md conservan resultado y límites. No habilitar T131/T132 hasta cumplir sus demás dependencias.

T126 parcial: negativos AES ampliados, falta comprobar no04 en el flujo real. T133/T134 parciales: ObservedBondController/AndroidBondPlatform y pruebas de observación/inicio/cierre/permisos implementados; no conectados a GATT ni validados en reloj/sensor. No presentar adaptador como bonding real operativo.

T131/T132 y las tareas de integración/UX/lifecycle posteriores permanecen pendientes; no se conecta el nuevo writer al flujo existente. Sin aceptación física ni glucosa acreditadas. No se modifica checklist de requisitos.


### Cierre T121/T122 — 2026-11-01

Ambas tareas ejecutadas y verificadas. T112..T125 suman14/34 completadas; permanecen20 tareas pendientes. Compilación debug, pruebas JVM y compilación/manifiesto release correctos; sondas ausentes en release. G-ANDROID superado para el backend ensayado en emulador API37, sin acreditar reloj/sensor, UI/lifecycle integrado, otros sistemas ni corte de alimentación. No se activa el writer ni se adelanta T131/T132 por este cierre.

## Cierre de implementación disponible — 2026-11-02

T126..T139 y T141/T142/T144/T145 completadas con la evidencia de validation.md: desafío/aceptación con frontera de callback, bonding, presupuesto, writer confirmado, proveedor de proceso/admisión, UI y lifecycle. Suite178 pruebas sin fallos/errores/omitidas y APK/debug + compilación/manifiesto release correctos. Las clases/actividades Probe quedan excluidas de release. La derivación aislada interna conservada para tests criptográficos no es el camino de producción ni autoriza guardado.

T140 permanece pendiente: solo hay AVD de teléfono API37, sin reloj ni emulador Wear OS redondo para verificar192/227dp. Los tests de UI no la sustituyen. T143 permanece pendiente: no hay reloj conectado ni sensor disponible para esta sesión; no se ejecutaron MAN-01..05 ni se cierra SC-004/interoperabilidad. La reconciliación T144/T145 documenta esas ausencias sin dar la feature por cerrada. La repetición de sonda cifrada usa evidencia nueva separada, conservando el JSON previo; su resultado concreto y límites constan en validation.md.
