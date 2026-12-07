# T032/T061 — Preparación aislada y frontera de publicación

Estado: preparación y limpieza de candidatos catalogados probadas en JVM; adaptador Android compilado,
sin prueba en dispositivo. Publicación **no implementada**; gate sin superar.
Rigen spec.md, plan.md y el contrato vigente: no se cambia ninguna garantía.

## Recorrido implementado

`AuthenticatedSessionResult` → comprobar intento → Persisting → copia temporal
en trabajador único/sin cola → fichero cifrado nuevo → candidato preparado.

- `CredentialCandidateStager` recibe el tipo de resultado confirmado y el intento;
  rechaza ids distintos antes de E/S. No recibe G7Credentials provisional ni
  admite una función para escribir el registro activo. Las fábricas/coordinador
  de autenticación siguen pendientes: este tipo no acredita sensor real.
- `EncryptedCredentialCandidateBackend` crea `wearg7_prepared_<UUID>` con cifrado
  Android existente y estado `prepared`, sin PIN/token/transcripción ni
  attemptId/reloj persistidos. UUID es identificador de almacenamiento opaco.
- Guarda schema/confianza histórica/clave16 y campos existentes. commit comprueba
  la preparación; **no es** publicación ni recibo de éxito. CredentialStore.load
  mantiene su fichero fijo y no enumera candidatos; la preparación no lo cambia.
- El trabajador posee y limpia las dos copias mutables hasta acabar, incluso si
  su E/S ignora interrupción. Cancelar abandona la espera; el trabajador viejo
  solo puede escribir su fichero preparado. Uno ocupado rechaza nuevas tareas,
  sin acumular cola. Ninguna ruta nueva está conectada al motor/máquina/ViewModel.
- Espera min(restante global,5s de Persisting), con AuthenticationTimeout o
  StorageTimeout según límite alcanzado; error de backend/admisión→StorageFailure.
  El candidato retornado deja terminal=null, no Succeeded.

`PreparedCredentialCandidate` es deliberadamente otro tipo: no es recibo de
publicación. T035/T063 deberán exigir un recibo verificable del backend y no
interpretar un id numérico o un candidato preparado como autorización de éxito.

## Lo que sigue sin resolver

1. Operación de publicación durable que arbitre generación/plazo/cancelación en
   la frontera real de activación, no solo antes/después de una E/S no cancelable.
2. Recibo de esa operación, terminal único y preservación del previo tras fallo.
3. Completar recuperación/limpieza para candidatos sin catálogo previo y demostrar
   fronteras de caída/reinicio cifrado real. Ya hay recolección acotada de candidatos
   catalogados; no resuelve publicación ni permite habilitar la vía en producción.
4. Prueba positiva cifrada real de todas las fronteras T025/T033/T062.

No se añade un publish que simplemente haga commit bajo una comprobación previa.
La sonda negativa conserva ese contraejemplo separado. Tampoco se presupone que
un bloqueo durante E/S permita cancelar en2s. El diseño de publicación debe
resolver estas propiedades antes de cerrar T032/T061; no basta con ejecutar
de nuevo las pruebas de preparación. No se afirma imposibilidad universal.

### Alternativas revisadas

- [SharedPreferences.Editor](https://developer.android.com/reference/android/content/SharedPreferences.Editor):
  commit es síncrono y entre editores prevalece el último commit. No ofrece la
  operación condicional de generación/plazo. Se conserva solo para preparación.
- [AtomicFile](https://developer.android.com/reference/android/util/AtomicFile):
  finishWrite sincroniza y publica el fichero, pero la clase no aporta bloqueo;
  exige exclusión del llamador. Inferencia de diseño: cambiar el nombre de la API
  no resuelve la carrera entre cancelación y E/S final ni su acotación temporal.
- [SQLiteDatabase](https://developer.android.com/reference/android/database/sqlite/SQLiteDatabase):
  confirma o revierte al finalizar la transacción exterior según su estado.
  Una condición SQL ayudaría con generaciones persistidas, pero no demuestra por
  sí sola cancelación acotada mientras el commit está retenido. Además habría que
  preservar cifrado y justificar el cambio de backend. No se introduce sin resolver
  esos puntos; no se afirma que SQLite sea universalmente incapaz.

Son revisión documental e inferencias explícitas, no experimentos de esos backends.
No se define un puerto ficticio compare-and-publish que dé por resuelta la parte
durable. La prueba positiva de la publicación sigue siendo prerrequisito real.

## Evidencia disponible

Seis tests nuevos: preparación sin éxito, intento diferente, cancelación anterior,
error con limpieza, límites local/global con escritor retenido y cancelación con
admisión sin cola. Reloj virtual y backend doble; no Android real.

La sonda debug añade STAGER_PREVIOUS_PRESERVED, STAGER_PREPARED_STATE,
STAGER_NO_SUCCESS y STAGER_ENCRYPTED_RELOAD. Son comprobaciones preparadas,
**no ejecutadas**. ENCRYPTED_RELOAD es relectura de la API en el mismo proceso,
no prueba de reinicio. El modo prepare_only permite después otro proceso con
PREPARED_RESTART_IGNORED: verificar que cargar sigue eligiendo el registro previo.
Procedimiento en quickstart.md. Sigue faltando prueba de publicación segura.

## Catálogo y propiedad — 2026-11-01

PreparedCandidateCatalog registra un marcador vacío por nombre UUID canónico en
filesDir/wearg7_candidate_catalog antes de iniciar la escritura cifrada. Contiene
solo nombres opacos de almacenamiento; no credenciales, identidad del sensor,
attemptId, reloj, PIN ni token. Se conserva el cifrado de las preferencias.
La reserva vive en un registro compartido de propiedad por proceso/directorio:
otras instancias de recuperación no borran candidatos que siguen en uso.

Al cancelar/perder la entrega del trabajador, onDiscard libera propiedad en memoria;
la frontera de withTimeout conserva referencia atómica al slot para liberarlo
también si el presupuesto vence tras terminar el trabajador. El handle preparado
es AutoCloseable: el llamador debe cerrarlo cuando lo abandone; close es idempotente
y no realiza E/S. La limpieza de buffers temporales se conserva por separado.

El backend recupera hasta32 entradas antes de preparar otra y permite pasadas
explícitas de1..64 entradas. No itera indefinidamente ni mantiene bloqueo durante
deleteSharedPreferences. Solo elimina nombres canónicos catalogados, sin seguir
enlaces ni directorios; borra el marcador después de confirmar la eliminación de
preferencias. Si falla, mantiene marcador para reintento. Cada pasada puede dejar
trabajo pendiente si hay muchos candidatos vivos/entradas extrañas; no se afirma
recolección exhaustiva ni plazo físico de E/S. Se prueba límite de entradas.

Límites: no se descubren preferencias de versiones previas sin marcador; no hay
publicación/promoción activa (su futuro mecanismo debe retirar/proteger el marcador
antes de permitir recuperación). La exclusión en memoria es de un proceso, no una
primitiva multiproceso. fd.sync del marcador no acredita por sí solo orden durable
entre directorio y preferencias ante pérdida de alimentación. Esas fronteras y
el backend Android requieren todavía T104/T111; las tareas siguen parciales.

Cinco tests de catálogo usan archivos temporales JVM; tres tests nuevos del stager
cubren cancelación tardía, pérdida de entrega y cierre único. Los límites local/global
existentes comprueban además liberación única. La prueba de registro nuevo modela
pérdida de memoria de proceso; no es un reinicio de Android ni ensayo de Keystore.
La sonda debug compila con borrado aislado y recuperación en proceso nuevo; no ejecutada.
