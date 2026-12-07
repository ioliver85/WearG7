# Plan vigente: NEXT-02 — Finalización de autenticación

**Rama Git**: `main` | **Revisión**: 2026-11-02 | **Spec**: [spec.md](spec.md)
**Feature**: `004-jpake-sensor-auth` | **Estado de ejecución (2026-11-02)**: integración implementada y verificada sintéticamente;32/34 tareas completadas. T140/T143 permanecen pendientes por validación visual redonda y reloj/sensor no disponibles. El inventario y orden inferiores describen la base de planificación de14 completadas y20 pendientes; resultados actuales en [validation.md](validation.md), casillas actuales en [tasks.md](tasks.md).
**Base inspeccionada**: HEAD `1e6c3d229f9a69fca9c0d5a1ffc90e0506a6e2be` más cambios locales existentes, incluidos archivos sin seguimiento. HEAD por sí solo no contiene toda la implementación revisada. No se altera ese trabajo ni se crea rama.

Esta revisión prevalece sobre el historial inferior para estado, inventario y orden. Conserva opción B, FR-001..016, SC-001..006 e IDs T112..T145. `tasks.md` sigue siendo la única lista ejecutable; aquí se concreta cómo cerrar T126..T145, sin regenerar casillas ni reabrir T112..T125. El script setup-plan conservó el plan existente y resolvió spec/plan/directorio en esta feature; su campo BRANCH es el identificador de feature, mientras Git confirma `main`.

## Resumen

Completar sobre las rondas verificadas el desafío AES, la aceptación remota y el vínculo exigido por la tabla vigente. Conectar ese resultado comprobado a preparación/publicación cifrada, presupuesto global y UI. Éxito completo exige aceptación actual, vínculo satisfecho y recibo durable a tiempo. La recuperación histórica y la resolución tardía nunca autentican una sesión nueva.

La opción B sigue vigente: cancelar antes del inicio lógico final impide iniciarlo; después, si falta confirmación, termina la espera como «Guardado pendiente de comprobar». La E/S continúa bajo propiedad de proceso, sin éxito retroactivo ni nuevas autenticaciones hasta resolver. No se promete rollback ni duración física máxima de E/S. Primera glucosa, reconexión autónoma, cambios de arquitectura/dependencias y certificados externos quedan fuera del alcance.

## Contexto técnico

| Área | Base actual y decisión |
| --- | --- |
| Plataforma | Un módulo `app`, Kotlin/Compose Wear; Java 17, minSdk 30, compileSdk/targetSdk 37. Mantener AGP 9.1.1, Compose plugin 2.3.21 y Gradle 9.3.1. |
| Dependencias | BC 1.85.2, coroutines 1.10.2, Wear Compose 1.6.1, security-crypto 1.1.0; JUnit 4.13.2/coroutines-test. Sin incorporación ni actualización. |
| Transporte | Conservar UUID, selección del sensor, serialización GATT, política de canales ya implementada y fragmentación crypto 20 bytes/40 ms. Inbox de sesión acotado a 32; extender ventanas de autenticación, no crear otra suscripción competidora. |
| Seguridad/almacén | Reutilizar stager, catálogo, backend cifrado, control versionado, recibo y coordinador B existentes. El writer legado `save(G7Credentials)` aún usa `apply`; no sirve para publicar credenciales confirmadas. |
| Presupuesto | 60 s iniciales hasta StartingJPake; desde ese hito 120 s para toda autenticación; recepción ≤20 s y GATT ≤5 s subordinados al restante. Preparación y escritura comparten min(inicioPersistencia+5 s, deadlineAuth). Igualdad con deadline vence. Cancelación visible ≤2 s. |
| Concurrencia | Una admisión global de autenticación sin cola; cómputo con SessionPreparation existente de capacidad uno; una operación final del coordinador de proceso. No crear trabajadores por pantalla/reintento. |
| Evidencia | G-ANDROID registrado PASS en emulador Android17/API37 x86_64, 16 escenarios/40 comprobaciones y recuperación en proceso nuevo. Es evidencia previa del backend ensayado; autenticación/UI/lifecycle y reloj/sensor siguen pendientes. |
| Privacidad | Solo credenciales protegidas locales con finalidad vigente; sin PIN/token/transcripciones persistidos ni exportación. Diagnóstico estructural sin identificadores ni glucosa. |

### Inventario observado y diferencias restantes

