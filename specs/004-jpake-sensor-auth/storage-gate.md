# G-ANDROID — PASS en el entorno ensayado (revalidado2026-11-02)

Repetición sobre APK actual e integración sintética disponible: [evidence/storage-android-2026-11-02.json](evidence/storage-android-2026-11-02.json),16 escenarios/40 comprobaciones PASS, Android17/API37 x86_64, recarga en proceso nuevo. Archivo previo preservado. Suite178 pruebas sin fallos/errores/omitidas, APK y compilación/manifiesto release correctos. T131/T132 ya están integradas y verificadas con dobles/lifecycle; este gate sigue limitado al backend cifrado aislado, no a aceptación del sensor ni UX de reloj. T140/T143 permanecen pendientes. Detalle actual en [validation.md](validation.md).

## Resultado previo preservado — 2026-11-01

T121 y T122 completadas. Matriz completa [evidence/storage-android.json](evidence/storage-android.json):16 escenarios,40 comprobaciones, todas PASS, APK identificado por SHA256, Android17/API37 x86_64. Namespace nuevo por matriz y etiqueta por invocación; cierre y arranque de otro proceso para cada recuperación.

- commit=false real mediante permisos del directorio DP exclusivo de las sondas; estado pendiente/admisión bloqueada y recuperación de la versión anterior sin restaurar contenido manualmente. Permisos restituidos y comprobados.
- Caída anterior al editor nativo, caída durante E/S (SIGSTOP, estado T y fichero parcial295008 bytes <32MiB, luego terminación) y caída después de commit=true antes del recibo; recuperación correcta de la secuencia/credencial esperadas.
- Preparado excluido, legado sin elevar confianza, cancelación antes de escritura, espera real de5s y cancelación observada5ms, límites local/global con reloj sintético, retorno perdido y corrupción nuevo/control. Credencial recuperada significa aceptación histórica, nunca sesión nueva.
- Suite161 pruebas sin fallos/errores y APK debug correctos. Clases y manifiesto release no contienen las sondas.

Este PASS permite continuar las demás dependencias de T131/T132; no habilita el writer por sí solo. Siguen pendientes aceptación remota integrada, bonding/lifecycle/UX y reloj/sensor. No demuestra corte de alimentación, todas las ABI/API ni latencia clínica; la espera local observada5009ms incluye despacho sobre deadline lógico5000ms, sin ampliar elegibilidad de éxito.

## Historial anterior al cierre T121/T122

Lo siguiente se conserva como antecedente; sus estados NO SUPERADO/PENDIENTE describen entregas anteriores y no son el estado actual.

# Gate vigente B — 2026-11-01

Contrato B aprobado; el bloqueo de diseño A queda sustituido, no superado por evidencia. Gate experimental G-ANDROID sigue NO SUPERADO: no habilitar writer ni integración final hasta probar control cifrado/recibo, preservación, recuperación en proceso nuevo y matriz B. Las condiciones A del texto histórico siguiente no son oráculos vigentes. tasks.md requiere revisión antes de implementar porque exige ausencia absoluta de activación tardía.

# T032/T033 — Gate de publicación de credenciales

Estado: **NO SUPERADO**. El writer nuevo no está habilitado; T034/T035 no se ejecutan.
No hay validación del backend cifrado real ni de interoperabilidad con sensor.

Revisión 2026-11-01: cuatro modelos JVM adicionales ejercitan marcador final,
rollback interrumpido, generación separada y bloqueo durante E/S. No justifican
habilitar esas alternativas. [Decisión concreta pendiente](publication-decision.md)
conserva el contrato actual y presenta el cambio mínimo revisable; no está aprobado.

Preparación aislada implementada en CredentialCandidateStager y
EncryptedCredentialCandidateBackend; no hay publicación ni recibo de éxito.
Ver [diseño y límites de preparación](storage-preparation.md). T032/T061 siguen
parciales: preparar sin modificar el activo no resuelve la frontera de publicación.

## Evidencia y límite

El CredentialStore existente usa EncryptedSharedPreferences con apply(). La
[documentación Android de Editor](https://developer.android.com/reference/android/content/SharedPreferences.Editor)
indica que apply cambia memoria inmediatamente y escribe disco de forma asíncrona
sin notificar fallos. commit devuelve un resultado de escritura síncrona; la API
no ofrece una operación de publicación con la condición de generación/plazo del intento.
No se deduce de esto que ningún backend pueda implementarla: se identifica lo que
el backend actual todavía no proporciona.

StoragePublicationGateTest reproduce, con un modelo sin cifrado y barreras, que
cancelar la espera no impide una escritura subyacente tardía. Esta prueba es un
contraejemplo del enfoque ingenuo timeout+commit, no una prueba en Android ni una
implementación de la transacción exigida.

El contrato requiere a la vez: publicación durable comprobada antes de éxito,
cancelación visible≤2s, resultado terminal≤120s (incluido guardado), límite de5s
de persistencia y ausencia de activación tardía incluso tras fallo/reinicio.
Comprobar el reloj antes/después de commit no constituye por sí solo la transacción
cercada: durante la E/S puede ganar cancelación o deadline. Mantener un bloqueo
durante E/S tampoco acredita la cancelación acotada. Guardar un backup conserva
datos, pero no acredita por sí solo la ausencia de publicación tardía.

## Trabajo bloqueado y propuesta revisable

- T025: confianza/metadata probadas en JVM; reemplazo fallido/recuperación real pendientes.
- T032/T033: no se puede habilitar el writer sin diseñar y demostrar el protocolo de
  publicación/recuperación. Preparada sonda Android negativa del candidato
  comprobar-generación+commit; compilada, no ejecutada. No constituye un mecanismo
  seguro ni la prueba positiva completa. Procedimiento en quickstart.md.
- T034 en adelante depende del gate: no conectar la aceptación remota a un guardado
  que no pueda justificar las garantías acordadas.

Propuesta para una decisión explícita del propietario, **no aplicada**: separar el
resultado de aceptación del sensor del resultado de persistencia local. Mantener
120s para autenticación y2s para abandonar la espera; si una publicación durable ya
iniciada queda sin confirmar al abandonar/expirar, informar «guardado pendiente de
comprobar» y no prometer rollback ni ausencia de escritura tardía. Diseñar un diario
cifrado con registros versionados y recuperación, preservando el registro anterior.
No anunciar guardado completo hasta recibir confirmación ni reutilizarlo como prueba
de aceptación en una sesión nueva. Esto requiere ajustar expresamente FR-007/008/010,
SC-003 y el contrato antes de habilitarlo; no se relajan silenciosamente.

Alternativa: conservar íntegro el contrato actual y mantener bloqueado el gate hasta
disponer de un mecanismo de publicación cercada cuya recuperación y cancelación se
puedan demostrar. La inspección de la API y el contraejemplo no cierran esa investigación.


## Evidencia B de implementación — 2026-11-01

Backend y coordinador aislados implementados. Suite JVM y APK correctos; sonda cifrada real en emulador API37 con siete casos sintéticos y recuperación en proceso nuevo: positivos, cancelación, local/global, corrupción nueva/control y retorno perdido. Es evidencia parcial del backend, no aceptación del sensor.

G-ANDROID continúa NO SUPERADO: caída durante E/S final y fallo real de commit no ensayados; tampoco UI/lifecycle del recorrido integrado. No habilitar writer ni T131/T132. La incertidumbre aprobada B se representa sin garantizar rollback; no se reintroduce gate A de ausencia absoluta de publicación tardía.
