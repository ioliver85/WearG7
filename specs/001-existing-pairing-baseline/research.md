# Investigación y decisiones de la base existente

Fecha: 2026-10-28. Fuente: código local en `25f44f6`, pruebas del repositorio e inspección
de las llamadas. Sin documentación del fabricante ni capturas de sensor. Los formatos
observados describen esta implementación y no validan el protocolo externo.

## Decisiones de documentación

### D-01 — Reconstruir sin reimplementar

- **Decision**: Tratar `001` como una base retrospectiva y preservar aplicación y pruebas.
- **Rationale**: El usuario quiere continuar con Spec Kit desde código ya escrito.
- **Alternatives considered**: Fingir desarrollo desde cero perdería trazabilidad; completar
  glucosa y autenticación ampliaría el encargo.

### D-02 — Separar tres niveles de avance

- **Decision**: Diferenciar código presente, pruebas sintéticas ejecutadas e interoperabilidad
  física. Estado de cada comprobación en `validation.md`.
- **Rationale**: El motor retorna una clave después de enviar la ronda 3 sin esperar
  confirmación. No llama a `verifyPacket` para las pruebas recibidas.
- **Alternatives considered**: Dar «Emparejado» por autenticación mutua carece de evidencia.

### D-03 — Mantener los contratos observados y las limitaciones explícitas

- **Decision**: Conservar secuencia, formatos, límites y unidades como contratos del código.
- **Rationale**: Permite detectar diferencias futuras sin convertir inferencias en autoridad
  sobre el sensor. El nonce fijo de ronda 3 es un hecho del código, no una recomendación.
- **Alternatives considered**: Justificar retrospectivamente cada decisión criptográfica
  sin evidencia histórica o externa sería especulativo.

### D-04 — No convertir esqueletos en funcionalidades

- **Decision**: Parser EGV, desafío AES y codec ECDSA son utilidades aisladas; certificados,
  servicio, backfill y pantalla de glucosa no son recorridos operativos.
- **Rationale**: No tienen llamadas desde el flujo principal o están vacíos.
- **Alternatives considered**: Deducir una hoja de ruta de sus nombres impondría requisitos
  nuevos no acordados.

### D-05 — Usar la resolución de feature de Spec Kit

- **Decision**: Crear `specs/001-existing-pairing-baseline`, rama homónima y selección local
  `.specify/feature.json` (ignorada por Git). En otro checkout se selecciona por variable.
- **Rationale**: Los scripts instalados resuelven por directorio/selector local y no requieren
  que coincidan los nombres de rama y feature. No hace falta instalar extensiones.
- **Alternatives considered**: Depender solo del nombre de rama no basta en esta instalación.

## Gaps heredados y siguientes features candidatas

Esta lista es un registro de hallazgos. No ordena implementar nada en esta feature.

| ID | Observación y fuente | Impacto / siguiente alcance candidato |
| --- | --- | --- |
| GAP-01 | `G7PairingEngine.pair` no invoca `G7JPake.verifyPacket`; `createDexcomRound3Packet` usa nonce fijo | Revisar y validar autenticación y parámetros criptográficos con evidencia independiente |
| GAP-02 | `pair` retorna tras escribir ronda 3, sin confirmación; `G7UiState` muestra «Emparejado» | Definir aceptación remota y lenguaje de estado antes de declarar autenticación |
| GAP-03 | Conexión inicial, escrituras y CCCD sin timeout propio; timeout de servicios responde sin cerrar directamente; desconexión no completa pendientes; excepciones de escaneo y cancelación no se manejan de forma uniforme | Feature de ciclo de vida, límites y recuperación con pruebas negativas |
| GAP-04 | Scanner/GATT y estado de servicios registran direcciones en debug | Minimizar diagnósticos e identificadores según la constitución |
| GAP-05 | `G7EgvParser` aislado; pantalla dice «Sin lectura» y no está en `G7App`; servicio y backfill son esqueletos | Especificar recepción/visualización y antigüedad; servicio y backfill requieren alcance propio |
| GAP-06 | `PacketAssembler.append` descarta sobrantes; parser EGV sin CRC/rangos/validación de estado | Definir contrato real de tramas, rechazos y datos admitidos antes de integrar lecturas |
| GAP-07 | No tests de scanner/GATT/state machine/almacenamiento cifrado real; motor solo tiene escenario sintético feliz | Ampliar evidencia para los cambios que se soliciten, sin afirmar cobertura integral |
| GAP-08 | Entrada oculta de 1 dp sin petición de foco; error por permisos no vuelve a solicitar permisos; signo ! también en éxito con reintento; algunos errores técnicos en inglés | Validar uso real en reloj y especificar mejoras de interacción y traducción |

El compilador puede emitir avisos de APIs obsoletas de GATT y security-crypto; se registran
como deuda técnica observada, no como razón para migrar dependencias en este encargo.

## Preguntas futuras que no bloquean esta base

Modelo/versión del reloj y sensor, confirmación real del emparejamiento, umbral de antigüedad
de lecturas y necesidad de segundo plano/backfill deben definirse en la feature que los use.
No se inventan respuestas para una capacidad que todavía no está integrada.