| Código actual | Conservar | Diferencia para esta entrega |
| --- | --- | --- |
| G7JPake, ValidatedRound, ProvisionalSessionMaterial y fixtures | Validación de rondas, bases, formato, aleatoriedad y aislamiento ya implementados | Regresión al conectar autenticación; no rehacer T123..T125. |
| AesChallenge y sus tests | Respuesta/verificación de tamaño estricto y negativos existentes | T126: completar oráculo independiente y negativos AES; T127: demostrar cero envío04 si falla verificación en el flujo, manteniendo archivos separados para su ejecución en paralelo. |
| G7PairingEngine | Rondas, cómputo, limpieza y escrituras existentes | Hoy retorna G7Credentials tras R3. T127..T129: token fresco, solicitud/desafío/respuesta, estado05 y vínculo antes de resultado confirmado. |
| Codec, RemoteKeyProof, RemoteAcceptance, política y resultado | Parsers y tabla exhaustiva existentes | Una fase suministrada al constructor no demuestra envío04. Restringir construcción a evidencia del coordinador del intento y envío completado. |
| AuthenticationInbox | Suscripción única y rechazo conservador de ronda inválida | Ventanas explícitas para03/04/05 y bond-ready; registrar estado de llegada, no reclasificar adelantados por leerlos tarde. |
| ObservedBondController/AndroidBondPlatform | Observación previa, espera, permisos y cierre aislados | T133/T134: completar diferencias de pruebas/API y conectarlo al dispositivo de SessionConnection; hoy el puerto opcional puede ser nulo. |
| AuthenticationAttempt/stager/coordinador/backend | Arbitraje, plazos, operación/recibo, recuperación y protección de referencias | T135/T136/T131/T132: compartir intento y reloj desde StartingJPake; conectar admisión y propiedad de proceso. No reconstruir componentes válidos. |
| G7StateMachine/MainViewModel | Prerrequisitos, generación, cierre y flujo NEXT-01 | Hoy se desarma watchdog inicial y se guarda clave local; migrar conjuntamente motor/máquina/writer/consumidores, sin camino alternativo que eleve legado. |
| G7UiState/ConnectionScreen/G7App | Entrada, permisos y recuperación en español | Aceptación actual, guardado, pendiente, resolución histórica y admisión bloqueada; sin bytes ni modelos de almacenamiento en Compose. |

## Comprobación de constitución

| Principio | Antes de fase 0 | Tras fase 1 |
| --- | --- | --- |
| I. Evolución | PASS: código, tests, Gradle y diff revisados; base incluye trabajo local. | PASS de diseño: reutilización explícita y cambios por diferencias; 14 tareas conservadas. |
| II. Integridad | PASS: clave local no se confunde con aceptación. | PASS de diseño: evidencia04 real, aceptación actual, vínculo, guardado y recuperación separados; sin glucosa. |
| III. Privacidad | PASS: no se necesitan datos personales para diseñar. | PASS de diseño: cifrado existente, fixtures sintéticos, referencias locales opacas y cero exportación. |
| IV. Verificación | PASS: se distingue evidencia previa, diseño y ensayo pendiente. | PASS de estrategia: regresiones de secuencia/carreras/lifecycle, backend real ya ensayado y ensayo físico obligatorio separado. |
| V. UX/mantenibilidad | PASS: paquetes y responsabilidades actuales conservados. | PASS de diseño: salida libre, plazos y causas españolas; verificación visual 192/227dp y cancelación física pendientes. |

Sin desviaciones constitucionales ni aclaraciones de producto abiertas. G-DESIGN-B: PASS documental. G-ANDROID: PASS registrado solo en el entorno ensayado, no una nueva ejecución. La integración sigue condicionada a T128/T129/T130/T134/T136; el gate del backend no basta para habilitarla. Si cambia su mecanismo, recibo o recuperación, repetir casos afectados y matriz completa cuando afecte al alcance del gate; no trasladar un PASS antiguo a un backend modificado. Certificados no disponibles siguen siendo salida de error soportada según tabla, sin eludir UNC-04/05.

## Estructura del proyecto

### Documentación

`specs/004-jpake-sensor-auth/` conserva `spec.md`, `plan.md`, `research.md`, `data-model.md`, `quickstart.md`, `tasks.md`, `validation.md`, `storage-gate.md`, `evidence/`, `scripts/` y `contracts/{crypto-profile,sensor-authentication,credential-publication}.md`. Los historiales son antecedentes, no listas ejecutables. Esta revisión añade el contrato de presentación `contracts/authentication-ui.md` y sincroniza los artefactos de diseño.

### Código

Mantener `app/src/main/java/com/example/wearg7/{crypto,protocol,bluetooth,storage,ui}` y MainViewModel/Activity actuales; pruebas en `app/src/test/java/com/example/wearg7/` y sondas solo en `app/src/debug/`. El proveedor de proceso se ubicará junto al almacenamiento/inyección existentes, sin módulo, servicio ni backend nuevos. Su nombre concreto se fija al implementar T132 después de inspeccionar consumidores.

## Fase 0 — Investigación de continuidad

Decisiones D1..D11 conservadas con sus límites; D12..D15 en [research.md](research.md) resuelven inventario, evidencia real de envío04, propiedad/admisión y vigencia del gate. Se basa en código local y contratos ya contrastados; no reabre el perfil ni incorpora material externo. Las incógnitas físicas permanecen como condiciones de ensayo, no se convierten en decisiones técnicas inventadas. No hay NEEDS CLARIFICATION de diseño pendientes.

## Fase 1 — Diseño de integración

