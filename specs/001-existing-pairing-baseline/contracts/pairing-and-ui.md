# Contrato observado: interfaz, BLE y derivación local

Referencia: `25f44f6`. No constituye especificación oficial ni interoperabilidad validada.
Raíz de fuentes: `app/src/main/java/com/example/wearg7/`.

## Interfaz (FR-001 a FR-006, FR-009)

- `MainActivity`: solicita SCAN/CONNECT desde Android 12; antes, ubicación fina.
- `MainViewModel.onPinChanged`: acepta hasta cuatro caracteres que cumplen `Char.isDigit`.
- `PairingScreen`: botón habilitado con longitud 4 y permisos; campo real de 1 dp,
  cuatro celdas visibles; no hay petición explícita de foco. Validación táctil pendiente.
- `G7App`: Idle abre PairingScreen; cualquier otro estado abre ConnectionScreen.
- Estados ocupados muestran progreso; servicios encontrados y clave lista muestran
  VOLVER A BUSCAR. Error muestra REINTENTAR; abre ajustes si el mensaje contiene
  exactamente «Bluetooth». Reintentar llama de nuevo a startDiscovery con el PIN en memoria.
- La pantalla de error no permite editar el PIN ni volver a pedir permisos mediante
  una acción dedicada. No existe navegación a GlucoseScreen.
- SharedKeyReady muestra «Emparejado / Clave compartida guardada». Significa retorno local
  del motor y llamada a save; no prueba autenticación mutua ni recepción de glucosa.

## Descubrimiento

`G7Scanner`: primer anuncio del servicio `0000FEBC-0000-1000-8000-00805F9B34FB`;
SCAN_MODE_LOW_LATENCY; límite por defecto 12 s; detiene scan al cerrar el flujo.
No filtra por PIN, nombre ni identidad concreta del sensor.

`G7GattUuids.validateDexcomServices` exige el servicio principal
`F8083532-849E-531C-C594-30F1F86A4EA5` y presencia de características:

| Nombre | UUID |
| --- | --- |
| ControlData | F8083534-849E-531C-C594-30F1F86A4EA5 |
| Authentication | F8083535-849E-531C-C594-30F1F86A4EA5 |
| Backfill | F8083536-849E-531C-C594-30F1F86A4EA5 |
| CryptoData | F8083538-849E-531C-C594-30F1F86A4EA5 |

Solo comprueba presencia de UUID. Las propiedades y el CCCD se usan después:
habilita notificaciones en CryptoData y Authentication; usa indicaciones si la
característica las soporta, notificaciones en otro caso. CCCD estándar 0x2902.

## Transporte e intercambio

`G7Transport`: `write(UUID, ByteArray)` suspendible y flujo `G7Notification`.
`G7GattConnection` fija payloadSize=20; no negocia MTU. El código usa callbacks GATT
para completar escrituras. El contrato de pruebas es sintético.

1. Suscribir el inbox a las notificaciones antes de iniciar las rondas.
2. Escribir Authentication `0A 00`; recibir 160 bytes en CryptoData; enviar R1 local.
3. Escribir Authentication `0A 01`; recibir 160 bytes; enviar R2 local.
4. Escribir Authentication `0A 02`; recibir 160 bytes de R3 remota.
5. Derivar punto compartido y clave = primeros 16 bytes de SHA256(coordenada X de 32 bytes).
6. Crear y enviar R3 local fragmentada; retornar credenciales sin esperar confirmación.

Cada paquete serializa punto público raw64 + punto de prueba raw64 + escalar32.
`Packet.parse` exige exactamente 160 bytes. `PacketAssembler` acumula hasta la longitud,
devuelve el prefijo y descarta el sobrante. Rechaza fragmentos vacíos; fragmentación de
salida exige tamaño máximo positivo. Recepción de cada ronda limitada a 20 s.
El inbox no tiene cota y descarta notificaciones de otras características al buscar una.

El PIN se convierte desde bytes UTF-8 a entero positivo (los tests usan dígitos ASCII).
La sesión genera dos rondas locales; R3 usa una base compuesta y un nonce fijo en
`createDexcomRound3Packet`. El motor no invoca `verifyPacket` sobre pruebas remotas.
La corrección criptográfica de este recorrido con sensor real no está acreditada.

## Persistencia y terminación

`G7StateMachine` llama a CredentialStore.save y publica SharedKeyReady; cierra GATT en
finally del bloque de emparejamiento. No reutiliza las credenciales guardadas al arrancar.
Hay timeout de servicios de 10 s tras conectar; no límite propio para conexión inicial,
escritura ni descriptor. El timeout de servicios devuelve Error sin cerrar directamente
el enlace; desconexión no resuelve explícitamente las escrituras pendientes.
Estas son limitaciones observadas, no garantías de terminación.

## Evidencia

`G7GattUuidsTest` comprueba servicio completo/características ausentes.
`G7PairingEngineTest` comprueba un recorrido sintético, clave de 16 bytes, metadatos,
estados de ronda y comandos. No comprueba igualdad con una clave remota ni aceptación.
`G7UiStateTest` comprueba mensajes para Scanning y DexcomServicesReady.
Ver `../validation.md` para resultado de ejecución y límites.
