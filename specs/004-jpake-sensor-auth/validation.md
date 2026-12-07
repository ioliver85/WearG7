# Estado vigente del incremento B — 2026-11-02

Integración disponible:32/34 tareas completadas, con las14 de entrada conservadas. T126..T139 y T141/T142/T144/T145 completadas; T140/T143 permanecen pendientes por ausencia de reloj/emulador Wear OS redondo y sensor. Suite actual:178 pruebas,0 fallos,0 errores,0 omitidas. No hay aceptación remota real ni glucosa acreditadas.

## Cambios y comprobaciones actuales

- G7PairingEngine.authenticate conserva rondas verificadas y añade token seguro fresco, desafío AES, comprobación antes de responder04, confirmación05 y política de vínculo. El camino de producción devuelve AuthenticatedSessionResult; la derivación interna aislada conservada para regresiones criptográficas no guarda ni anuncia aceptación.
- GattSession registra un ordinal local en callbacks/notificaciones. AuthenticationInbox distingue05 anterior al callback04 y05 inmediatamente posterior aunque el llamador no haya reanudado. Un adaptador sin evidencia de terminación falla cerrado. Cola de entrada32, una suscripción y canal de coordinación sin buffer adicional.
- El resultado confirmado exige la misma prueba y evidencia de respuesta, intento y clave. Bonding/ready aislados no aceptan. Se conserva la tabla24, precedencia de dominio/refresh/rechazo, y certificados no disponibles solo en la rama documentada. Se prueba05 mientras espera Bonded, tokens nuevos, rechazos y estados desconocidos.
- BondController se conecta al dispositivo/GattSession; observación previa y cierre idempotente, fallo Bonding→None sin atribuir rechazo humano. Cancelación de sistema solo para petición propia API37, con guardias y tolerancia a permisos/indisponibilidad; API30–36 no promete detener vínculo. El desregistro local no depende del éxito de cancelación.
- CredentialWriter solo acepta ConfirmedPublication; se retira el guardado libre de clave local del recorrido de producción. Se reutilizan stager, coordinador, backend/control y formatos aprobados, sin cambiar algoritmo/cifrado ni dependencias. El guardado legado queda para compatibilidad/sondas, sin elevar confianza.
- AuthenticationProcessProvider usa applicationContext, recuperación IO única y reserva atómica anterior a búsqueda, compartida por Factory y todos los ViewModels. onStop/onCleared cancelan sesión/espera, no el worker final. Una confirmación tardía solo cambia resolución histórica; incertidumbre mantiene bloqueo y salida libre. AdmissionBlocked distingue intento rechazado por ocupación de una escritura incierta propia.
- Un mismo AuthenticationAttempt/reloj cubre el hito StartingJPake, creación de sesión, rondas, AES, vínculo y publicación.60s iniciales/120s auth; GATT5s y recepción20s subordinados al restante; preparación y publicación comparten5s. Igualdad vence, sin renovar por fragmento. Los tests de tiempo virtual no equivalen a medir120s en hardware.
- UI española distingue aceptación actual, guardado en curso, éxito completo, recuperación inicial, pendiente y resolución histórica. Conectar/reintentar se deshabilita según admisión; Volver/salida no espera E/S. Controles mínimos48dp y desplazamiento en código; su comprobación visual real192/227dp continúa pendiente.

## Evidencia de ejecución