### Secuencia y evidencia de autenticación

Un mismo AuthenticationAttempt identifica rondas, prueba AES, aceptación, vínculo y publicación; no usar el contador privado del motor como identidad distinta de la máquina. Tras R3, generar token8 fresco con fuente segura existente y enviar02; admitir03 solo en su ventana, validar hash y calcular04 fuera de UI. El coordinador registra la finalización comprobada de write04 y solo entonces puede construir evidencia de aceptación05. Abrir una fase de parser o pasar `responseSent=true` desde un consumidor no acredita ese hecho.

El inbox conserva una única suscripción. La extensión debe arbitrar llegada y terminación de escritura para rechazar05 realmente anterior y no perder una notificación legítima que siga inmediatamente al callback de escritura. T127 debe cubrir callbacks antes de que retorne la suspensión y órdenes opuestos; no resolver la carrera clasificando todos los bytes en el momento de consumo. Si se requiere un evento de terminación del transporte, adaptar mínimamente su contrato y dobles dentro de T128/T136; no inventar correlación remota en bytes.

Durante bonding, recepción y observación avanzan dentro de la misma sesión/plazo. Un05 válido puede quedar pendiente de Bonded, y Bonded puede llegar sin05; ninguno autoriza por separado. Conservar tabla de24 combinaciones y precedencia de refresh/rechazo/desconocido. Solo la rama documentada05 01 02/None-Bonding señala certificados no disponibles; desconocidos no reciben ese diagnóstico.

### Publicación, propiedad y admisión

El proveedor único por proceso, inyectado por Factory y ligado a applicationContext, posee backend, stager, coordinador final y puerta de admisión. Recuperación inicial en IO, una sola vez y compartida por observadores. El `canAdmit` del coordinador describe publicación, no reserva por sí solo toda una sesión: la puerta debe reservar atómicamente desde antes de búsqueda/preparación hasta liberar sesión y resolver publicación. Todas las entradas públicas y ViewModels usan esa misma puerta sin cola; un segundo llamador obtiene estado ocupado/pendiente.

T131 migra firmas y consumidores de forma compilable al resultado confirmado y publicación B; T132 completa propiedad/recreación global antes de considerar entregable el recorrido. No habilitar una configuración de producto intermedia con coordinador por ViewModel. `CredentialWriter.save(G7Credentials)` deja de ser vía de producción para éxito; el legado se conserva solo para carga/migración sin confianza elevada. Nunca llamar `clear()` ni `load()` para desbloquear incertidumbre o autenticar.

`stage` inicia el plazo local de persistencia, que incluye preparación y escritura: no volver a iniciar5s al publicar. Pasar el mismo intento al stager y al coordinador. Resultado Completed requiere recibo durable antes de ambos límites y sin cancelación previa; UUID/attemptId/prepared no son recibo. Cancelar/desconectar después de inicio final produce StoragePending si falta confirmación, conserva operación y bloquea otra admisión. Al resolver, emitir solo estado histórico separado. Una operación no verificable mantiene bloqueo y salida libre; no hay reintento automático ni promesa de desbloqueo temporal.

onStop/onCleared cierran GATT/inbox/receptor/timers y abandonan observación/espera, nunca el worker final. Otro ViewModel observa el mismo proveedor. Tras muerte de proceso no sobreviven hilos: el nuevo proveedor recupera control durable antes de admitir. El observador de una sesión posterior no hereda aceptación ni terminal de éxito de la anterior.

### Presupuesto, errores y presentación

Capturar inicio de los120s al aceptar StartingJPake; no después de un cálculo inicial ni al comenzar AES. Sesión comparte reloj/instante con AuthenticationAttempt. Operaciones GATT y recepción usan el menor de límite propio y restante; no renovar por fragmento ni fase. SessionPreparation mantiene capacidad uno sin cola y descarte tardío. Cierre idempotente de recursos de sesión, independiente de la escritura final.

Preservar categorías comprobadas y fase activa. StoragePending es terminal de espera separado, no un rechazo remoto ni excepción Platform. La UI muestra aceptación remota distinta de guardado; «Autenticado» solo con éxito completo. Durante recuperación o publicación incierta se puede salir, pero conectar/reintentar está deshabilitado con causa. Detalle de estados y acciones en [authentication-ui.md](contracts/authentication-ui.md); revisión táctil ≥48dp y pantallas redondas192/227dp en T140.

### Orden de cierre de las 20 tareas

