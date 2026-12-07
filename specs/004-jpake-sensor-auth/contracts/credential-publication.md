# Contrato de publicación — NEXT-02

Opción B aprobada expresamente el 2026-11-01. Revisión2026-11-02: backend/coordinador aislados implementados; G-ANDROID PASS previo en Android17/API37 x86_64 según validation.md y evidence/storage-android.json (16 escenarios/40 comprobaciones). Integración con autenticación/UI/lifecycle pendiente. Sustituye la garantía A de ausencia absoluta de publicación tardía.

## Estados y resultados

Separar resultado terminal de espera (Completed/Failed/Cancelled/StoragePending) y estado de operación (Preparing/Prepared/FinalWriteInFlight/Confirmed/Failed/Unresolved). StoragePending muestra «Guardado pendiente de comprobar» con causa estructural. Resolverlo después no convierte ese terminal en Completed. Aceptación remota y persistencia son hechos distintos.

Solo aceptación actual, prueba de clave y vínculo satisfechos autorizan guardar. Una clave local, prepared o id de intento no son recibo.

## Mecanismo candidato

Conservar EncryptedSharedPreferences y catálogo. Preparar registros cifrados aislados e inmutables. Un control cifrado único contiene versión de formato, secuencia durable, referencias opacas a actual/previo y UUID de operación final. No son attemptId ni reloj monotónico. El control es el único selector; nunca promover prepared por fecha u orden.

Un coordinador único arbitra bajo exclusión breve cancelación/plazo e inicio lógico final. Antes de ese hito cancelar impide iniciarla; después puede terminar tarde incluso si aún no entró en la API nativa. E/S fuera del bloqueo y del hilo principal; un trabajador final sin cola. No admitir otra autenticación mientras quede operación sin resolver, incluyendo recuperación inicial. El usuario puede salir de pantalla.

Actualizar control mediante commit y comprobar resultado real. Recibo opaco ligado a UUID de operación, secuencia y referencias escritas; no es un Long ni PreparedCredentialCandidate. El punto durable es la actualización confirmada del control: puede ocurrir tarde. No se atribuye atomicidad conjunta con deadline/cancelación a commit.

commit=false o excepción no prueban rollback ni convierten la caché en memoria en evidencia durable. Comprobar recuperación en proceso nuevo cuando proceda; hasta resolver, mantener Unresolved y bloquear otra publicación. No hay máximo garantizado para resolución física. No añadir otro marcador como si eliminase incertidumbre.

## Plazos y recuperación

Esperar hasta min(deadlineAuth,inicioPersistencia+5s). Solo recibo válido a tiempo, aceptación actual, vínculo y ausencia de cancelación previa producen Completed. A igualdad gana vencimiento. Si la escritura empezó y falta confirmación: StoragePending, incluso al cancelar/desconectar. Cancelación abandona espera en ≤2s y cierra recursos Bluetooth sin esperar E/S ni prometer rollback. Confirmación tardía informa resolución histórica sin éxito retroactivo.

En proceso nuevo validar control cifrado, formato, secuencia y registros completos antes de admitir intentos. Publicación final válida es aceptación histórica, nunca autenticación actual. Conservar previo recuperable; ante corrupción nueva usar previo verificable. Si control/resultado no son verificables, conservar incertidumbre y registros necesarios; no borrar para desbloquear. La recuperación real del control debe demostrarse; no se garantiza por este texto.

Limpieza acotada excluye actual, previo y operación pendiente; solo retira huérfanos no referenciados. Mantener cifrado; excluir PIN, token, transcripción, attemptId y reloj monotónico persistidos.

## Matriz obligatoria

| Caso | Resultado |
| --- | --- |
| Cancelación/plazo antes de inicio lógico final | Cero escritura final y previo conservado. |
| Cancelación,5s o119→120s tras inicio final | Pendiente si falta confirmación; salida acotada; cero admisión/cola nueva. |
| Recibo a tiempo | Un éxito completo. |
| Recibo tardío | Terminal inmutable; resolución histórica; admisión tras resolver. |
| Fallo/retorno perdido durante commit | No inferir rollback; recuperar durable o mantener incertidumbre. |
| Caída/reinicio por frontera y corrupción | Proceso nuevo valida control/registro; previo verificable o pendiente; nunca promover prepared. |
| Intentos durante E/S retenida | Un trabajador, cero cola; sin escritor antiguo después de admitir siguiente. |

Regresiones con barreras/tiempo virtual y sonda cifrada aislada con proceso nuevo. G-ANDROID ya tiene PASS registrado solo para el backend y entorno ensayados; conservar evidencia T121/T122. Integración final exige además T128/T129/T130/T134/T136 y propiedad global T132; aprobar B o el PASS del backend no acredita ese recorrido. Si cambia el mecanismo, revalidar casos afectados y matriz completa cuando corresponda.

## Integración vigente — 2026-11-02

La reserva global se adquiere antes de buscar sensor, no al comenzar publicación. `canAdmit` del coordinador no es adquisición atómica de sesión; el proveedor de proceso comparte esa reserva con todos los ViewModels/entradas públicas. Recuperar una sola vez fuera de UI antes de permitir admisión. Empty/LegacyUnconfirmed no acreditan autenticación, pero permiten nuevo intercambio; Unresolved bloquea sin borrar registros.

Usar el mismo AuthenticationAttempt en motor/stager/coordinador. El stager inicia la ventana local de5s antes de preparar; publish consume lo restante y no la reinicia. Resultado de guardado, terminal de espera y aceptación histórica se publican por separado. Cerrar una pantalla no cancela el worker final ni crea otro coordinador. Una resolución confirmada libera admisión solo una vez terminada la sesión anterior; fallo no verificable mantiene pendiente y salida libre.
