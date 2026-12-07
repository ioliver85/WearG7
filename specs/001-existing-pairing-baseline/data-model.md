# Modelo de datos y estados observados

Todos los tipos están bajo `app/src/main/java/com/example/wearg7/`. No se proponen
migraciones ni nuevos campos.

| Entidad / fuente | Campos y reglas observadas | Uso / persistencia |
| --- | --- | --- |
| `crypto/G7PairingData.kt` | pin String; serial, gtin y sensorCode String opcionales | Tipo aislado, sin llamadas productivas |
| PIN en `MainViewModel.kt` | Estado String inicialmente vacío; acepta longitud <=4 y `Char.isDigit`; el codec exige exactamente 4 dígitos y usa bytes UTF-8 | Memoria, no persistido como PIN |
| `bluetooth/DiscoveredService` en `G7GattUuids.kt` | uuid UUID y conjunto de UUID de características | Snapshot de descubrimiento, sin propiedades/CCCD |
| `protocol/G7Notification` en `G7Transport.kt` | characteristic UUID, payload ByteArray | Flujo de notificaciones, sin almacenamiento duradero |
| `protocol/G7Write` en `G7Transport.kt` | characteristic UUID, payload ByteArray | Modelo de escritura usado por el transporte de pruebas |
| `crypto/G7JPake.Packet` | publicPoint P-256, proofPoint P-256, proofScalar; serialización de 160 bytes: 64+64+32 | Intercambio en memoria |
| `crypto/G7JPake.Session` | round1 y round2; cada Round contiene privateScalar y Packet | Sesión local efímera |
| `storage/G7Credentials.kt` | sharedKey ByteArray; deviceAddress y deviceName opcionales | El motor genera 16 bytes; el tipo no impone longitud; `CredentialStore` cifra preferencias |
| `glucose/GlucoseReading.kt` | glucoseMgDl Int, trendRate Double?, timestamp Instant, predictedGlucose Int?, algorithmState Int, displayOnly Boolean | Salida de parser aislado; sin repositorio de lecturas |
| `ui/G7UiState.kt` | title, body, pin, primaryAction; showRetry, showBluetoothSettings, isBusy, hasPermissions | Proyección de estado y PIN/permisos; sin persistencia |

## Estado de conexión

`protocol/G7ConnectionState.kt` define:

```text
Idle → Scanning → SensorFound(name?, address) → Connecting → DiscoveringServices
→ DexcomServicesReady(name?, address) → StartingJPake → JPakeRound1 → JPakeRound2
→ JPakeRound3 → DerivingSharedKey → SharedKeyReady(name?, address)
```

`Error(message)` representa fallos manejados. No hay estado «recibiendo glucosa»,
reconexión ni autenticación remota confirmada. Connecting y DiscoveringServices se
publican antes de llamar a `connectAndDiscover`; una UI puede no dibujar cada estado
transitorio. El Mutex serializa intentos; no descarta necesariamente clics encolados.

La capa de permisos puede fijar Error antes del inicio. Las validaciones previas y el
resultado Error de GATT fijan Error; las excepciones dentro del bloque de emparejamiento
también. Las excepciones de escaneo quedan fuera de ese bloque. No se promete que todo
fallo o cancelación termine en Error.

## Persistencia

`CredentialStore.save` escribe shared_key (Base64), device_address y device_name en
`wearg7_credentials` mediante preferencias cifradas y MasterKey. La escritura usa `apply`;
no hay confirmación de persistencia duradera en las pruebas actuales. `load` y `clear`
existen, pero no son llamadas por el recorrido principal. La app inicia de nuevo en Idle;
no restaura una conexión automáticamente al encontrar credenciales.
