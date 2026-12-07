# Validación vigente B — 2026-11-02

La aprobación B sustituye oráculos históricos de cero escritura tardía. Usar [matriz vigente](contracts/credential-publication.md): antes de inicio final cero escritura; después pendiente si falta confirmación, cero admisión/cola y salida≤2s. Recibo tardío resuelve solo persistencia histórica. Ensayar5s,119→120s, cancelación/desconexión, retorno perdido, corrupción, previo y recarga en proceso nuevo. No marcar resultados esperados como observados ni habilitar writer antes de sonda real. Comandos de suite y requisitos de hardware siguientes siguen válidos.

# Guía de validación — NEXT-02

**Estado de ejecución (2026-11-02)**: integración de autenticación/publicación/admisión/UI/lifecycle implementada y verificada sintéticamente:178 pruebas, cero fallos/errores/omitidas y compilaciones debug/release correctas.32/34 tareas completadas. T140 (visual en192/227dp redondos) y T143 (reloj/sensor) siguen pendientes: el único AVD instalado es de teléfono API37 y no hay reloj conectado ni sensor disponible. El PASS del backend cifrado no acredita interoperabilidad. Resultados actuales y límites en [validation.md](validation.md); evidencia original T122 preservada en evidence/storage-android.json.

Nueva matriz completa el2026-11-02: [evidence/storage-android-2026-11-02.json](evidence/storage-android-2026-11-02.json),16 escenarios/40 comprobaciones PASS en Android17/API37 x86_64. Para repetir sin sobrescribir el original, pasar `-OutputPath` con una ruta nueva al ejecutor. El arranque frío de MainActivity en ese teléfono también se comprobó sin código ni búsqueda de sensor; no cierra T140/MAN ni SC-004.

## Prerrequisitos

Contrato B aprobado; G-DESIGN-B documental y G-ANDROID PASS de T122 en Android17/API37 x86_64 (ver evidence/storage-android.json); no acredita otros entornos ni sensor. T112..T125 ya están completadas según lista activa; no repetirlas como implementación pendiente. El camino integrado exige T126..T139 y sus dependencias. La guía previa A queda archivada y no se ejecuta como criterio actual.

## Secuencia de validación del incremento de20 tareas (referencia de planificación)

La actualización del plan el2026-11-02 no ejecuta esta guía ni cambia casillas. T126..T145 conservan sus IDs. Ejecutar T126/T127→T128→T129, completar diferencias del adaptador T133→T134 y presupuesto T135→T136; T130 define regresiones que T131/T132 deben hacer pasar. El PASS de lifecycle integrado no es requisito circular para empezar a implementarlo. T131 exige además evidencia T122 y componentes aislados correctos; T132 completa propietario/admisión antes de considerar operativo el conjunto. Después T137/T138→T139/T140→T141/T142→T143→T144/T145.

Comprobar específicamente:

- Hash/token/clave inválidos: cero envío04 y cero éxito/guardado;05 anterior a terminación de04 no se recicla como aceptación. Probar también05 tras callback04 antes del retorno suspendido, sin pérdida de respuesta válida. Guardar evidencia por caso sin bytes personales.
- Ready y05 recibidos durante bonding no se pierden; Bonding→None termina con fallo de vínculo sin atribuir rechazo humano. Un vínculo tardío no revive intento. API30–36/37 y cierre propio requieren pruebas del adaptador, no inferencias desde JVM.
- Dos ViewModels/entradas compiten por una reserva atómica anterior a búsqueda: un solo intento, cero cola. Al recrear durante E/S, el mismo proveedor mantiene bloqueo; onStop/onCleared cierran sesión, no trabajador final. Tras resolver, solo información histórica y una nueva admisión.
- Los120s comienzan en StartingJPake y los5s incluyen preparación más publicación. Sin reinicio al cambiar fase; a igualdad vence plazo. Cancelar/desconectar después de inicio final sin recibo muestra pendiente, no Platform ni éxito retroactivo.
- Mapear todos los estados de [presentación](contracts/authentication-ui.md) y revisar192/227dp; conectar deshabilitado durante recuperación/pendiente, salida libre y resolución histórica separada. Las comprobaciones físicas siguen pendientes aunque pase suite.