| Etapa | IDs conservados | Resultado exigido y dependencia |
| --- | --- | --- |
| Desafío/aceptación aislados | T126,T127,T128,T129 | Completar negativos/oráculo y secuencia antes de flujo; token fresco, evidencia04 y política/vínculo. Mantener consumidores compilables hasta migración. |
| Bonding aislado | T133,T134 | Completar tests del adaptador existente antes de conectarlo a SessionConnection; cierre/target/API/permisos verificados. |
| Plazos aislados | T135,T136 | Regresiones y presupuesto compartido/cierre antes de integración; no depende de T131. Serializar cambios que comparten motor/máquina. |
| Regresiones de integración | T130 | Definir y ejecutar los casos alcanzables de motor/máquina/writer y lifecycle; casos de futura propiedad quedan como regresiones a hacer pasar en T131/T132. No exigir PASS imposible antes de implementar esa propiedad. |
| Migración y propiedad | T131,T132 | T131 exige gate T122 ya registrado y T128/T129/T134/T136, además de regresiones T130 definidas. T132 completa proveedor/admisión/recovery y hace pasar lifecycle. Ningún paso parcial se presenta como producto operativo. |
| UX | T137,T138 | Escribir expectativas, después UI sobre proveedor y plazos; no requiere crear otra máquina ni acceso a secretos. |
| Verificación integrada/visual | T139,T140 | Protocol/bluetooth/storage/ui y lifecycle pasan; revisión visual independiente en tamaños afectados. |
| Revisión y suite | T141,T142 | Privacidad y exclusión debug/release; suite/APK actuales tras integración y regresiones NEXT-01. |
| Ensayo físico | T143 | Tras T139/T140/T142: MAN-01..05 alcanzables, reloj/sensor reales; aceptación comprobada o error verificable. Sin hardware permanece pendiente. |
| Evidencia y diff | T144,T145 | Reconciliar FR/SC/gates/constitución y resultados actuales; preservar pendientes no ejecutados. Sin commit/remoto/publicación. |

El orden no duplica tareas ni modifica sus casillas: T126..T145 siguen pendientes. T126 y T133/T134 ya tienen trabajo parcial que se completa por diferencias. T133/T134 deben cubrir Bonding→None como fallo observado sin diagnosticar rechazo humano; el cierre actual solo desregistra y aún no implementa la cancelación propia prevista en API37. T130 es prerrequisito de definición de regresiones para T131, no una dependencia circular que exija lifecycle implementado en T132 antes de T131. El paso definitivo a verde del conjunto integrado se exige en T132/T139.

### Validación y trazabilidad

| Cobertura | Tareas/evidencia |
| --- | --- |
| FR-001/002/003; SC-002 | Conservar T123..T125 y fixtures independientes; regresión crypto/rondas al integrar T128/T142. |
| FR-004/005/012; SC-001 | T126..T134/T139: desafío válido e inválido, cero04 ante hash inválido,05 adelantado,24 combinaciones, bond-ready y certificados acotados. |
| FR-006/009; SC-005 | T137..T141: contrato UI, causas conocidas/desconocidas y diagnóstico sin datos personales. |
| FR-007/008/015; SC-003 | T130/T135/T136/T139:60/120/20/5s, cancelación, retención de cómputo/E/S, lifecycle, puerta global, diez ciclos y cierres contados. |
| FR-010/016; SC-006 | Evidencia previa T114..T122; T130..T132/T139 verifican integración, legado, control/previo, terminal inmutable y no admisión mientras siga incierta. |
| FR-011/013/014; SC-004 | T140..T145: privacidad, NEXT-01, suite/APK y MAN físico separado. Error real cierra ensayo, no compatibilidad. |

Guía ejecutable y resultados esperados en [quickstart.md](quickstart.md). Esta revisión valida documentos, enlaces y recuento; no repite JVM, emulador ni sensor. Las pruebas durante implementación se registran con revisión/entorno y casos, sin presentar conteos históricos como resultados nuevos. La evidencia previa T122 se conserva y no se sobrescribe al planificar.

## Seguimiento de complejidad

Sin excepciones a la constitución. La puerta global y el proveedor de proceso son necesarios para que recrear pantalla no cree escritores/admisiones competidores; no añaden servicio ni reconexión. Extender el inbox y evidencia tipada evita duplicar suscripciones o confiar en una fase declarada. El almacenamiento existente se integra sin migración de motor ni cambio de cifrado.

**Salida de fases 0/1**: diseño listo para sincronizar tareas y analizar coherencia; 20 pendientes conservadas. No hay hooks before_plan/after_plan: `.specify/extensions.yml` ausente al inicio y al cierre. No se implementa runtime ni se ejecutan ensayos por este cambio documental.

---

## Historial de planificación anterior a 2026-11-02

Los estados de gates, inventarios, nombres propuestos y órdenes siguientes describen su fecha original. No reactivan opción A ni tareas históricas. Prevalecen el plan vigente superior, D11..D15 y el contrato B; se conserva el texto previo para trazabilidad.

# Plan de implementación histórico: NEXT-02 — Autenticación aceptada por el sensor

**Rama Git**: `main` | **Fecha**: 2026-11-01 | **Spec**: [spec.md](spec.md)
**Estado vigente**: opción B aprobada; diseño actualizado para revisión de tareas. La sección «Diseño vigente B» sustituye garantías A, gates y orden históricos. Integración final condicionada al gate experimental Android.
**Identificador de feature**: `004-jpake-sensor-auth`.
Entrada: `specs/004-jpake-sensor-auth/spec.md`. setup-plan devuelve ese identificador en BRANCH al resolver feature.json; Git confirma main. No se crea ni cambia rama.