Comando ejecutado con JBR instalado, Java17 y versiones Gradle/SDK existentes, sin actualizarlas:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:processReleaseMainManifest :app:compileReleaseKotlin --console=plain
```

Resultado: BUILD SUCCESSFUL,178 tests sin fallos/errores/omitidas. XML comprobados en app/build/test-results/testDebugUnitTest. Compilación de proveedor presente en built_in_kotlinc/release y cero clases Probe en salidas release; manifiesto release sin actividades Probe. APK debug SHA256:4e8a7c9f4b2adff51aa520a5aa1bfce5c961fcc6ef2ea933536bba40d51d0d6a. Hash identifica el artefacto ensayado; HEAD sigue siendo base más cambios locales, sin commit.

Regresiones ejecutadas antes de corregir:19 pruebas seleccionadas con3 fallos (motor retornaba clave sin aceptación y Bonding→None no fallaba); AES existente pasaba. Regresión adicional del vigilante120s falló antes de integrar presupuesto. Se adaptaron pruebas iniciales para retener preparación ANTES del hito, manteniendo cobertura60s; creación criptográfica retenida se comprueba ahora dentro del plazo de autenticación. Las nuevas pruebas de flujo criptográfico con trabajador real usan runBlocking para no adelantar artificialmente el reloj virtual mientras calcula otro hilo. No se presenta la integración completa como una secuencia TDD íntegra: los casos de propietario/UI se ejecutaron durante la migración.

AUTO-LC1 ejecutado con publicación simulada retenida por barreras en un trabajador real sobre backend sintético, ViewModelStore.clear/onCleared, stop y recreación: un worker, cero admisión/cola, cierre y terminal pendiente inmutable. Se corrigió una aserción que exigía notificación síncrona: ahora espera dentro de2s y el runtime publica pendiente inmediatamente al cancelar. Casos de éxito tardío y resultado no verificable pasan; reserva global también se prueba antes de crear GATT. Es evidencia JVM de lifecycle y coordinación, no de Android BLE ni del cifrado.

| Cobertura | Evidencia actual |
| --- | --- |
| FR-001/002/003;SC-002 | Fixtures/rondas/crypto preservados y suite completa. |
| FR-004/005/012;SC-001 | G7ProofFlowTest, AuthenticatedSessionResultTest, codec/política, G7BondManagerTest y GattSessionRaceTest. |
| FR-006/009;SC-005 | G7UiStateTest, AuthenticationRecoveryTest y errores tipados; parte visual/física pendiente. |
| FR-007/008/015;SC-003 | AuthenticationAttemptTest, ConnectionAttemptTest, CredentialPublicationTest y AuthenticationLifecycleTest; límites lógicos/cancelación, sin afirmar latencia del reloj. |
| FR-010/016;SC-006 | Suites storage, proveedor/lifecycle y matriz cifrada real aislada; aceptación del extremo es sintética. |
| FR-011/013/014;SC-004 | Revisión de diff/logs/redactado, conservación NEXT-01 y exclusión release; SC-004 sigue pendiente. |

La [matriz cifrada actual](evidence/storage-android-2026-11-02.json) está completa:16 escenarios/40 comprobaciones, todas PASS, en Android17/API37 x86_64 y sobre el mismo APK anterior. Recarga en proceso nuevo por cada caso. Incluye commit=false real, retorno perdido, corrupciones, legado, prepared excluido, cancelación y caídas antes/durante/después. wait_local:5005ms observados frente a deadline lógico5000ms (incluye despacho, sin permitir éxito tardío); cancel_wait:3ms con worker retenido; during_write:32864 bytes de XML parcial con proceso detenido, antes de terminarlo y recuperar. No se sumaron resultados de matrices incompletas. El original evidence/storage-android.json conserva exactamente SHA256 d995bab9f3b15b3ce10e697f8c0a00606520c7493bc630e005ee0103aa847732. Backend/control/cifrado no se reimplementaron; la sonda de preparación sintética se adaptó a la nueva evidencia tipada y sigue excluida de release.

Arranque frío de MainActivity en el emulador de teléfono: Status ok y proceso activo, sin introducir código, buscar sensor ni emitir datos. La captura app/build/next02-cold-start.png muestra un aviso «System UI isn't responding» del sistema del emulador, por lo que ese intento visual es inconcluso; no se atribuye a WearG7 ni se cuenta como PASS de UX. Tras pedir al sistema que espere, app/build/next02-cold-start-retry.png muestra entrada/acción sin el aviso; la cabecera del teléfono se superpone al contenido superior. No se usa ese resultado para acreditar legibilidad en Wear OS ni se cambia la UI fuera del alcance por adaptar un teléfono. Ni el arranque correcto ni esa captura sustituyen192/227dp redondos o aceptación remota. T140 sigue pendiente.

## Pendientes y límites de cierre

- T140/MAN-05: no hay reloj ni AVD Wear OS redondo instalado para verificar192/227dp. El único AVD disponible es de teléfono API37. Las pruebas JVM y una pantalla de teléfono no sustituyen legibilidad/interacción en reloj.
- T143/SC-004: cero relojes físicos conectados en la consulta inicial; no hay sensor disponible para este ensayo. No se ejecutan MAN-01..05 ni se afirma aceptación física, bonding operativo con sensor, tiempo real del protocolo o interoperabilidad. Los pasos pendientes están en quickstart.md.
- Constituciones I..V: evolución y separación preservadas, estados explícitos sin glucosa, cifrado/datos sintéticos, evidencia diferenciada y UX española/cancelable. IV/V conservan el límite visual/físico anterior; documentarlo no certifica esos resultados.
- Sin claves/códigos reales, identificadores del sensor, tramas personales ni glucosa en nuevas evidencias. Sin nuevas dependencias, servicios, reconexión, primera lectura, commit, remoto o publicación. Checklist requirements permanece sin modificaciones.

## Estado histórico anterior — 2026-11-01

Implementación parcial:14/34 tareas activas completadas. Suite161 pruebas sin fallos/errores y APK correcto. T121/T122 cerradas con16 escenarios/40 comprobaciones PASS en Android17/API37 x86_64. G-ANDROID PASS en ese entorno; T131/T132 y aceptación remota integrada NO habilitadas. El contenido anterior conservado debajo registra historia y no sustituye este estado vigente.

# Validación de NEXT-02

## Base de ejecución — 2026-10-30

HEAD inicial: `1aab5226a781974a3692c03c45191a5b61a353aa`, rama `main`.
Estado inicial: únicamente `specs/004-jpake-sensor-auth/` sin seguimiento;
sin cambios de aplicación ajenos que sobrescribir. Checklist requirements: 16/16.
Sin hooks before_implement/after_implement: extensions.yml ausente.

Inspeccionados Gradle, motor, sesión/plataforma, estados, almacenamiento, UI y
pruebas relacionadas. Se conservan versiones, scanner, UUID, parser EGV y cifrado.
Los cambios se limitan a las diferencias de NEXT-02 y su verificación.
.gitignore cubre build/cachés/SDK local/editor/credenciales/logs; el wrapper JAR
versionado se conserva. No hay Docker, Node, Terraform ni Helm en este alcance.

## Comprobaciones

La base Gradle se lanzó con el JBR de Android Studio. Primer intento
bloqueado por permisos de caché Gradle; relanzado con acceso autorizado.
No se considera aprobado ningún caso de esta feature por pruebas históricas.

| Caso | Nivel | Estado | Esperado / evidencia necesaria |
| --- | --- | --- | --- |
| AUTO-C1 | Sintético | PASS JVM | Transcripción y clave independientes exactas |
| AUTO-C2 | Sintético | PASS JVM | Ceros iniciales, anchos y hash |
| AUTO-C3 | Sintético | PASS JVM | Rechazo de prueba/dominio/mensaje alterado |
| AUTO-C4 | Sintético | PASS JVM | Aleatoriedad fresca, muestreo por rechazo |
| AUTO-A1 | Sintético | Pendiente | Aceptación, guardado y cierre únicos |
| AUTO-A2 | Sintético | PASS política/codec, integración pendiente | Tabla de estados y variantes |
| AUTO-B1 | Sintético | Pendiente | Bonding asíncrono y limpieza |
| AUTO-L1 | Sintético | Pendiente | Límites, cancelación y carreras |
| AUTO-S1 | Sintético/Android | Parcial; gate pendiente | Preservación cifrada y publicación cercada |
| AUTO-U1 | Sintético | Pendiente | Causa y recuperación en español |
| MAN-01 | Físico | Pendiente | Aceptación remota o error verificable |
| MAN-02 | Físico | Pendiente | Bond existente/nuevo alcanzable |
| MAN-03 | Físico | Pendiente | Rama no soportada/certificados |
| MAN-04 | Físico | Pendiente | Cancelación, desconexión y diez ciclos |
| MAN-05 | Físico | Pendiente | UX/tamaños/permisos/diagnósticos |

### Registro por caso — preparación T003, 2026-11-01

Campos comunes a **cada fila**: base Git
`1aab5226a781974a3692c03c45191a5b61a353aa` más cambios locales sin commit;
app 0.1.0/versionCode1, variante debug. El contenido modificado no se atribuye al
commit base. Entorno sintético: Windows/JBR Android Studio, versiones exactas
del sistema/JBR anteriores desconocidas; reloj no aplicable. Entorno físico:
app instalada/reloj/sistema/condiciones de vínculo desconocidos, variante debug
prevista. Las referencias R1..R8 remiten a revisiones fijadas en research.md;
contratos locales de esta feature sin revisión Git independiente.

| caseId | synthetic/physical | Referencia/revisión | Condiciones | Esperado | Observado | Tiempo | Resultado |
| --- | --- | --- | --- | --- | --- | --- | --- |
| AUTO-C1 | synthetic | R1/R2/R3; crypto-profile.md | TSV y oráculo independiente | Hash/pruebas/R3/clave exactos | Tests independientes pasan en ejecución anterior descrita abajo | Desconocido por caso | PASS JVM previo |
| AUTO-C2 | synthetic | R3; crypto-profile.md | Ceros iniciales, signo alto y prefijos | Unsigned32/prefijos exactos | Casos de ancho/hash/clave pasan en ejecución anterior | Desconocido por caso | PASS JVM previo |
| AUTO-C3 | synthetic | R1/R3; crypto-profile.md | Mutaciones, dominio, truncado/exceso/repetición | Rechazar antes de uso/avance | Rechazo criptográfico probado; adelantados durante envío sin cubrir | Desconocido por caso | PASS criptográfico previo; secuencia pendiente |
| AUTO-C4 | synthetic | R1/R3; crypto-profile.md | RNG controlado y R3 fresca | Rechazo de muestras y consumo fresco | Tests de muestreo/nonce pasan en ejecución anterior | Desconocido por caso | PASS JVM previo |
| AUTO-A1 | synthetic | R4/R5/R6; sensor-authentication.md | Flujo completo con desafío/aceptación/recibo | Un éxito, guardado y cierre; negativos sin éxito | Flujo integrado no implementado | No ejecutado | PENDIENTE |
| AUTO-A2 | synthetic | R4/R5; tabla del contrato | 24 combinaciones y variantes fuera de fase | Clasificación única sin causas inferidas | Política/codec pasan; secuencia del motor pendiente | Desconocido para componentes; integración no ejecutada | PARCIAL |
| AUTO-B1 | synthetic | R7; contrato de autenticación | None/Bonding/Bonded y eventos previos/tardíos | Esperar bond y aceptación; limpieza única | Adaptador/carrera integrada pendientes | No ejecutado | PENDIENTE |
| AUTO-L1 | synthetic | plan.md D6; contrato de autenticación | Tiempo virtual 20/5/120s, cancelación y diez ciclos | Plazo inmutable, terminal/cierre únicos | Intento/GATT/stager probados aisladamente; ciclo completo pendiente | Desconocido para componentes; integración no ejecutada | PARCIAL |
| AUTO-S1 | synthetic JVM/Android previsto | plan.md D7; storage-gate.md | E/S retenida, cancelación y reinicio aislados | Publicación cercada, recibo y registro previo | Stager JVM pasa; sonda Android no ejecutada; publicación pendiente | Desconocido para JVM; Android no ejecutado | PARCIAL; gate abierto |
| AUTO-U1 | synthetic | FR-009/011; quickstart.md | Todas las fases/categorías y clave local | Español con causa/acción y sin falso éxito | UI previa probada; nuevas fases y matriz integral pendientes | Desconocido para componentes; matriz no ejecutada | PENDIENTE integral |
| MAN-01 | physical | R4/R5; SC-004 | Reloj/sensor reales no disponibles | Aceptación o error verificable | Sin ensayo; clave local no basta | No ejecutado | PENDIENTE |
| MAN-02 | physical | R5/R7; quickstart.md | Bond existente/nuevo alcanzable | Bond y aceptación actual, solicitud única | Sin ensayo; vínculo desconocido | No ejecutado | PENDIENTE |
| MAN-03 | physical | R5; FR-012 | Rama no soportada alcanzable | Error comprensible sin atajo | Sin ensayo; rama real desconocida | No ejecutado | PENDIENTE |
| MAN-04 | physical | FR-007/008; SC-003 | Cancelación/desconexión y diez ciclos | Recuperación ≤2s sin acumulación/guardado tardío | Sin ensayo; latencias desconocidas | No ejecutado | PENDIENTE |
| MAN-05 | physical | constitución V; quickstart.md | Pantallas192/227dp y permisos API30/API31+ | Legibilidad, causa/acción y privacidad | Sin ensayo visual/físico | No ejecutado | PENDIENTE |

Solo documentación sin datos personales. Versiones o condiciones desconocidas se
indican, no se inventan. No almacenar códigos reales, claves, tokens,
identificadores, tramas ni glucosa. Los tiempos de build de abajo no son latencias
por caso. Cada nueva ejecución debe registrar su revisión, entorno, condiciones y
tiempos observados. Preparar esta matriz no cierra T051/T057/T071/T085 ni SC-004.

## Gates

- Vectores independientes antes de integrar la verificación corregida en el motor.
- T032/T033: backend cifrado real, publicación cercada y registro previo recuperable
  antes de habilitar el writer. Un doble no sustituye este gate.
- SC-004 exige reloj/sensor reales; un error cierra el ensayo, no acredita compatibilidad.

## Ejecución de T001–T021

- Base previa a los cambios de producción: informes XML de62 pruebas, cero fallos/errores,
  y APK actualizado. La salida terminal del primer proceso no pudo recuperarse tras
  la interrupción de herramientas; no se inventa su código de salida.
- Fundamentos: testDebugUnitTest y assembleDebug, BUILD SUCCESSFUL en20s.
- Regresión de ensamblado antes de corrección:4 tests, uno falló por aceptar exceso.
  Tras rechazar sobrantes pasa; las regresiones anteriores se mantienen.
- Oráculo afín independiente (BigInteger/MessageDigest, sin BC ni utilidades de app):
  generador ejecutado y TSV sintético guardado. Reproducción en cada ejecución normal.
  Fuentes de contrato: RFC8235/8236 y revisiones fijadas en research.md; sin copiar código externo.
- Criptografía antes de corregir:23 tests,7 fallos de comportamiento esperados
  (prefijo hash, nonce fijo, reducción de aleatorios/escalares y codificación/PIN).
  Tras corrección: BUILD SUCCESSFUL. No se modificaron esperados para hacerlos coincidir.
- Caso r=0: se comprueba dominio y ecuación de Schnorr con desafío controlado mediante
  verifyEquation; el verificador completo rechaza ese fixture cuando no corresponde
  al hash SHA-256. No se afirma haber generado una transcripción SHA-256 con r=0;
  esto precisa la estrategia de borde sin introducir una excepción de producción.
- Motor antes de conectar verificación: G7ProofFlowTest,2 tests,uno falló porque aceptó
  prueba alterada. Tras integración, comprueba rechazo por ronda antes de siguiente envío
  o derivación y clave exacta del extremo independiente para intercambio válido.
- Último comando completo: :app:testDebugUnitTest :app:assembleDebug --console=plain,
  BUILD SUCCESSFUL en11s;84 pruebas,0 fallos,0 errores y APK debug.
- T001..T021 completadas. AUTO-C1..C4 y regresiones de fundamentos PASS JVM;
  el resto de matrices y todo hardware siguen pendientes. No se ha probado el sensor.
- Permanece la salida local anterior hasta integrar US1: una clave calculada aún
  no acredita aceptación remota. No se declara terminada NEXT-02 ni recepción de glucosa.
## T022–T031 y punto de control de almacenamiento

- Codec exacto y tabla de24 combinaciones verificados, con los tres casos de
  precedencia y sin identificar certificados por opcodes desconocidos.
- AES existente preservado, con longitudes y comparación constante. Resultado
  confirmado tipado liga id de intento, clave comprobada, estado y vínculo;
  no admite mezclar prueba de una clave con credencial de otra.
- Credenciales heredadas no se elevan al cargar ni al migrar. Las pruebas de
  metadata no simulan ni certifican EncryptedSharedPreferences/Keystore real.
- T025 solo cubre parte de sus casos; permanece pendiente hasta probar
  preservación ante fallos y recuperación de la publicación.
- [Gate T032/T033](storage-gate.md): apply() carece de recibo durable y commit()
  no aporta por sí mismo la condición conjunta generación/plazo. La documentación
  Android fue consultada en esta sesión. El contraejemplo JVM de escritura retenida
  demuestra el defecto de cancelar únicamente la espera; no acredita Android real
  ni prueba que cualquier backend posible sea inviable.
- No se ha habilitado una transacción de confirmación ni integrado el desafío AES
  al recorrido real: T034/T035 siguen pendientes conforme al gate aprobado.
- Última verificación completa: :app:testDebugUnitTest :app:assembleDebug,
  BUILD SUCCESSFUL en9s;94 pruebas,0 fallos,0 errores; APK debug generado.
- No hay instalación, prueba física, commit, remoto nuevo ni publicación.
- Sin hooks after_implement: extensions.yml ausente.

### Revisión constitucional al punto de control

I: cambios sobre código existente y diferencias previstas; Gradle/dependencias,
scanner, UUID y EGV preservados. II: ningún estado local se anuncia como aceptación
remota; la integración sigue pendiente. III: fixtures sintéticos y material
redactado en toString; cifrado existente conservado, sin secretos reales.
IV: regresiones reproducidas y suite/compilación pasadas; límites de dobles y
backend/hardware pendientes declarados. V: separación de capas y mensajes en
español; UX y ciclo de vida nuevos requieren tareas posteriores y prueba física.
No se afirma cumplimiento final de NEXT-02 ni SC-004.
## Continuidad — 2026-10-31

### Verificaciones ejecutadas y recuperadas

- Regresión inicial:11 tests filtrados,5 fallos de comportamiento (presupuesto con
  múltiples lecturas, ronda repetida aceptada, truncado como cancelación, exceso
  sin categoría y fragmentos mayores de20). No eran errores de compilación.
- Primera corrección:99 tests,1 fallo; los161 bytes en fragmentos20+...+1 dejaban
  el sobrante para R2. Se añadió comprobación de cola al completar la ronda antes
  de usarla/enviar la siguiente. No deduplicar fragmentos por contenido.
- Regresión adicional:1 test,1 fallo; consultar presupuesto tras un terminal y
  después del deadline cambiaba Cancelled/Succeeded a Failed. Corregido orden de
  guardias para conservar terminal inmutable.
- Dos tests de GattSession comprueban notificación sin suscriptor, copia de bytes,
  cola saturada, ReceiveOverflow, operación pendiente vacía y cierre único.
- Comando final con JAVA_HOME del JBR Android Studio, sin cambiar Gradle/deps:
  gradlew.bat '-Dorg.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8' --max-workers=2
  :app:testDebugUnitTest :app:assembleDebug :app:processReleaseMainManifest
  --console=plain. BUILD SUCCESSFUL en20s;102 tests,0 fallos,0 errores; APK debug.
- Aviso del SDK: lector XML versión3 frente a formato4. No impidió build/tests;
  no se cambió configuración para ocultarlo. diff --check sin incidencias.
- Clase de sonda presente en classes.jar debug; actividad ausente del manifiesto
  release. No se ejecutó empaquetado release, instalación ni sonda en dispositivo.

### Evidencia pendiente y almacenamiento

La sonda negativa de CredentialStore/EncryptedSharedPreferences se implementó
solo en debug. Prueba un candidato check-generation+commit retenido antes de E/S,
recibo rechazado frente a publicación tardía y recarga desde proceso nuevo.
Usa ContextWrapper restringido a espacios sintéticos, no preferencias personales;
solo resultados estructurales. Prototipo negativo, no transacción segura de T032.
No se ha ejecutado y sus resultados esperados no se registran como observados.

ADB no tenía dispositivo disponible. Se intentó API37 en modo read-only, sin
ventana/snapshot guardado, con aceleración y alternativa software; no quedó
operativo. No quedan procesos qemu al revisar. El usuario confirmó que por ahora
no dispone de dispositivo. No se modificó la imagen base ni se publicó/instaló
el APK. Estos intentos de entorno no acreditan Android real ni sensor real.

T025/T032/T033/T061/T062 siguen pendientes. El ajuste de contrato propuesto
anteriormente continúa sin aprobar/aplicar. No habilitar writer ni integrar
T034/T035/T058/T060 hasta demostrar publicación cercada/recuperación real.

21 casillas marcadas de71 tras reabrir nueve reclamaciones parciales detalladas
en tasks.md. AUTO-A1/B1/L1/S1/U1 no se consideran aprobadas de extremo a extremo;
SC-004 y MAN-01..05 pendientes. Formato/evidencia completos y revisión de privacidad
final quedan pendientes; no confundir los102 tests con entrega integrada.

Constitución: código/arquitectura y dependencias preservados (I); mensajes inválidos
fallan con fase, sin afirmar aceptación/glucosa (II); sonda sintética/cifrada aislada
sin secretos en logs (III); rojo/verde real separado de experimento no ejecutado
(IV); separación de capas/español preservados, UI/lifecycle nuevos pendientes (V).
Sin hooks after_implement: extensions.yml ausente. No commit, remoto ni publicación.

## Preparación aislada T032/T061 — 2026-10-31

Implementados CredentialCandidateStager y EncryptedCredentialCandidateBackend.
Se recibe AuthenticatedSessionResult del mismo intento; el trabajador posee las
copias temporales hasta terminar y las limpia incluso con error. Preparación
cifrada por UUID en fichero distinto, estado prepared, sin puntero activo ni
recibo de publicación. Sin PIN/token/attemptId/reloj persistidos; no cambia load().
No hay llamada desde motor/máquina/ViewModel: solo sonda debug, no habilitado.

- Red real:6 tests/6 fallos frente a frontera mínima aún sin implementar.
- Green:6/6 en CredentialCandidateStagerTest. Casos: éxito de preparación sin
  éxito terminal, intento distinto, cancelado antes de E/S, fallo de E/S con
  limpieza, vencimientos5s/119→120s y espera cancelable con E/S retenida/admisión
  sin cola. Backend doble y reloj virtual; no acredita Android ni latencia física.
- Suite completa:108 tests,0 fallos,0 errores. Mismo comando Gradle documentado
  arriba, testDebugUnitTest + assembleDebug + processReleaseMainManifest;
  BUILD SUCCESSFUL en20s. Tras añadir prepare_only/recover, verificación final
  BUILD SUCCESSFUL en8s con108 tests, APK y manifiesto release.
- Advertencias de obsolescencia de EncryptedSharedPreferences/MasterKey existentes
  en la biblioteca elegida; se preservan cifrado/dependencias/versiones del plan.
- Sonda ampliada con comprobaciones de preparación cifrada y modo prepare_only;
  fuente/manifiesto debug, actividad ausente en release. Sin instalación ni prueba
  Android real: el usuario continúa sin dispositivo. No se relanzó el emulador.
- Revisadas fuentes oficiales de SharedPreferences.Editor, AtomicFile y
  SQLiteDatabase; razones y límites en [storage-preparation.md](storage-preparation.md).
  Revisión documental, no ensayo de esos backends ni prueba de imposibilidad universal.

T025/T032/T033/T061/T062 siguen incompletas. Falta operación de publicación
condicional durable, recibo, recuperación/limpieza de candidatos huérfanos y gate
positivo con almacenamiento real. No se considera resuelto por disponer de una
preparación segura ni por pasar sus tests. T034/T035 y su equivalente de convergencia
siguen tras el gate;21/71 casillas marcadas. No hay cambio de contrato ni aprobación
implícita de la propuesta de relajarlo. API de éxito/recibo exige migración futura;
un identificador de intento no constituye prueba de publicación.

Constitución: cambios acotados sobre almacenamiento existente (I), preparación
separada de aceptación/éxito (II), cifrado Android y copias/logs controlados (III),
regresiones rojo/verde y límites físicos declarados (IV), separación de capas y
trabajador sin acumulación (V). Gate y cierre final pendientes, no cumplimiento
integral de NEXT-02. Sin hooks after_implement; sin commit/remoto/publicación.

## Fundamentos reabiertos — 2026-11-01

T003: matriz de15 registros preparada con referencia/revisión, nivel, versiones,
condiciones, esperado/observado, tiempo y resultado. Desconocidos explícitos;
ningún resultado físico ni latencia inferidos de la compilación.

T004: contadores en FakeGattPlatform (suscripciones, escrituras, copia, callbacks
y tardíos) y FakeBondController (registro, solicitud, cierre/desregistro y eventos).
Cuatro tests nuevos pasan: diez sesiones sin reapertura/cierre duplicado, dos
esperas de bond sin solicitud duplicada, cierre de espera pendiente y barrera
cancelada antes de guardar. Dobles, no Android real.

T005: evidencia estructural enum opcional, conservada con fase/categoría/recovery
en Error y máquina; mensajes españoles con fase y causa desconocida explícita.
StorageTimeout y AuthenticationTimeout siguen distintos en Persisting. Se conserva
el mapeo de UI. AuthenticationAccepted añadido al tipo terminal pero no se emite;
reservado al flujo remoto con recibo. Tres tests de recuperación/metadatos pasan;
dos regresiones fallaron antes de corregir los textos.

T007: ventanas fase/canal del inbox, abiertas antes del comando para respuestas
inmediatas y cerradas antes del envío local. Fallo fuera de ventana persistente,
comprobado antes/después de escrituras y entre fragmentos. Cola32, copia y cierre
preservados; fragmentos iguales no se deduplican. Tres tests adicionales de
ventana, copia/igualdad y aislamiento de sesiones.

Regresión del motor:9 tests,3 fallos antes de corregir (R2 durante envío R1
aceptada; canal incorrecto/escritura GATT perdían fase). Tras corrección pasan
los9 y los tests de inbox. Adelantado termina en Round1 tras un único fragmento
saliente, sin solicitar R2. Evidencia cerrada sin bytes. Otra regresión reprodujo
pérdida de fase en máquina ante excepción/desconexión. Primer arreglo dejó1 fallo
de122 (Preparing residual de GATT); corregido con fase activa. Test cubre
R1/R2/R3/Confirming, ambas causas, cero guardados y cierre único.

Verificación final: mismo comando Gradle/JBR de la sección anterior,
:app:testDebugUnitTest :app:assembleDebug :app:processReleaseMainManifest,
BUILD SUCCESSFUL en8s;122 tests,0 fallos,0 errores. APK debug construido;
sin instalación ni prueba Android/sensor. La inspección de manifiesto release,
diff y recuento de tareas se completa al cerrar esta entrega documental.

25/86 tareas marcadas. T079/T080/T082 siguen abiertas para integrar las fases
AES/bonding/guardado y sus carreras completas. El enrutador observa el orden de
entrega del flujo de sesión; no añade correlación remota ni demuestra cuándo un
paquete sin identificador fue emitido por el sensor. Sesiones previas usan
receptores/flows distintos; los dobles no certifican el orden físico de callbacks.

T032/T033/T075/T076/T086 pendientes: falta publicación durable cercada,
recuperación/limpieza completa y prueba positiva con backend cifrado real. El usuario
no dispone de dispositivo; no se reintentó el emulador ni se rebajó el gate.
T034/T035/T072/T074 no habilitados. NEXT-02 y SC-004 siguen incompletos.

Constitución I: evolución acotada, sin dependencias ni cambios UUID/scanner/EGV.
II: sin aceptación local falsa. III: fixtures sintéticos/evidencia sin secretos.
IV: rojo/verde y suite/APK ejecutados, hardware separado. V: fase/acción en español
y limpieza con dobles; UX física pendiente. Sin extensions.yml ni hooks posteriores;
sin commit/remoto/publicación.

## Revisión de la publicación — 2026-11-01

Petición: implementar publicación segura y ejecutar las pruebas sin dispositivo.
Inspeccionados stager, adaptador cifrado, writer/store, núcleo del intento y
contrato vigente. No se encontró en el backend existente una operación que
combine activación durable con generación/cancelación/deadline. No se introdujo
un puerto ficticio que dé por cumplida esa propiedad ni se conectó el writer.

Añadido PublicationBoundaryModelTest, cuatro modelos negativos: marcador/recibo
final retenido con cancelación y plazos5s/119→120s; caída antes del rollback;
generación en fichero separado; bloqueo del árbitro durante E/S. Son modelos de
intercalados, no backend cifrado ni prueba de imposibilidad universal. No son
regresiones de una publicación positiva implementada y no se afirma rojo/verde.
El modelo de bloqueo usa barreras/tryLock, no mide latencia Android.

Ejecución filtrada con StoragePublicationGateTest:5 tests pasan. Suite final con
el comando Gradle/JBR documentado, :app:testDebugUnitTest :app:assembleDebug
:app:processReleaseMainManifest, BUILD SUCCESSFUL en6s;126 tests,0 fallos/errores.
APK comprobado sin instalar. Sin dispositivo/emulador ni ensayo cifrado real.

Publicación segura **no implementada**: T032/T033/T061/T062/T075/T076/T086
conservan sus casillas;25/86. [publication-decision.md](publication-decision.md)
concreta alternativas y cambios requeridos, sin modificar FR-007/008/010/SC-003,
plan ni contrato. Se mantiene el gate; aceptar continuar no relaja esas garantías.
No cambió código de producción, cifrado, dependencias, logs, UI ni datos personales.
Constitución I..V: revisión acotada, sin falso éxito, solo datos sintéticos, límites
de modelos declarados, documentación española. Sin hooks, commit ni publicación.

## Trabajador criptográfico completo — 2026-11-01

Completadas T044/T064/T078/T093 como trabajo independiente permitido por fase9,
sin saltar el gate del writer. G7PairingEngine ejecuta en SessionPreparation la
creación de sesión, tres verificaciones, derivación y construcción de R3. Fallos
del trabajador conservan fase precisa. No cambian fórmulas, esperados ni perfil.

Regresión ejecutada antes de corregir:1 test/1 fallo por observar solo1 operación
en el trabajador, frente a6 requeridas. Tras corrección pasa y conserva clave exacta
del fixture independiente. Cinco tests nuevos en total: flujo con6 operaciones;
retención/cancelación de cada cálculo2..6; diez ciclos en un mismo trabajador;
limpieza del resultado no cooperativo tardío; cancelación después de resume y
antes de entrega con dispatcher controlado. No se afirma rojo/verde para los
casos adicionales introducidos después de la regresión inicial.

La admisión usa un ticket único: mientras un cálculo/E/S siga retenido, todos los
reintentos se rechazan sin ejecutar ni encolar más cálculos. El executor conserva
un único hilo y un slot técnico de entrega del cálculo siguiente cuando el anterior
ya terminó pero su Runnable está retornando; evita rechazo espurio entre cálculos
secuenciales. No es una cola de cálculos detrás de trabajo ocupado. El ticket se
libera con compareAndSet del propietario, no puede liberar el del siguiente.
La cancelación de un Future retenido no libera su admisión antes de acabar.

compute incorpora onDiscard para resultados cuya entrega pierde ante cancelación;
la clave temporal derivada usa limpieza de ByteArray, incluida cancelación tras
resume. La copia instalada también limpia el buffer temporal en finally. Se
mantiene el límite de JVM/BigInteger: no se promete borrado físico de inmutables.
El callback de descarte de clave solo limpia memoria; no hace E/S en UI.

Cada prueba de cálculo retenido comprueba abandono con withTimeout(1000ms),
receptor retirado, diez reintentos sin ejecutar trabajo extra y cero escrituras
posteriores al cancelar. La prueba de diez ciclos verifica un único hilo observado.
Son pruebas sintéticas de motor/trabajador; no certifican latencia del reloj/UI
física ni completan el ciclo de vida integral pendiente de autenticación/bonding.

Verificación completa con JAVA_HOME del JBR Android Studio y el comando documentado:
:app:testDebugUnitTest :app:assembleDebug :app:processReleaseMainManifest,
BUILD SUCCESSFUL en13s;131 tests,0 fallos/errores y APK debug. Se conservan regresiones
de GATT, inbox, criptografía y preparación de almacenamiento. Sin instalación.

29/99 casillas marcadas. T090/T091/T099 y publicación/recuperación de candidatos
continúan pendientes: añadir onDiscard no implementa limpieza de slots cifrados,
recibo durable ni publicación, y el stager no se declara resuelto. T087/T089 siguen
tras el gate, sin aceptar la propuesta de guardado incierto. Hardware/SC-004 pendientes.
Constitución I: cambio acotado; II: sin nuevo anuncio de aceptación/glucosa;
III: solo datos sintéticos y limpieza mutable; IV: regresión/suite y límites
declarados; V: trabajo cancelable y acotado, UI española preservada. Sin hooks,
commit, remoto ni publicación. Ignore existente adecuado, sin nuevas dependencias.

## Limpieza de candidatos catalogados — 2026-11-01

Avance parcial de T086/T099/T111; no se marca ninguna como completa. Implementados
PreparedCandidateCatalog y registro de propiedad compartido por proceso/directorio.
Marcador vacío UUID antes de E/S cifrada; liberación no bloqueante ante cancelación,
timeout, pérdida de entrega y close idempotente del candidato. Backend usa catálogo,
pasadas acotadas y deleteSharedPreferences solo de nombres válidos catalogados.
Ni CredentialStore.load ni el writer activo cambian; no hay promoción de candidatos.

Regresión ejecutada antes de corregir:1 test/1 fallo por faltar liberación del slot
después de terminar E/S retenida cancelada. Tras corrección pasa. Ocho tests nuevos:
3 del stager (cancelación tardía, entrega cancelada y cierre único),5 de catálogo
(protección entre instancias, registro nuevo, fallo/reintento, límite de pasada,
archivos/directorios extraños y previo preservado). Los tests de plazo local/global
existentes comprueban además liberación única. No se afirma rojo/verde de los otros
tests nuevos ni un reinicio Android por crear un registro nuevo en JVM.

Suite final + APK + manifiesto release con comando Gradle/JBR documentado:
BUILD SUCCESSFUL en10s;139 tests,0 fallos/errores. Sonda debug ampliada y compilada;
nunca instalada/ejecutada. Reportes nuevos solo estructurales y espacio aislado
también para filesDir y deleteSharedPreferences. Se deja candidato sintético para
que el futuro ensayo de proceso nuevo compruebe ignorar prepared y luego limpiarlo.
Avisos de obsolescencia de security-crypto existentes; sin cambio de dependencias.

Pendientes: ficheros anteriores sin catálogo, fronteras durables de caída/reinicio
cifrado real, coordinación con futura promoción activa y progreso de recolección
si hay muchas entradas protegidas/extrañas. No se afirma límite físico de E/S,
exclusión multiproceso ni atomicidad de directorio/preferencias por usar fd.sync.
T103/T104 y publicación durable siguen bloqueadas; limpieza no es publicación.
Se conserva contrato y propuesta de guardado incierto sin aprobar.29/111 casillas.

Constitución I: evolución acotada sobre preparación; II: sin aceptación/glucosa
inventadas; III: catálogo solo de nombres opacos, sin secretos, borrado restringido;
IV: regresión y archivos JVM, límites Android declarados; V: cancelación sin E/S
de limpieza en UI, pasada acotada y español. Sin hooks, commit, remoto o publicación.


## Implementación B — inicio 2026-11-01

T112: HEAD1e6c3d2, main; cambios iniciales solo documentales, conservados. Revisados motor, máquina, almacenamiento, Gradle y tests relacionados. Checklist requirements16/16, sin modificar marcadores. Ignore Android existente suficiente; wrapper JAR necesario se conserva. No se crean ignores de herramientas ausentes.

T113: JBR Android Studio, :app:testDebugUnitTest :app:assembleDebug, BUILD SUCCESSFUL (18s;44 tareas UP-TO-DATE). Es verificación incremental, no nueva ejecución de cada caso. Primer intento sandbox bloqueado por zip.lck de Gradle; reejecución autorizada correcta. Aviso SDK XML3/4, sin cambio de versiones. Matriz B y AUTO-LC1 vigentes en quickstart; hardware pendiente.


## Implementación B — componentes y verificaciones de este incremento

Se conservan diferencias documentales previas y arquitectura Android/Wear. Nuevo CredentialPublicationStore/Coordinator/Control/Receipt con preparación aislada, control cifrado versionado, previo, secuencia y UUID local; número de intento ya no autoriza éxito. AuthenticationAttempt añade terminal StoragePending y decisión de inicio lógico; cancelación anterior impide inicio y posterior conserva resultado pendiente. E/S final fuera del árbitro/UI. No están conectados al motor/máquina/ViewModel de producción: no hay nueva autenticación real habilitada.

Regresiones ejecutadas: numericAttemptIdDoesNotProveDurablePublication falló antes del cambio con AssertionError (1 test,1 fallo), y pasó tras corrección. La suite detectó carrera de cancelación frente a despacho y, al endurecer inicio lógico, una segunda entrada devolvía estado en vez de rechazo; se corrigieron con callback anterior al inicio y chequeo de admisión. Fallos intermedios de sintaxis/compilación se corrigieron; no cuentan como evidencia de regresión de comportamiento.

Recuperación: commit false/excepción no acredita rollback ni caché durable; mantener Unresolved. Corrupción del nuevo registro puede recuperar previo verificable; el siguiente control preserva ese previo válido. Catálogo excluye referencias actual/previo y leases; si no puede comprobar selector, no elimina candidatos. Validación de control rechaza versiones/longitudes/extensiones/rutas inválidas. Backend real aislado sigue EncryptedSharedPreferences, sin cambiar cifrado/dependencias.

Rondas: ValidatedRound y ProvisionalSessionMaterial tienen contexto local de intento; el motor registra cada ronda verificada en orden, rechaza cruce/repetición/material cerrado y mantiene fórmulas/vectores. Se amplían negativos AES sin cambiar algoritmo. Bonding: adaptador público con observación previa a lectura, inicio único, cierre/callbacks tardíos y permisos tipados; compilado pero no conectado a SessionConnection/GATT ni demostrado con sensor.

Verificación final de este incremento: :app:testDebugUnitTest :app:assembleDebug, BUILD SUCCESSFUL. Conteos XML:
{'tests': 160, 'failures': 0, 'errors': 0, 'skipped': 0}

Sonda Android B: emulador Android17/API37 ya configurado, iniciado sin ventana, read-only y sin guardar snapshot. Solo datos sintéticos y namespace por caso. APK instalado para pruebas locales, no publicación. Siete casos con PASS observado en resultado esperado: positive, cancel, local, global, corrupt_new, corrupt_control y return_lost; todos con force-stop y recuperación en proceso nuevo. corrupt_new recupera previo; corrupt_control conserva Unresolved; return_lost se recupera como aceptación histórica. Los límites local/global usan reloj sintético alrededor de E/S cifrada real: no son una medida de latencia física ni prueba de UI≤2s. No se guardan seriales, direcciones, PIN ni logs completos.

G-ANDROID permanece PENDIENTE: faltan caída mientras la E/S final está en curso, fallo real de commit y completar todas las fronteras, además de lifecycle real/UI y sensor. Los casos anteriores se ejecutaron antes del último endurecimiento del arbitraje; se repiten los afectados sobre el APK final por separado. No extrapolar esos PASS a T131/T132/SC-004 ni al recorrido de aceptación remoto.

Constitución I: componentes actuales conservados; II: estados locales/remotos distintos, sin glucosa; III: cifrado existente y evidencias estructurales sintéticas; IV: regresiones/suite/emulador separados de hardware; V: worker sin bloqueo de espera y controlador cerrado, integración/UX pendientes. Sin hooks before/after_implement (extensions.yml ausente), commit ni remoto.


### Cierre de verificación de este incremento

Repetición con coordinador endurecido: positive, cancel, local, global y return_lost observados PASS, con recuperación en proceso nuevo. La primera observación repetida de positive terminó sin resultado antes de force-stop (inconclusa); repetida con más margen emitió SEED=PASS y después NEW_PROCESS_RECOVERY=PASS. No se cuenta esa primera observación como éxito ni como fallo demostrado del backend.

APK ensayado en esa repetición: SHA256650564e2f64bad06832aea92fb87d952404b6ab95403464169ffbf3c054793c8. Después se añade únicamente una guardia aislada de bonding para no iniciar petición tras fallo de permisos ya observado; suite/APK final BUILD SUCCESSFUL en12s,161 tests sin fallos/errores/omitidas. Ese adaptador no está conectado al flujo ni se atribuye al ensayo de storage.

APK final SHA25656f331a1a9013c096541cb4d8b5efced65c2ba727f8288011a80bdaca3359dfd. git diff --check correcto. Emulador de prueba iniciado por esta sesión se cierra sin guardar snapshot. No hay sensor disponible ni aceptación física observada. Sin cambios de checklist, commit, push o remoto.


## Cierre T121/T122 — ejecución completa 2026-11-01

Procedimiento: scripts/Test-PublicationStorage.ps1, CredentialStoreProbe y CredentialPublicationFaultProbe, ambas solo debug. Backend/cifrado/contrato B de producción sin cambios en esta continuación. Se añadieron espacios frescos por matriz y UUID por invocación; se separaron las preferencias de control y legado de la sonda para reproducir la separación del backend.

### Evidencia vinculante

- [Matriz completa](evidence/storage-android.json): completed=true, fullMatrix=true, freshNamespacePerRun=true;16 escenarios/40 comprobaciones, todos PASS. Cada recuperación se ejecuta tras force-stop y nuevo proceso. Se verifica clave sintética esperada y secuencia durable en las pruebas nuevas; el oráculo debug expected-sequence no participa en selección del backend.
- Entorno: Android17/API37, emulador x86_64 dedicado, sin root, iniciado sin ventana/read-only y sin guardar snapshot. No hay sensor ni datos personales. Date/versiones, hash y tiempos estructurales figuran en JSON; no se guardan PID, seriales, tramas, rutas privadas de dispositivo ni claves.
- Casos: positive, cancel, local, global, corrupt_new, corrupt_control, return_lost, empty, legacy, cancel_before, disk_failure, wait_local, cancel_wait, before_commit, after_commit, during_write.
- Fallo real: el directorio DP que contiene exclusivamente archivos sintéticos se vuelve temporalmente no escribible. El editor nativo devuelve false; coordinador y backend conservan pendiente/Unresolved y bloquean admisión. Se restituyen permisos (comprobados); no se restaura ningún XML manualmente. Proceso nuevo recupera la secuencia/credencial anterior.
- Caída DURANTE E/S: relleno ASCII debug de32MiB, prioridad reducida del escritor, observador registra196704 bytes y solicita SIGSTOP. El host confirma estado kernel T y295008 bytes, todavía incompletos, antes de terminar el proceso. Recuperación automática conserva la versión anterior; no se usa un simple marcador anterior a commit como prueba de escritura en curso.
- Fronteras: antes del editor nativo recupera anterior; después de commit=true y antes de devolver recibo recupera nueva como aceptación histórica. Preparado no se promociona; legado no aumenta confianza; corrupción del registro nuevo usa previo y corrupción del control queda Unresolved.
- Temporización: espera local medida5009ms para deadline lógico5000ms (incluye despacho), cancelación medida5ms con worker retenido. No se amplía deadline ni se permite éxito tardío. local/global usan reloj sintético alrededor de backend real para5s y119→120s; no equivalen a medir120s físicos ni UI de reloj.
- Compilación: :app:testDebugUnitTest :app:assembleDebug :app:processReleaseMainManifest :app:compileReleaseKotlin, BUILD SUCCESSFUL.161 tests,0 fallos/errores. Se verificó G7Credentials.class en la salida release real built_in_kotlinc y ausencia de clases Probe, además de ausencia de actividades Probe en manifiesto release.

### Intentos anteriores y límites

El observador inicial con4MiB no alcanzó ventana parcial; se conservó como inconcluso. El intento de límite de tamaño no se pudo aplicar en esta imagen y se descartó, sin atribuirlo a fallo del backend. Una matriz que reutilizaba datos corruptos se rechazó correctamente; se corrigió el aislamiento con namespace nuevo por ejecución. Esos intentos incompletos se conservan aparte y NO cuentan como evidencia de cierre. El PASS procede de una única matriz completa sobre el APK final.

G-ANDROID PASS solamente en el entorno ensayado. No acredita corte de alimentación, otros sistemas/ABI, autenticación actual, primer dato de glucosa, UI/lifecycle integrado ni interoperabilidad reloj/sensor. T131/T132 conservan los prerrequisitos restantes T128/T129/T130/T134/T136. No se activa writer, no se modifica checklist ni se hace commit/push/remoto.

APK de la matriz completa SHA256: ef04afb4fb5a3986b9d610adc56bc5a391dae26f952de34bb1ce9682f463ac66.
