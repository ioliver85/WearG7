# Inventario y trazabilidad de la base

Referencia: `25f44f6`. Raíz de Kotlin: `app/src/main/java/com/example/wearg7/`.
«Conectado» significa alcanzable desde el recorrido principal, no validado con hardware.
«Aislado» significa utilidad implementada sin uso desde ese recorrido.

## Archivos de producción

| Archivo relativo a la raíz Kotlin | Clasificación | Responsabilidad / límite |
| --- | --- | --- |
| MainActivity.kt | Conectado | Permisos, composición, acciones de ajustes |
| MainViewModel.kt | Conectado | PIN, permisos, estados y arranque de intento |
| bluetooth/G7Scanner.kt | Conectado | Primer candidato BLE y timeout de búsqueda |
| bluetooth/G7GattClient.kt | Conectado | GATT, callbacks, CCCD, transporte y cierre |
| bluetooth/G7GattUuids.kt | Conectado | Validación de presencia de UUID y snapshots |
| bluetooth/G7BondManager.kt | Aislado | Consulta bondState; no inicia bonding |
| crypto/G7JPake.kt | Conectado, parcialmente | Sesiones/rondas/derivación; verifyPacket no usado por el motor |
| crypto/P256.kt | Conectado | Aritmética y codificación de puntos/escalares |
| crypto/ZeroKnowledgeProof.kt | Conectado, parcialmente | Creación de pruebas; verificación solo en pruebas/utilidades |
| crypto/PinCodec.kt | Conectado | Validación y conversión del código |
| crypto/SharedKeyDeriver.kt | Conectado | SHA256 de coordenada X truncado a 16 bytes |
| crypto/Sha256.kt | Conectado | Hash SHA-256 |
| crypto/AesChallenge.kt | Aislado | Respuesta AES a desafío; sin fast-auth conectado |
| crypto/EcdsaSignatureCodec.kt | Aislado | Conversión DER/raw64, sin autenticación de certificados |
| crypto/G7PairingData.kt | Aislado | Contenedor de datos no instanciado en recorrido |
| crypto/G7CertificateAuthenticator.kt | Esqueleto | description devuelve un marcador TODO |
| glucose/G7EgvParser.kt | Aislado | Parser sintético, sin consumidor en app |
| glucose/GlucoseReading.kt | Aislado | Modelo de lectura del parser |
| glucose/G7BackfillParser.kt | Esqueleto | Interface G7BackfillClient y objeto parser vacíos |
| logging/G7Logger.kt | Conectado | Log solo debug; incluye detalles con identificadores |
| protocol/G7Commands.kt | Conectado | Comandos de inicio de las tres rondas |
| protocol/G7ConnectionState.kt | Conectado | Estados del recorrido |
| protocol/G7PairingEngine.kt | Conectado | Secuencia de intercambio y derivación local |
| protocol/G7StateMachine.kt | Conectado | Orquestación, Mutex y guardado de credenciales |
| protocol/G7Transport.kt | Conectado, parcialmente | Interfaz y Notification; FakeG7Transport/ScriptedResponse son auxiliares aislados |
| protocol/PacketAssembler.kt | Conectado | Fragmentación y ensamblado por longitud |
| protocol/G7ProtocolException.kt | Aislado | Tipo de excepción sin uso en recorrido |
| service/G7ConnectionService.kt | Esqueleto | Servicio declarado; onBind retorna null, sin conexión continua |
| storage/CredentialStore.kt | Conectado, parcialmente | save activo; load/clear sin uso en recorrido |
| storage/G7Credentials.kt | Conectado | Clave y metadatos locales |
| ui/G7App.kt | Conectado | Selección de pantalla inicial/conexión |
| ui/G7UiState.kt | Conectado | Mensajes y acciones por estado |
| ui/G7Theme.kt | Conectado | Colores y tema Wear Compose |
| ui/PairingScreen.kt | Conectado | Código y botón de inicio |
| ui/ConnectionScreen.kt | Conectado | Progreso, mensajes, reintento/ajustes |
| ui/GlucoseScreen.kt | Esqueleto | Texto «Sin lectura», sin navegación |

Otros archivos de `app/src/main`: AndroidManifest.xml (actividad, servicio, permisos,
standalone y backup deshabilitado), res/values/strings.xml (nombre WearG7) y
res/values/themes.xml (tema base). Todos conectados mediante Android.

## Trazabilidad de requisitos

| Requisito | Fuente principal | Evidencia y límite |
| --- | --- | --- |
| FR-001 | MainViewModel.onPinChanged; ui/PairingScreen | Inspección; sin prueba de foco/interacción real |
| FR-002 | MainActivity.requiredPermissions/onCreate; MainViewModel.onPermissionsResult | Inspección; sin prueba instrumentada |
| FR-003 | protocol/G7StateMachine.startDiscovery; bluetooth/G7Scanner | Inspección; sin prueba de scanner real |
| FR-004 | protocol/G7ConnectionState; G7StateMachine; G7PairingEngine | Motor sintético y proyección parcial UI; no todas las transiciones probadas |
| FR-005 | G7PairingEngine; G7StateMachine; storage/CredentialStore | Clave de 16 bytes probada; cifrado/guardado real no probado |
| FR-006 | ui/G7UiState; ConnectionScreen; MainViewModel.retry | Inspección; UI tests solo Scanning y servicios encontrados |
| FR-007 | glucose/G7EgvParser y GlucoseReading | Dos unit tests; aislado y sin validación física |
| FR-008 | inventory.md y contracts/ | Inventario cotejado contra árbol real |
| FR-009 | research.md GAP-01/02/05; contracts/pairing-and-ui.md | Inspección de llamadas; ausencia de confirmación y de recepción |
| FR-010 | validation.md; tasks.md; quickstart.md | Resultados de ejecución separados de tareas pendientes |

## Inventario de pruebas

Raíz: `app/src/test/java/com/example/wearg7/`. Los resultados de ejecución se registran
en `validation.md`; los siguientes números describen los métodos existentes.

| Archivo | Métodos | Qué comprueba |
| --- | --- | --- |
| bluetooth/G7GattUuidsTest.kt | 2 | Servicio completo y características ausentes |
| crypto/AesChallengeTest.kt | 1 | Vector sintético AES sin padding |
| crypto/EcdsaSignatureCodecTest.kt | 1 | Conversión DER/raw y vuelta |
| crypto/G7JPakeTest.kt | 3 | Tamaño, prueba local e igualdad de punto de dos sesiones sintéticas con R3 genérica |
| crypto/P256Test.kt | 3 | Serialización de puntos y coordenada X |
| crypto/PinCodecTest.kt | 2 | Conversión ASCII y escalar de 32 bytes |
| crypto/Sha256Test.kt | 1 | Vector conocido SHA-256 |
| crypto/SharedKeyDeriverTest.kt | 1 | Derivación de clave desde punto sintético |
| crypto/ZeroKnowledgeProofTest.kt | 2 | Prueba válida y partyId incorrecto |
| glucose/G7EgvParserTest.kt | 2 | Payload nominal y tendencia desconocida/displayOnly |
| protocol/G7PairingEngineTest.kt | 1 | Recorrido feliz sintético, metadatos, clave, estados y comandos |
| protocol/PacketAssemblerTest.kt | 2 | Ensamblado y fragmentación nominales |
| ui/G7UiStateTest.kt | 2 | Mensajes de búsqueda y servicios encontrados |

Total: 13 clases, 23 métodos. No hay pruebas instrumentadas en el árbol.