## Resumen

Evolucionar el intercambio existente para comprobar cada prueba antes de usarla, corregir el perfil de hash contrastado, retirar el nonce fijo y completar desafío AES/estado remoto y bonding cuando la ruta soportada lo permita. Solo un resultado remoto verificado puede autorizar persistencia y éxito.

Se conserva Kotlin/Compose, Bouncy Castle, transporte y propiedad de NEXT-01. Se añaden codec puro de autenticación, resultado confirmado tipado y puerto comprobable de bonding. Los certificados siguen bloqueados: una rama que los requiera termina con error verificable. No se promete que un sensor sin vínculos previos pueda autenticar sin esa vía. Las decisiones y sus fuentes están en [research.md](research.md).

## Contexto técnico

| Campo | Base y decisión |
| --- | --- |
| Lenguaje/versión | Kotlin; plugin Compose 2.3.21; compatibilidad Java 17. No se prescribe migración de compilador. |
| Dependencias | AGP 9.1.1, Gradle 9.3.1, BC 1.85.2, coroutines 1.10.2, Compose Wear 1.6.1, security-crypto 1.1.0; mantener versiones actuales. |
| Almacenamiento | Conservar cifrado Android y campos existentes; writer confirmado con recibo, publicación cercada por generación y preservación del registro previo. Gate T032/T033 sobre backend real antes de habilitarlo; no asumir que EncryptedSharedPreferences ya cumple esas garantías. Sin PIN ni transcripción persistidos. |
| Pruebas | JUnit 4.13.2, coroutines-test 1.10.2, dobles de plataforma existentes; fixtures independientes adicionales y ensayo físico separado. |
| Plataforma | Android/Wear OS, minSdk30, compileSdk/targetSdk37. API30 y API31+ mantienen sus permisos; APIs nuevas con guardia. |
| Tipo | Aplicación móvil/reloj con un módulo app, sin backend. |
| Objetivos | 60 s iniciales conservados; 120 s adicionales desde StartingJPake; cancelación visible ≤2 s; cada recepción ≤20 s y operación GATT ≤5 s, dominadas por plazo global. |
| Restricciones | Sin secretos, identificadores ni datos personales en evidencias; sin JNI ni dependencia nueva; sin primera glucosa ni servicio autónomo. |
| Escala | Un intento y un sensor objetivo; trabajador criptográfico con capacidad uno/sin cola y cola de eventos de sesión limitada a 32. |

### Incógnitas investigadas y resolución de diseño

- Verificación, representación y nonce: perfil candidato definido en el contrato, con referencias independientes. Gate de vectores ejecutados antes de integrar las correcciones; no se declara compatibilidad por inspección.
- Confirmación remota: desafío fresco más estado de aceptación y requisitos de vínculo; tabla cerrada en contrato. Mensajes/variantes desconocidos fallan explícitamente.
- Certificados y permisos de reutilización: no incorporar material ni código externo en esta vía; ruta necesaria bloqueada → error soportado FR-012.
- Disponibilidad de hardware: prerrequisito del ensayo final, no simulable. No se consultó ni instaló hardware durante esta planificación.

## Comprobación de constitución

Revisión inicial antes de investigación y repetida tras diseño:

| Principio | Gate inicial | Gate tras fase 1 |
| --- | --- | --- |
| I. Código existente | PASS: motor, máquina, utilidades, sesión, almacenamiento, UI, pruebas y Gradle inspeccionados. | PASS: cambios por diferencias identificadas; sin reescritura ni nuevas dependencias. |
| II. Integridad/estados | PASS: clave local no equivale a aceptación. | PASS: validación antes de uso, fases y tabla de aceptación, tamaños estrictos y errores; sin glucosa. |
| III. Privacidad | PASS: usar solo datos sintéticos y referencias estructurales. | PASS: material provisional efímero, persistencia cifrada confirmada, metadatos mínimos, sin material fijo externo. |
| IV. Evidencia | PASS: pruebas existentes no prueban interoperabilidad. | PASS de diseño: matriz independiente, regresiones y ensayo físico exigidos; todavía no ejecutados. |
| V. UX/mantenibilidad | PASS: español y separación de capas existentes. | PASS de diseño: cancelación/plazos/limpieza, recuperación por causa y controles de reloj; revisión visual física pendiente. |

Sin desviaciones constitucionales autorizadas. Revisión de continuidad de 2026-11-01: el diseño de publicación durable no está resuelto; su gate falla antes de poder pasar a integración. Los PASS anteriores evalúan intención y separación de responsabilidades, no viabilidad demostrada de D7. En IV y V el cierre queda CONDICIONADO por publicación, cancelación y recuperación. La vía de certificados se cierra con error según la especificación; no se considera completada por el diseño.

## Estructura del proyecto

### Documentación de esta feature