Conservar la evidencia previa T122; solo repetir su matriz si cambia el mecanismo o para una nueva validación explícita. El ejecutor escribe el JSON de evidencia: una nueva ejecución debe conservar el resultado anterior antes de sustituirlo, y registrar revisión/entorno propios. No sumar PASS de ejecuciones parciales para cerrar un gate.

- Windows/PowerShell, checkout WearG7, SDK y JBR ya configurados para el módulo actual.
- Terminar tareas de implementación y disponer de fixtures independientes según [crypto-profile.md](contracts/crypto-profile.md), con fuente/revisión/procedimiento y resultados esperados.
- Para ensayo físico: reloj elegido por el usuario y sensor real accesible, versiones y condiciones no identificativas; no guardar códigos, direcciones, lecturas ni tramas personales en el repo.
- Revisar bloqueos UNC-04/05. Ninguna prueba autoriza incorporar claves/certificados externos ni distribuir código adaptado.
- Conservar [contrato](contracts/sensor-authentication.md) y [modelo](data-model.md) como oráculos de comportamiento.

## Ejecución local

Desde la raíz del repositorio:

```powershell
Set-Location D:\src\WearG7
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain
```

Usar esa ruta de JBR solo si existe; en otro entorno localizar el JDK compatible instalado. No actualizar dependencias para sortear un fallo del entorno. Si faltan SDK/red/permisos, registrar el bloqueo.

Esperado tras implementación: BUILD SUCCESSFUL, cero fallos/errores en XML de app/build/test-results/testDebugUnitTest y APK en app/build/outputs/apk/debug/app-debug.apk. La compilación no instala ni publica. Conservar todas las regresiones de NEXT-01 salvo los tests cuyo desenlace local cambia explícitamente; no eliminarlos para ocultar el cambio.

## Matriz automatizable

| ID | Preparación y ejecución | Resultado que comprobar |
| --- | --- | --- |
| AUTO-C1 | Fixtures de transcript independiente con esperado fijo para hash, pruebas R1/R2/R3 y clave; comparar producción con esperados | Coincidencia exacta, no solo tamaño; bases entrante/saliente y server/client correctos. |
| AUTO-C2 | Casos con ceros iniciales en coordenadas, escalar y X compartida; signo alto; comparar hash de prefijo1/prefijo4 | Solo perfil elegido coincide; conservar 32 bytes y detectar discrepancias. |
| AUTO-C3 | Alterar cada campo/identidad/base en cada ronda; puntos inválidos y r=0/n/n+1; mensajes159/161, vacíos/excesos | Rechazo antes del siguiente envío/derivación; r=0 válido no se rechaza por sí solo; cero guardados. |
| AUTO-C4 | RNG controlado con 0/n/n+1 y valores válidos; dos intentos y R3 | Rejection sampling, nonce nuevo y consumo verificable; fuente determinista ausente de producción. |
| AUTO-A1 | Extremo sintético independiente completa rondas, token AES y 05 válido con vínculo satisfecho | Una aceptación, un guardado confirmado y cierre; cambiar clave/hash/token impide responder o aceptar. |
| AUTO-A2 | Las24 combinaciones válidas de tabla;05 00 03,05 FF 03,05 00 FF;05 adelantado, cabecera desconocida, truncado/extensión y otra fase | Resultado único según precedencia del contrato; solo la rama05 01 02/None-Bonding se identifica como rama de certificadosR5. Desconocidos no atribuyen certificados; ningún falso éxito. |
| AUTO-B1 | Puerto/plataforma: None/Bonding/Bonded; createBond true/false; evento previo al retorno, objetivo distinto y tardío | true no es éxito; registro previo a inicio, sin solicitud duplicada, receptor retirado una vez; aceptación siempre exigida. |
| AUTO-L1 | Tiempo virtual20/5/120s, cálculos/escritura retenidos, cola32, cancelación y carreras | Terminal único, presupuesto no renovado, cierre y diez ciclos sin acumulación. Antes del inicio final cancelar impide escritura; después pendiente si falta confirmación, salida≤2s y cero nueva admisión/cola. Resolución local tardía histórica no cambia terminal. |
| AUTO-S1 | Vacío/legacy/control/previo, escritura retenida,5s,119→120s, retorno perdido, corrupción y proceso nuevo | Prepared nunca se selecciona. Escritura final tardía admitida como histórica, cero éxito retroactivo. Previo recuperable o incertidumbre explícita si no verificable; cero admisión/cola hasta resolver. T121/T122 prueban backend cifrado real aislado; no aceptar relectura de caché. |
| AUTO-U1 | Mapeos de estados y cada categoría de error; regresión de clave local | Mensaje español con fase/causa conocida y recuperación, sin identidad, sin glucosa ni falso éxito. |

