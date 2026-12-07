# Modelo de datos y estados — NEXT-02

Modelo objetivo con componentes parcialmente implementados; no acredita integración. Revisión: 2026-11-02. [Especificación](spec.md), [contratos](contracts/sensor-authentication.md). El contrato vigente B al final sustituye las invariantes históricas A de persistencia; las precisiones de continuidad siguientes rigen la integración.

## Precisiones vigentes de integración

| Entidad/relación | Estado actual y regla objetivo |
| --- | --- |
| AuthenticationAttempt | Compartir una sola identidad y reloj entre máquina, motor, prueba, stager y publicación. StartedAt corresponde al hito StartingJPake, sin renovar por fases. El contador privado del motor no puede crear un segundo intento independiente. |
| Evidencia de respuesta AES | Capacidad interna del coordinador ligada a intento, prueba válida y terminación real de write04. No es dato persistido ni visible; un enum de fase o booleano arbitrario no la sustituye. |
| RemoteAcceptance | Mensaje05 recibido en ventana habilitada por esa terminación, con dominio/política válidos; conservar orden de llegada frente a escritura. No elevar un adelantado al consumirlo más tarde. |
| BondObservation | Dispositivo de la sesión, observador único, estado, propiedad de solicitud y generación; None inicial no indica rechazo humano. Bonding→None observado termina vinculación fallida sin atribuir quién la rechazó. |
| Proveedor de proceso | Una instancia con applicationContext posee backend/stager/coordinador, recuperación inicial y admisión global. Ninguna referencia a Activity/ViewModel; sin secretos en estado de presentación. |
| Reserva de admisión | Recuperando → Disponible → SesiónActiva → Disponible, o SesiónActiva → PublicaciónPendiente → Disponible tras resolución verificable. Unresolved permanece bloqueado; canAdmit de publicación por sí solo no reserva sesión. Todas las entradas usan adquisición atómica sin cola. |
| Estado de producto | Fase de sesión y terminal de espera separados de aceptación histórica/resolución. La resolución Confirmed posterior a StoragePending no convierte terminal en Succeeded. Empty/LegacyUnconfirmed permiten iniciar un intercambio nuevo sin elevar confianza; Unresolved impide iniciarlo. |

`AuthenticationTerminal.Succeeded` y `PublicationWaitOutcome.Completed` son nombres distintos del mismo éxito completo, no dos éxitos emitidos. `PublicationResolution`/`RecoveryOutcome` son ejes independientes. Control cifrado schema1 y CredentialRecord schema2 ya existen; no migrar números ni persistir identidad de intento/reloj/token. El primer `beginPersistence` del stager inicia los5s que comparten preparación y publicación.

Esta revisión no altera formato durable ni garantías aprobadas. G-ANDROID PASS previo cubre el backend aislado en el entorno registrado, no estas nuevas relaciones integradas. El resto del documento conserva el modelo original y su sustitución B explícita.

**Correspondencia implementada (2026-11-02)**: `ResponseCompletion` liga la prueba al callback04; `G7Notification.sequence` es un ordinal efímero del transporte para ordenar llegada/callback, no un id remoto ni dato persistido. `ConfirmedPublication` agrupa resultado e intento para el writer. `StorageStatus` describe recuperación/admisión/resolución, distinto del terminal de sesión. `AdmissionBlocked` informa un intento no admitido por ocupación y no inventa una escritura incierta propia. `AuthenticationProcessProvider` conserva la reserva hasta cerrar sesión y resolver publicación. Verificación actual y límites físicos en validation.md; no cambia el formato cifrado.

## Entidades y relaciones

| Entidad | Campos | Reglas/ciclo de vida |
| --- | --- | --- |
| AuthenticationAttempt | attemptId local, fase, startedAtMonotonic, deadline, terminal | Un intento activo; terminal único; deadline inmutable desde StartingJPake. No persistir id ni reloj monotónico. |
| ValidatedRound | ronda 1..3, publicPoint, proofPoint, response, peerId, validación | Solo se construye tras longitud/dominio/identidad/ecuación correctos; asociada a un intento. R3 conserva contexto de bases. |
| ProvisionalSessionMaterial | escalares, código en memoria, rondas, punto compartido, clave candidata de 16 bytes, token local8 | Nunca pasa a CredentialWriter; no logs/toString de contenido; descartar al terminar y limpiar buffers mutables cuando sea posible. |
| RemoteKeyProof | attemptId, tokenCheckPassed, momento de comprobación | No contiene bytes para UI; solo válido tras verificar AES del token fresco del intento. |
| RemoteAcceptance | attemptId, authStatus, bondStatus, policyBranch, receiptPhase | Solo desde mensaje válido posterior al desafío respondido; no crear desde callback de escritura. |
| BondRequirement | NotRequired, ExistingRequired, AwaitingReady, Required | Derivado de tabla de protocolo y estado Android; no del nombre publicitario. |
| BondObservation | target interno, attemptId, None/Bonding/Bonded, initiatedByAttempt | Receptor por intento, dispositivo y generación filtrados. None no demuestra por sí solo rechazo humano. |
| AuthenticatedSessionResult | credencial candidata, RemoteKeyProof, RemoteAcceptance, bondSatisfied | Construcción restringida al coordinador que ha comprobado toda la política; dato interno, no registrable. |
| CredentialRecord | schemaVersion=2, trust, clave16, dirección/nombre existentes | En almacén cifrado; trust=RemoteAccepted solo para resultados confirmados. Ausencia de versión/marca → LegacyUnconfirmed. La preparación de una transacción no es un registro activo: load() excluye candidatos no publicados y conserva el registro previo recuperable según el contrato. |
| AuthenticationFailure | fase, categoría, recovery, evidencia estructural opcional | Sin secretos, bytes remotos ni identidad personal. La categoría no atribuye causas no probadas. |
| ValidationEvidence | caseId, synthetic/physical, referencia/revisión, versión app/reloj/sistema/variante no identificativa, condiciones, esperado/observado, tiempo, resultado | Solo documentación sin datos personales; versiones o condiciones desconocidas se indican, no se inventan. |