```text
specs/004-jpake-sensor-auth/
  spec.md
  checklists/requirements.md
  plan.md
  research.md
  data-model.md
  quickstart.md
  contracts/
    crypto-profile.md
    sensor-authentication.md
```

tasks.md ya existe; se conserva y no se regenera en este comando. La próxima revisión de tareas debe conciliar los hallazgos T100..T111 con este plan, sin duplicarlos ni marcar implementación por presencia de clases.

### Código existente y cambios previstos

```text
app/src/main/java/com/example/wearg7/
  crypto/       P256, ZeroKnowledgeProof, G7JPake, PinCodec, SharedKeyDeriver, AesChallenge
  protocol/     G7PairingEngine, G7StateMachine, estados, errores, plazos, PacketAssembler
  bluetooth/    GattSession, GattPlatform, G7GattClient, G7BondManager, ConnectionPorts
  storage/      G7Credentials, CredentialWriter, CredentialStore
  ui/           G7UiState, ConnectionScreen, PairingScreen
  MainViewModel.kt
app/src/test/java/com/example/wearg7/
  crypto/ protocol/ bluetooth/ ui/ support/
```

**Decisión estructural**: mantener paquetes actuales. AuthMessageCodec, AuthenticatedSessionResult y el puerto de bonding ya tienen componentes implementados; completar sus diferencias e integración, sin recrearlos. Las filas siguientes describen el diseño original; el inventario de continuidad al final determina el trabajo restante.

| Área | Conservar | Diferencia necesaria |
| --- | --- | --- |
| P256/ZeroKnowledgeProof | Curva y operaciones matemáticas | Muestreo sin sesgo, prefijos uint32, validación de entradas antes de normalización, pruebas de límites. |
| G7JPake/SharedKeyDeriver | Fórmula y utilidades contrastadas | Identidad server, bases correctas de verificación, retirada de nonce fijo; confirmar ancho de X con fixtures. |
| G7PairingEngine | Orden de rondas y fragmentación de salida | Validar antes de avanzar; material provisional, enrutamiento de sesión acotado y confirmación remota. |
| AesChallenge | AES de bloque duplicado existente | Longitudes exactas y comparación constante; conectarlo a flujo real. |
| GattSession/AndroidGattPlatform | Propiedad, mutex, límites y cierre | Política explícita por canal; no descartar errores de cola; mantener copia y correlación de callbacks. |
| G7BondManager | Consulta de vínculo | Convertir en adaptador del puerto con receptor de vida acotada, API pública y resultado comprobado. |
| StateMachine/errores | Admisión, generación y plazo inicial | Plazo auth, errores de fase, resultado confirmado, arbitraje de guardado/cancelación y terminal único. |
| Credenciales | Cifrado y campos actuales | Marca de confianza; datos heredados no confirmados; escritura comprobable sin degradar registro previo. |
| UI/ViewModel | Entrada/permisos/acciones NEXT-01 | Mostrar confirmación y bonding, aceptación real y causas en español. No navegar a glucosa. |

## Fase 0 — Investigación histórica y reapertura de D7

[research.md](research.md) recoge decisiones, razones, alternativas y fuentes fijadas. Dos investigaciones especializadas contrastaron criptografía y autenticación/bonding; consolidación con inspección local y lectura HTTPS puntual de revisiones públicas. Las fuentes web que no se pudieron recuperar por caché se consultaron por HTTPS con acceso autorizado; no se incorporaron archivos externos.

## Fase 1 — Diseño y contratos

- [data-model.md](data-model.md): confianza, eventos y estados; material provisional aislado.
- [crypto-profile.md](contracts/crypto-profile.md): contrato candidato de bytes, fórmulas y rechazos.
- [sensor-authentication.md](contracts/sensor-authentication.md): mensajes, política de estados, puertos, transporte, cancelación, guardado y UX.
- [quickstart.md](quickstart.md): matriz ejecutable de validación sintética/física y resultados esperados.

### Orden de ejecución para la futura descomposición

1. Crear fixtures independientes y pruebas negativas de dominio/hash/bases/ceros/aleatoriedad; resolver discrepancias antes de integrar el perfil.
2. Corregir las utilidades por diferencias y conectar verificación de todas las rondas; adaptar el test de motor existente, que hoy usa mensajes autoconsistentes sin verificar al extremo remoto.
3. Introducir codec y recepción acotada; integrar desafío/aceptación y denegación de rutas no soportadas.
4. Añadir BondController y adaptador Android, política por canal y regresiones de carreras/cancelación.
5. Cambiar resultado/persistencia/UI con pruebas de no guardado antes de aceptación y metadatos heredados.
6. Ejecutar suite y ensamblado, luego guía física y revisión de evidencia. Si no hay hardware, registrar pendiente.

### Estrategia de verificación y trazabilidad