Incluir dobles contadores de suscripciones, callbacks, receptores, writes, close y guardados. Usar barreras para carreras, no sleeps largos. Antes de corregir diferencias restantes, ejecutar regresiones faltantes. Conservar fixtures/pruebas válidos sin presentar correcciones históricas como regresiones nuevas. Registrar rojo/verde solo cuando se ejecute. No afirmar una historia TDD que no haya ocurrido.

## Ensayo físico

Consultar dispositivos autorizados y elegir el reloj antes de instalar; si hay varios, usar solo el elegido. La salida de herramientas puede contener identificadores: no copiarla a los documentos. Sin dispositivo o sensor, marcar PENDIENTE. No dar por ejecutado un ensayo porque el APK exista.

Instalar el APK debug en el reloj elegido con el procedimiento habitual de ADB y abrir WearG7. Introducir el código real únicamente en el reloj. No automatizar ni aceptar por el usuario diálogos de bonding. Comprobar inicialmente las garantías de NEXT-01 pendientes en hardware (entrada, permisos, búsqueda y GATT) y separar un fallo inicial de uno de autenticación.

| ID | Recorrido | Evidencia mínima esperada |
| --- | --- | --- |
| MAN-01 | Código válido, reloj/sensor reales, recorrido completo | Tiempos desde StartingJPake, fase final y aceptación remota comprobada o error específico verificable. Un cálculo de clave no basta. |
| MAN-02 | Vínculo existente; si se alcanza ruta legítima, vínculo nuevo con diálogo | No duplicar solicitud, esperar resultado Android y aceptación remota actual. Registrar si certificados impiden alcanzar bonding nuevo. |
| MAN-03 | Ruta que exige certificados o variante no soportada | Error comprensible con fase; sin atajo, sin copiar material; aceptación e interoperabilidad pendientes. |
| MAN-04 | Cancelación/desconexión en fases alcanzables, salir/reentrar y diez ciclos | Salida≤2s sin actividad acumulada. Antes del inicio final no se inicia escritura; después pendiente si falta confirmación, sin éxito retroactivo ni nueva admisión. Registrar rutas no alcanzables/bond tardío; dobles no sustituyen sensor. |
| MAN-05 | Pantalla redonda192/227dp, permisos API30/API31+, todas las causas disponibles | Legibilidad, controles táctiles, causa/acción identificables y ausencia de datos personales en diagnóstico. Casos no disponibles se marcan pendientes. |

Un código incorrecto puede ensayarse de forma controlada solo cuando sea viable en el sensor, evitando reintentos automáticos; no atribuir un timeout al PIN si no hay prueba. Las alteraciones criptográficas se ensayan con dobles, sin manipular el sensor real ni almacenar transcripciones personales.

## Registro y cierre

Actualizar durante implementación validation.md existente con fecha, revisión/versión app, comandos, resultados de matrices AUTO/MAN, variantes y condiciones, gates y pendientes. Diagnóstico permitido: fase, categoría y tiempos; prohibido: código, clave, token, dirección, serie, nombre identificativo, capturas/tramas personales y glucosa.

