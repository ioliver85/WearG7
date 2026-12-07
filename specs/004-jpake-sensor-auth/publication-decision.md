# Decisión vigente: B aprobada el 2026-11-01

El propietario responde «Si» a la propuesta concreta de persistencia incierta y autoriza actualizar especificación y plan. B sustituye A en FR-007/008/010/015/016 y SC-003/006. Cancelar abandona espera sin garantizar rollback de escritura final iniciada; pendiente no es éxito. Conservar previo, serializar publicaciones y bloquear otra autenticación hasta resolver. No implica implementación ni validación. El texto siguiente es antecedente histórico y sus menciones de «sin aprobar» ya no describen el estado vigente.

# Decisión pendiente: frontera durable de publicación

Fecha: 2026-11-01. **Propuesta revisable; no aplicada al contrato ni al runtime.**
Alcance: T032/T061/T075. No se acredita publicación segura por estos modelos.

## Resultado de la revisión

La preparación existente no cambia el registro activo. Falta una primitiva real
que combine generación/cancelación/plazo con la activación durable. El backend
actual proporciona commit síncrono, no esa operación conjunta. No basta introducir
un puerto con ese nombre y probarlo con un doble que asuma la propiedad deseada.

PublicationBoundaryModelTest añade cuatro contraejemplos ejecutables en JVM:

1. Mover la última escritura a un marcador/recibo no elimina la carrera. Tras
   cancelación,5s local o119→120s global, AuthenticationAttempt rechaza éxito pero
   una recuperación que seleccione ese marcador tardío elegiría el candidato.
2. Restaurar el registro previo después de detectar un resultado obsoleto deja
   una frontera de caída entre activación y rollback.
3. Leer una generación en otro fichero antes de escribir no hace ambas operaciones
   atómicas; la escritura antigua puede reemplazar la del intento posterior.
4. Mantener el mismo bloqueo durante E/S impide entrar al árbitro de cancelación
   mientras la E/S permanezca retenida. La prueba usa barreras, no mide latencia
   Android ni demuestra un bloqueo real mayor de2s.

Son modelos negativos de mecanismos concretos, no pruebas de imposibilidad de
cualquier backend. Ni otro nombre de fichero ni los tests positivos de preparación
resuelven la frontera. No se cambia cifrado, dependencia, writer ni CredentialStore.

## Opciones concretas para el propietario

### A — Mantener íntegro el contrato

Conservar FR-007/008/010, SC-003 y el gate. La publicación y T034/T035 siguen
bloqueadas hasta diseñar una primitiva real y justificar sus garantías, además
del ensayo cifrado Android. No habilitar timeout+commit, marcador tardío ni
rollback como si cumplieran el contrato. Esta opción conserva el comportamiento
actual y no promete cuándo podrá cerrarse la investigación.

### B — Autorizar un resultado de persistencia incierta

Es la concreción de la propuesta previa en storage-gate.md, no su aprobación.
Cambios de contrato requeridos antes de implementar:

- Los120s y la cancelación visible≤2s acotan la espera del usuario. Si la operación
  final no ha empezado, cancelar impide iniciarla. Una vez iniciada, abandonar
  la espera no promete revertirla ni impedir su terminación tardía.
- El límite local5s produce resultado **guardado pendiente de comprobar** cuando
  la operación final ya está en curso. No afirmar StorageTimeout con rollback
  garantizado ni anunciar autenticación completada en ese desenlace.
- Solo una aceptación remota actual y una confirmación durable recibida a tiempo
  permiten el éxito completo. Separar hechos: aceptación remota observada y
  persistencia confirmada/incierta/fallida; no inferir rechazo del sensor del disco.
- Escribir versiones cifradas aisladas e inmutables. Conservar la versión previa;
  serializar las publicaciones sin cola de nuevas autenticaciones mientras exista
  una operación final sin resolver. Así un escritor antiguo no reemplaza una
  publicación posterior: el nuevo intento se admite solo tras resolver el anterior.
  Abandonar la pantalla no bloquea UI ni espera a la E/S.
- Recibo opaco ligado a la operación real, no a un id numérico ni al candidato
  prepared. Recuperación verifica registros completos y conserva el previo ante
  corrupción/fallo; un guardado tardío puede encontrarse tras reinicio y se informa
  como aceptación histórica, nunca como autenticación de la sesión nueva.
- El contrato debe admitir expresamente ese guardado tardío. Sigue prohibido
  publicar candidatos meramente preparados, guardar PIN/token/transcripción,
  cambiar cifrado o activar la nueva vía antes de pasar la sonda Android.

Impacto documental previsto: spec.md (FR-007/008/010, SC-003 y límites), contrato
de autenticación, modelo de estados, plan.md D7, tareas y matriz AUTO-S1/L1/U1.
Impacto de implementación previsto: journal cifrado versionado, resultado tipado
de persistencia, arbitraje/admisión y recuperación; después integración atómica
del motor/máquina. Requiere regresiones de cada frontera y prueba real posterior.
No crear un nuevo estado de producto ni migrar firmas antes de aprobar esta opción.

## Estado

### Investigación adicional de continuación — 2026-11-01

Se contrastó también SQLite como alternativa, sin cambiar dependencias. [sqlite3_interrupt](https://www.sqlite.org/c3ref/interrupt.html) admite que una operación próxima a terminar complete pese a la interrupción. Una transacción no convierte el deadline externo en condición atómica del commit. Este contraste no ofrece una solución acreditada para A; detalle y alternativas en research.md, D10.

Recomendación actual: aprobar B si se quiere avanzar con un diseño que represente expresamente el resultado incierto de la E/S final. Cambio observable propuesto: si el usuario cancela o vence el plazo después de iniciar la escritura final, la pantalla abandona la espera dentro del límite y muestra «Guardado pendiente de comprobar», sin éxito completo. Una terminación posterior puede conservar una credencial históricamente aceptada; nunca autentica una sesión nueva. No se admite una publicación nueva hasta resolver la operación anterior; el usuario puede salir de la pantalla.

La aprobación debe referirse a esas garantías y límites, no solo a «continuar». Sin ella, A sigue vigente y la integración del writer permanece bloqueada. No se modifica spec.md, no se añade ese estado a producto ni se habilita runtime en esta investigación.

La petición de continuar implementación autoriza investigar y probar mecanismos;
no constituye aprobación implícita de B ni de una modificación de garantías.
Hasta decisión explícita o mecanismo que satisfaga A, se conserva A y no se
marca T032/T033/T061/T062/T075/T076/T086 como completada. No hay publicación
segura implementada ni equivalencia acreditada con el backend cifrado real.