No persistir todos estos objetos: únicamente CredentialRecord continúa en almacenamiento cifrado local para el mismo propósito de credencial de sesión. El resto dura el intento o el informe no identificativo de validación; no hay destino externo nuevo. Limpieza del material en memoria no garantiza borrado físico de copias inmutables de JVM.

## Transiciones

```text
Entrada → búsqueda → enlace → servicios → preparación
   → StartingJPake [cierra presupuesto inicial y abre plazo auth]
   → R1 recibida/verificada → R1 enviada
   → R2 recibida/verificada → R2 enviada
   → R3 recibida/verificada → derivación provisional → R3 enviada
   → SolicitudAES → VerificaciónRemota → RespuestaAES
   → EsperandoAceptación
      → Aceptación + política de vínculo satisfecha → Persisting [activo,≤min(5s,restante)] → recibo vigente → Autenticado
      → PeticiónBond válida en ruta permitida → Bonding → nueva comprobación de política
      → RamaCertificadosR5NoDisponible/variante no soportada → Error
```

Desde toda fase activa: fallo, vencimiento o desconexión → Error; cancelación voluntaria → Cancelado y entrada editable. Un estado terminal no vuelve a fase activa por un evento tardío. StartingJPake es hito de NEXT-01, no resultado de autenticación.

## Invariantes

1. No derivar a partir de R3 inválida ni transmitir la ronda local siguiente tras una prueba rechazada.
2. RemoteKeyProof y RemoteAcceptance deben pertenecer al intento activo. Un mensaje 05 adelantado no se guarda para usarlo después como aceptación.
3. Bonded sin comprobación AES y aceptación nunca construye AuthenticatedSessionResult.
4. El nuevo plazo cubre rondas, cálculos, confirmación, espera humana de vínculo y decisión terminal; ningún cambio de fase lo reinicia.
5. Solo el resultado confirmado llega a Persisting, que es una fase activa y cancelable con deadline min(deadlineAuth,inicio+5s). La autorización no es terminal; éxito exige recibo vigente antes del plazo. Invalidación y publicación se cercan por generación; un escritor tardío no puede activar candidato ni sobrescribir el siguiente intento. El gate del contrato exige probarlo con backend real.
6. LegacyUnconfirmed no se eleva por migración ni por cargar el registro; requiere nuevo intercambio aceptado.
7. Fallar antes de completar reemplazo conserva el registro previo; fallar persistencia no muestra éxito.
8. No emitir lecturas ni tratar Autenticado como recepción de glucosa.
9. No eliminar automáticamente vínculo del sistema ni credencial anterior tras un rechazo.
10. Un broadcast de bonding puede ocurrir después de cancelar: se ignora para el intento terminado y se relee el estado real en el siguiente.

## Publicación y recuperación — FR-015/016

- PreparedCredentialCandidate ya existe: slot aislado y propiedad efímera; nunca es recibo ni registro activo.
- PublicationReceipt es un concepto objetivo, con vínculo verificable al registro durable y operación vigente. No se construye desde attemptId. Su formato depende del mecanismo pendiente; no persistir reloj monotónico ni id de intento.
- CandidateRecovery tiene implementación parcial de limpieza acotada; completar comprobaciones de reinicio y conservación de activo/previo y candidatos ajenos. Nunca promover prepared por fecha u orden.

Transición exigida: prepared → publicación durable vigente → activo; prepared → fallo/cancelación/vencimiento → abandonado → retirada acotada. El segundo recorrido nunca llega a activo por escritura tardía o reinicio. La flecha de publicación es el gate abierto, no una operación disponible. Recargar confianza histórica nunca crea aceptación para la sesión actual.

## Modelo vigente B — aprobado el 2026-11-01

Sustituye invariante5, la transición Persisting y el ciclo de publicación A anteriores.

| Entidad | Datos y reglas |
| --- | --- |
| WaitOutcome | Completed/Failed/Cancelled/StoragePending; terminal único inmutable. |
| PersistenceOperation | UUID opaco local, estado, candidato y resolución; no es attemptId remoto. Una operación final pendiente impide nueva admisión. |
| PublicationControl | Versionado y cifrado; secuencia durable, referencias actual/previo y UUID de operación. No contiene PIN/token/reloj monotónico. |
| PublicationReceipt | Evidencia de operación/control durable real; no construido desde Long de intento. |
| RecoveryOutcome | ConfirmedHistorical/PreviousRecovered/Unresolved; jamás autentica sesión actual. |

Preparing → Prepared → FinalWriteInFlight → Confirmed/Failed/Unresolved. Cancelar antes del inicio lógico final impide transición final. Después, la espera termina StoragePending si falta recibo, mientras operación continúa. Recibo tardío resuelve guardado sin mutar terminal; no existe escritor antiguo una vez admitido intento posterior.

Cargar control durable verificado permite aceptación histórica, incluso tardía. Prepared nunca se selecciona por fecha/orden. Previo permanece recuperable; corrupción/ambigüedad no resueltas mantienen bloqueo de admisión con UI libre. Catálogo excluye actual/previo/pendiente de limpieza.