| Requisitos | Verificación necesaria |
| --- | --- |
| FR-001/002 | AUTO-C1/C2/C3; fixtures independientes de hash, puntos, escalares y claves, fallos de prueba en cada ronda. |
| FR-003 | AUTO-C4; RNG controlado, rechazo de fuera de dominio, consumo por R3 y revisión de ausencia de secreto fijo. |
| FR-004/006 | AUTO-A1/A2; desafío válido/inválido, tabla exhaustiva de estados y UI sin falso éxito. |
| FR-005/012 | AUTO-B1; vínculo existente/nuevo/pendiente/fallido y certificados no disponibles; MAN-02/03. |
| FR-007/008 | AUTO-L1; tiempo virtual, cálculos retenidos, carreras, cola y limpieza; MAN-01/04. |
| FR-009/011 | AUTO-U1, inspección de diagnósticos y MAN-04/05. |
| FR-010 | AUTO-S1; cero guardados sin aceptación, preservación previa y migración de confianza. |
| FR-013/014 | Suite NEXT-01 completa y matriz física; informe con alcance y límites. |

SC-001/002: AUTO-C/A/B/S; SC-003: AUTO-L más MAN-01/04; SC-004: MAN-01 o MAN-03 con sensor real; SC-005: AUTO-U/MAN-05. Un error real puede cerrar el ensayo de SC-004, pero no acredita compatibilidad ni aceptación.

## Seguimiento de complejidad

Sin excepciones a la constitución. Los puertos nuevos separan el sistema Android de las pruebas y la aceptación de la clave local; no añaden módulos, backend ni runtime. La migración de confianza es necesaria porque el almacén actual contiene claves que pueden no haber sido aceptadas.

## Estado de la entrega original (2026-10-30)

Solo documentación: no se modificó app, no se ejecutaron pruebas Android ni ensayo físico, no hay commit/publicación. Sin hooks before_plan/after_plan: extensions.yml ausente. Preparada para descomposición mediante speckit-tasks, conservando los gates experimentales.


## Correcciones aprobadas tras análisis — 2026-10-30

- I1: integrar T034/T035 como cambio compilable de firmas del motor/máquina/writer y de todos los tests existentes que devuelven G7Credentials o esperan LocalKeyReady. T049 añade escenarios nuevos; no repara por primera vez firmas necesarias para T037.
- A1: Persisting sigue activo, cancelable y dentro de los120s; tiene límite local de5s dominado por deadlineAuth. Autorización no es terminal. Éxito exige recibo persistido vigente antes de deadlines/cancelación. Preparación aislada, invalidación por generación y publicación cercada impiden activar resultados tardíos. T032 implementa la vía aislada y T033 debe demostrar esas garantías y recuperación del registro previo con backend cifrado real antes de T035; si no se pueden demostrar, el gate queda bloqueado y se revisa el mecanismo, sin ampliar límites.
- A2: aplicar orden framing/fase→dominio→refresh→rechazo→rama permitida; tabla exhaustiva y excluyente de24 combinaciones válidas más entradas fuera de dominio. Ver contrato para05 00 03,05 FF 03 y05 00 FF.
- U1: no hay opcode de certificados admitido. Solo05 01 02 con Android None/Bonding, tras AES válido/respuesta04, identifica la rama del recorridoR5 que incluye certificados; esto no diagnostica una exigencia física universal del sensor. Todo otro mensaje/estado desconocido informa variante no soportada sin atribuir certificados.

Los mecanismos propuestos todavía requieren ejecución de sus gates; esta corrección documental no acredita propiedades del backend, pruebas criptográficas ni hardware. Se mantienen los57 IDs y las prioridades de las historias.


## Diseño vigente B — 2026-11-01

Prevalece sobre D7/A1 y toda exigencia histórica de impedir finalización tardía. Aprobación expresa del propietario: separar aceptación remota y persistencia; si escritura final iniciada no está confirmada al abandonar espera, mostrar guardado pendiente. No cambia protocolo, cifrado ni alcance de glucosa.

### Fase 0 — Decisión

La exigencia de commit durable atómico con deadline/cancelación se sustituye por inicio lógico final arbitrado en memoria y resolución durable separada. Los contraejemplos A siguen válidos contra A; no invalidan por sí solos B. research.md D11 documenta decisión y alternativas. No quedan decisiones de producto abiertas.

### Fase 1 — Diseño

Conservar rondas verificadas, fixtures, codec, política remota, tipos, presupuesto, preparación cifrada y catálogo existentes. Completar sus diferencias e integración sin recrearlos.

Extender almacenamiento con registros aislados inmutables y control cifrado versionado actual/previo/operación/secuencia. Un coordinador único inicia la escritura final bajo exclusión breve, y ejecuta commit fuera del bloqueo. Recibo ligado a operación y contenido durable real. No usar attemptId como recibo.

Separar terminal de espera y resolución de persistencia. StoragePending es terminal de espera inmutable; su resolución posterior informa guardado histórico. Un nuevo intento no se admite ni encola hasta resolver el anterior, incluyendo recuperación inicial; salir de pantalla no espera E/S. No hay garantía de duración física máxima de la escritura.