- PASS sintético: todos los esperados de la matriz automatizable, incluyendo perfil independiente y regresiones NEXT-01.
- Aceptación real acreditada: solo MAN-01 con comprobación remota válida y política de vínculo satisfecha.
- Ensayo cerrado con error: documentar causa comprobada y recuperación; SC-004 puede quedar satisfecho en su alternativa de error, pero no se cierra interoperabilidad ni se declara compatible el sensor.
- Sin hardware: no cerrar SC-004.
- Revisar FR-001..016/SC-001..006 y los cinco principios constitucionales antes del cierre; diferencias entre reloj real y simulación permanecen explícitas.



## Ciclo de vida — AUTO-LC1

T130 añade AuthenticationLifecycleTest.kt: retener E/S final, onStop, ViewModelStore.clear/onCleared y crear otro ViewModel con proveedor compartido por proceso. Comprobar un coordinador/worker, cierre de recursos de sesión, terminal inmutable y cero admisión/cola. Resolver E/S: nuevo observador recibe resolución histórica y permite un único nuevo intento. T132 implementa; T139 verifica integración. Este caso no sustituye recarga durable en proceso nuevo.

## Gate cifrado real y orden vigente

1. T114..T120: tipos/coordinador/control/recuperación aislados y pruebas; sin writer integrado.
2. T121: ampliar CredentialStoreProbe debug con espacio cifrado sintético aislado. Documentar modos/argumentos reales cuando se implementen; no inventar comandos positivos inexistentes. Mantener exclusión release.
3. T122: ejecutar publicación positiva y fallos por frontera, cancelación antes/después del inicio lógico,5s,119→120s, retorno perdido, corrupción de control/nuevo, previo y prepared excluido. Cerrar/arrancar en proceso nuevo; no aceptar caché como evidencia durable. Registrar versiones/condiciones/esperado/observado sin información personal.
4. Sin entorno o ante fallo, G-ANDROID sigue pendiente. commit fallido no prueba rollback; conservar incertidumbre/registros necesarios, no borrar para desbloquear.
5. T131 exige T122 PASS, T128/T129/T130 y componentes aislados T134/T136. Después T132/T138/T139 completan propiedad/admisión/UI y verifican recorrido integrado; T140..T143 validan visual, privacidad, suite/APK y sensor.

Espera≤120s y cancelación visible≤2s no acotan la resolución física de E/S final iniciada. Sin confirmación: pendiente y salida libre; no admitir otra autenticación hasta resolver. Publicación histórica tardía no autentica sesión nueva.

[Guía previa archivada](quickstart-history-before-b-remediation.md): solo antecedente, no procedimiento ni oráculos vigentes.


## Sonda B implementada (debug; ejecución previa registrada en T122)

Después de instalar el APK debug en dispositivo elegido, iniciar com.example.wearg7/.storage.CredentialStoreProbe con extra string publication_case: positive, cancel, local, global, corrupt_new, corrupt_control o return_lost. Ejemplo de modo sintético aislado:

~~~powershell
adb shell am start -n com.example.wearg7/.storage.CredentialStoreProbe --es publication_case positive
adb shell am force-stop com.example.wearg7
adb shell am start -n com.example.wearg7/.storage.CredentialStoreProbe --es publication_case positive --ez publication_recover true
~~~

Repetir ambos pasos para cada caso usando el mismo publication_case. Cada caso usa namespace cifrado propio. Revisar únicamente líneas NEXT02_STORAGE_PROBE; no guardar salida completa de ADB/logcat. La segunda invocación solo recupera; nunca prepara ni publica. corrupt_new espera PreviousRecovered; corrupt_control Unresolved; restantes ConfirmedHistorical. Una confirmación tardía nunca es éxito retroactivo.

local/global usan reloj sintético mientras se retiene una llamada al backend real; no miden latencia física ni por sí solos cancelación visible≤2s. Esos siete modos, por sí solos, no prueban caída DURANTE E/S ni commit fallido. Esas fronteras se completan con CredentialPublicationFaultProbe y el ejecutor reproducible descrito debajo; su evidencia completa cierra T122 en el entorno ensayado. Modo cancel arbitra cancelación explícita del intento mientras backend está retenido; no acredita UI/lifecycle. Las sondas antiguas sin publication_case siguen siendo diagnóstico histórico separado.

## T121/T122 — ejecución reproducible y fallo real de almacenamiento