Recuperar control y versiones en proceso nuevo. No seleccionar prepared ni caché tras escritura fallida. Mantener previo recuperable y pendiente si control no es verificable. Limpieza acotada excluye actual/previo/pendiente. Detalle: contracts/credential-publication.md.

Conservar 60s iniciales; 120s de espera desde J-PAKE, 5s de espera de guardado y cancelación visible≤2s. Solo recibo válido antes del límite y sin cancelación previa permite éxito completo. Ninguno de esos límites implica detener E/S final iniciada.

### Gates y orden

G-PUBLISH-A queda sustituido por contrato aprobado, no superado mediante pruebas. G-DESIGN-B: PASS documental. G-ANDROID: PENDIENTE, obligatorio antes de habilitar writer e integración final.

1. Revisar tasks.md contra FR-007/008/010/015/016 y SC-003/006: reemplazar garantías A incompatibles, preservar IDs, dependencias y trabajo válido; no duplicar T100..T111.
2. Regresiones de coordinador/admisión, recibo, control versionado, recuperación y un solo trabajador. Completar protección de referencias en stager/catálogo.
3. Sonda real cifrada aislada: publicación positiva, fallos por frontera,5s,119→120s, cancelación, retorno perdido, corrupción y proceso nuevo. Si falta entorno o no demuestra preservación/recuperación, no habilitar integración.
4. Completar y probar AES/aceptación aislados T128/T129, bonding Android aislado T134 y presupuesto aislado T136 antes de integrar. T131 requiere esos resultados, T130 y G-ANDROID PASS T122. T132 integra admisión/ciclo de vida; T139 verifica después el recorrido integrado. T136 no depende de T131.
5. Suite NEXT-01/NEXT-02, APK, privacidad y UI192/227dp; después reloj/sensor. Error físico no acredita interoperabilidad.

### Trazabilidad y constitución tras diseño

| Requisitos | Validación |
| --- | --- |
| FR-007/008/015,SC-003 | AUTO-L1/U1: arbitraje de inicio final, terminal único, pendiente visible, UI libre y cero admisión/cola durante escritura retenida. |
| FR-010/016,SC-006 | AUTO-S1 y sonda real: recibo/control, previo, prepared excluido, proceso nuevo y publicación histórica tardía. |
| FR-004/005/006 | AUTO-A/B/U: aceptación actual distinta de guardado; bonding aislado nunca autoriza persistir. |

I: PASS de diseño, conservar código y pruebas válidos. II: PASS, estados remotos/espera/persistencia separados. III: PASS, cifrado existente y metadatos mínimos, sin PIN/token. IV: PASS de estrategia, pruebas reales aún pendientes. V: PASS de diseño, cancelación acotada y UI española; validación visual pendiente. El cambio de requisito no altera principios constitucionales.

Plan listo para revisar tareas; no se implementa runtime ni se regenera tasks.md aquí. Sin hooks: extensions.yml ausente. No se ejecutan tests Android por este cambio documental.


### Correcciones U1/I2 — propiedad y orden de integración

Un proveedor único por proceso, ligado solo a applicationContext e inyectado por Factory, es propietario del coordinador/worker/operación/admisión. No pertenece a Activity, ViewModel ni viewModelScope. onStop/onCleared abandonan sesión/observación pero no deshacen escritura final iniciada. Otro ViewModel recibe el mismo proveedor y bloqueo. La muerte de proceso destruye hilos; el proceso nuevo recupera control durable antes de admitir, sin servicio autónomo ni reconexión.

T130 define AuthenticationLifecycleTest.kt: retener E/S, onStop, ViewModelStore.clear/onCleared, recrear ViewModel con proveedor compartido; comprobar un worker/coordinador, cierre de recursos de sesión, cero admisión y terminal inmutable. Resolver E/S: observador nuevo recibe resolución histórica y permite un único nuevo intento. T132 implementa propiedad; T139 ejecuta prueba integrada. T121/T122 comprueban separadamente reinicio de proceso.

Orden normativo: T122 + T128/T129 + T130 + T134 + T136 → T131 → T132 → T138/T139. Las pruebas aisladas de US3 son prerrequisitos aunque aparezcan en una fase posterior. Los IDs se conservan.


### Instrumentación concreta T121/T122

Sondas solo debug y ejecutor PowerShell documentados en quickstart.md. Fallo real de escritura por permisos del directorio DP exclusivo de pruebas, con restauración comprobada y sin modificar contenido previo. Caída durante XML real con relleno sintético32MiB, FileObserver, SIGSTOP y verificación externa del fichero incompleto antes de terminar el proceso. Se conserva cifrado de credenciales/control y backend de producción. No introduce JNI, root, dependencias ni servicio nuevo. La variante release excluye clases y manifiesto de las sondas. La selección del control recuperado no depende de metadatos de la sonda. Namespace nuevo por matriz e identificador nuevo por invocación separan ensayos sin borrar datos de la app. Estado y evidencia del gate en storage-gate.md/validation.md; cada ejecución debe cumplir los criterios por sí misma.