La entrada recomendada es [scripts/Test-PublicationStorage.ps1](scripts/Test-PublicationStorage.ps1), sobre un emulador dedicado y arrancado. Usa exclusivamente ADB -e; no selecciona un reloj físico. Instala el APK debug ya compilado y conserva como salida [evidence/storage-android.json](evidence/storage-android.json). Un namespace UUID nuevo por matriz evita que la corrupción de una ejecución afecte a la siguiente; escritura y recuperación comparten ese namespace. Otro UUID por invocación impide aceptar mensajes antiguos de logcat. Ninguno representa un intento remoto ni un sensor.

~~~powershell
Set-Location D:\src\WearG7
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:processReleaseMainManifest :app:compileReleaseKotlin --console=plain
& .\specs\004-jpake-sensor-auth\scripts\Test-PublicationStorage.ps1
~~~

- La matriz completa exige completed=true, fullMatrix=true,16 escenarios y todas las comprobaciones passed=true. Un filtro CaseFilter solo sirve para diagnóstico: fullMatrix=false nunca cierra T122.
- Las siete pruebas de CredentialStoreProbe se complementan con CredentialPublicationFaultProbe, ambas solo debug: vacío con preparado no elegible, legado sin elevar confianza, cancelación anterior al inicio final, fallo real de commit, espera local real, cancelación de espera y caídas antes/durante/después de la escritura.
- La recuperación fuerza cierre completo y arranque de otro proceso. Para las pruebas nuevas también se comprueba la secuencia durable esperada y se distinguen dos claves exclusivamente sintéticas. El fichero privado expected-sequence es solo oráculo del ensayo; el backend no lo utiliza para seleccionar credenciales.
- La nueva sonda usa almacenamiento protegido por dispositivo (DP) con archivos separados de control, legado y candidatos, todos bajo nombres de prueba. No abre las preferencias CE normales. El fallo real retira temporalmente permiso de escritura al directorio DP solo después de verificar que contiene exclusivamente archivos de estas sondas; comprueba commit=false, resultado pendiente y admisión bloqueada, restaura los permisos y verifica esa restauración. No restaura ni copia el contenido del control.
- Durante la E/S se añade relleno ASCII sintético de32MiB al XML del control, sin cambiar el cifrado de control/credenciales. El escritor de prueba reduce su prioridad. FileObserver solo pide SIGSTOP si observa escritura activa y un tamaño parcial. El host exige proceso detenido y tamaño estrictamente entre0 y32MiB antes de terminarlo. Después debe recuperar automáticamente el control anterior. No se acepta una notificación tardía con fichero ya completo.
- La caída anterior al commit ocurre antes de llamar al editor nativo; la posterior exige commit=true y termina el proceso antes de devolver el recibo al coordinador. La versión tardía recuperada es aceptación histórica.
- wait_local utiliza temporización real; cancel_wait registra CANCEL_MS y exige abandono≤2s con worker aún retenido. local/global de la sonda anterior mantienen reloj sintético y almacenamiento real para los límites5s y119→120s; no se presentan como latencia física del sensor.
- El ejecutor termina el proceso de la app al salir, también ante fallo. No usa root, JNI ni modifica dependencias. Las sondas no aparecen en clases ni manifiesto release.

Una ejecución fallida/inconclusa se conserva como tal; no se suman sus PASS parciales para cerrar el gate. Este ensayo cubre muerte de proceso y fallos de E/S, no corte de alimentación del emulador, todas las versiones Android, UI/lifecycle integrado ni aceptación con sensor real. El estado del gate se registra en storage-gate.md y validation.md.


Resultado observado de la matriz completa el2026-11-01:16 escenarios/40 comprobaciones PASS y recuperación en otro proceso; G-ANDROID PASS para Android17/API37 x86_64. Espera local observada5009ms (deadline lógico5000ms más despacho), cancelación5ms; fichero de control295008 bytes con proceso detenido, estrictamente menor que32MiB. No se acepta éxito después del deadline, que no se amplió. El ensayo aislado previo y los intentos inconclusos no se suman para obtener ese PASS. Consulte validation.md para alcance y hash de APK.
