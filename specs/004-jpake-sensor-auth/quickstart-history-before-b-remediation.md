# Validación vigente B — 2026-11-01

La aprobación B sustituye oráculos históricos de cero escritura tardía. Usar [matriz vigente](contracts/credential-publication.md): antes de inicio final cero escritura; después pendiente si falta confirmación, cero admisión/cola y salida≤2s. Recibo tardío resuelve solo persistencia histórica. Ensayar5s,119→120s, cancelación/desconexión, retorno perdido, corrupción, previo y recarga en proceso nuevo. No marcar resultados esperados como observados ni habilitar writer antes de sonda real. Comandos de suite y requisitos de hardware siguientes siguen válidos.

# Guía de validación — NEXT-02

**Estado**: implementación parcial. Hay componentes, pruebas JVM y sonda debug compilada; resultados por caso en validation.md. Publicación segura, prueba Android y ensayo real siguen pendientes. Los resultados históricos no certifican integración completa.

## Prerrequisitos

Revisión de planificación 2026-11-01: G-PUBLISH está abierto. No ejecutar ni dar por disponible un camino positivo de publicación inexistente. La guía describe resultados exigidos para la implementación futura; consultar [contrato de publicación](contracts/credential-publication.md). Antes de habilitar integración, demostrar mecanismo y ejecutar su matriz sobre almacenamiento cifrado real, con recarga en proceso nuevo. Conservar pendiente todo caso no ejecutado.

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
| AUTO-L1 | Tiempo virtual con límites de20/5/120s; retener cálculo no cooperativo; inundar cola32; cancelar en todas las fases y carreras con aceptación/guardado | Resultado único, sin reinicio de deadline, error de overflow, cierre único y cero guardado cuando gana cancelación; descartar resultados tardíos y diez ciclos sin acumulación. |
| AUTO-S1 | Almacén vacío/legado/confirmado; writer retenido, cancelación, límite local5s, inicio a119s y deadline120s; reinicio y liberación antigua durante otro intento | Preparación no activa; sin publicación/recibo tardío, éxito ni reemplazo indebido; registro previo recuperable. Ejecutar backend cifrado real en T032/T033 antes de habilitarlo, sin usar almacén personal. Si falta entorno, gate pendiente. |
| AUTO-U1 | Mapeos de estados y cada categoría de error; regresión de clave local | Mensaje español con fase/causa conocida y recuperación, sin identidad, sin glucosa ni falso éxito. |

Incluir dobles contadores de suscripciones, callbacks, receptores, writes, close y guardados. Usar barreras para carreras, no sleeps largos. Antes de corregir el comportamiento, ejecutar las regresiones reproducibles que deben fallar (proof alterado aceptado, hash prefijo1 o guardado local); conservar evidencia rojo/verde cuando se ejecute. No afirmar una historia TDD que no haya ocurrido.

## Ensayo físico

Consultar dispositivos autorizados y elegir el reloj antes de instalar; si hay varios, usar solo el elegido. La salida de herramientas puede contener identificadores: no copiarla a los documentos. Sin dispositivo o sensor, marcar PENDIENTE. No dar por ejecutado un ensayo porque el APK exista.

Instalar el APK debug en el reloj elegido con el procedimiento habitual de ADB y abrir WearG7. Introducir el código real únicamente en el reloj. No automatizar ni aceptar por el usuario diálogos de bonding. Comprobar inicialmente las garantías de NEXT-01 pendientes en hardware (entrada, permisos, búsqueda y GATT) y separar un fallo inicial de uno de autenticación.

| ID | Recorrido | Evidencia mínima esperada |
| --- | --- | --- |
| MAN-01 | Código válido, reloj/sensor reales, recorrido completo | Tiempos desde StartingJPake, fase final y aceptación remota comprobada o error específico verificable. Un cálculo de clave no basta. |
| MAN-02 | Vínculo existente; si se alcanza ruta legítima, vínculo nuevo con diálogo | No duplicar solicitud, esperar resultado Android y aceptación remota actual. Registrar si certificados impiden alcanzar bonding nuevo. |
| MAN-03 | Ruta que exige certificados o variante no soportada | Error comprensible con fase; sin atajo, sin copiar material; aceptación e interoperabilidad pendientes. |
| MAN-04 | Cancelación durante rondas, confirmación y bonding; desconexión; diez ciclos | Recuperación visible ≤2 s, sin actividad acumulada, sin éxito ni guardado del intento cancelado. Registrar si Android termina bond más tarde. |
| MAN-05 | Pantalla redonda192/227dp, permisos API30/API31+, todas las causas disponibles | Legibilidad, controles táctiles, causa/acción identificables y ausencia de datos personales en diagnóstico. Casos no disponibles se marcan pendientes. |

Un código incorrecto puede ensayarse de forma controlada solo cuando sea viable en el sensor, evitando reintentos automáticos; no atribuir un timeout al PIN si no hay prueba. Las alteraciones criptográficas se ensayan con dobles, sin manipular el sensor real ni almacenar transcripciones personales.

## Registro y cierre

Crear durante implementación validation.md con fecha, revisión/versión app, comandos, resultados de matrices AUTO/MAN, variantes y condiciones, gates y pendientes. Diagnóstico permitido: fase, categoría y tiempos; prohibido: código, clave, token, dirección, serie, nombre identificativo, capturas/tramas personales y glucosa.

- PASS sintético: todos los esperados de la matriz automatizable, incluyendo perfil independiente y regresiones NEXT-01.
- Aceptación real acreditada: solo MAN-01 con comprobación remota válida y política de vínculo satisfecha.
- Ensayo cerrado con error: documentar causa comprobada y recuperación; SC-004 puede quedar satisfecho en su alternativa de error, pero no se cierra interoperabilidad ni se declara compatible el sensor.
- Sin hardware: no cerrar SC-004.
- Revisar FR-001..014/SC-001..005 y los cinco principios constitucionales antes del cierre; diferencias entre reloj real y simulación permanecen explícitas.


## Gates corregidos tras análisis

Antes de ejecutar T037, T034/T035 deben haber migrado todos los tests y helpers al resultado confirmado y compilar la totalidad de testDebugUnitTest; no esperar a T049. Después de implementar la vía aislada T032, la sonda de T033 se prepara y ejecuta como gate previo a habilitar el writer en T035; T056 vuelve a verificarla en aceptación física. Usar un dispositivo/emulador autorizado y un espacio cifrado sintético aislado. Si el backend no garantiza publicación cercada, preservación y terminación bajo cancelación/deadline, mantener el gate T033 pendiente/bloqueado con evidencia; no marcarlo por el solo hecho de que un doble pase.

## Sonda negativa preparada — continuidad 2026-10-31

`app/src/debug/java/com/example/wearg7/storage/CredentialStoreProbe.kt` evalúa el
candidato comprobar-generación→commit→comprobar-recibo. No implementa un backend
seguro ni sustituye la prueba positiva completa de T033/T062. Está compilada,
**no ejecutada**: el emulador no arrancó y el usuario no dispone de dispositivo.

Solo debug; ausencia del manifiesto release comprobada. Usa CredentialStore real
con ContextWrapper que redirige exclusivamente las preferencias esperadas a
`wearg7_next02_probe_active` o `wearg7_next02_probe_candidate`; otros nombres se
rechazan salvo `wearg7_prepared_<UUID>` válidos, que también se redirigen al
subespacio de la sonda. Usa datos sintéticos, no acepta secretos por Intent ni abre el fichero
personal. No usar pm clear/uninstall como parte de la prueba.

En dispositivo/emulador de pruebas autorizado, después de construir el APK:

```powershell
$adb = 'C:/Users/Casa/AppData/Local/Android/Sdk/platform-tools/adb.exe'
$target = '<destino ADB autorizado>'
& $adb -s $target install -r D:/src/WearG7/app/build/outputs/apk/debug/app-debug.apk
& $adb -s $target shell am force-stop com.example.wearg7
& $adb -s $target shell am start -W -n com.example.wearg7/.storage.CredentialStoreProbe
& $adb -s $target logcat -d -s NEXT02_STORAGE_PROBE:I '*:S'
```

Esperar a GLOBAL_TIMEOUT_PRESERVES_NEXT o PROBE_EXECUTION=FAIL antes de reiniciar;
am start no espera al trabajador. Recoger solo el tag filtrado, sin logcat completo.
Comprueba vacío/legado/recarga/preparación aislada; retiene un trabajador entre
comprobación y commit, invalida generación o reloj, publica otro registro y libera
el trabajador antiguo. Plazos5s y119→120s son controlados: no mide latencia real ni
acredita cancelación≤2s. Para este candidato se esperan RECEIPT_REJECTED=PASS y
PRESERVES_NEXT=FAIL: ese FAIL impide cerrar el gate aunque confirme el defecto
buscado; no demuestra que todos los mecanismos sean inviables.

Recarga en proceso nuevo, sin resembrar los datos:

```powershell
& $adb -s $target shell am force-stop com.example.wearg7
& $adb -s $target shell am start -W -n com.example.wearg7/.storage.CredentialStoreProbe --ez recover true
& $adb -s $target logcat -d -s NEXT02_STORAGE_PROBE:I '*:S'
```

RESTART_PRESERVES_NEXT comprueba preservación tras escritura tardía. Pendientes:
ejecutar ambos procesos, implementar mecanismo seguro y comprobar sus fronteras
positivas/fallos con backend real antes de habilitarlo.

### Comprobación positiva de preparación aislada (sin publicación)

La sonda también incorpora CredentialCandidateStager y el nuevo adaptador
cifrado. Para ensayarlos sin ejecutar el candidato negativo posterior:

```powershell
& $adb -s $target shell am force-stop com.example.wearg7
& $adb -s $target shell am start -W -n com.example.wearg7/.storage.CredentialStoreProbe --ez prepare_only true
& $adb -s $target logcat -d -s NEXT02_STORAGE_PROBE:I '*:S'
```

Esperar CATALOG_RESTART_CANDIDATE_PREPARED antes de detener el proceso. Se esperan STAGER_PREVIOUS_PRESERVED,
STAGER_PREPARED_STATE, STAGER_NO_SUCCESS y STAGER_ENCRYPTED_RELOAD=PASS.
La relectura es del mismo proceso, no demuestra reinicio ni publicación.
También se esperan STAGER_ABANDONED_REMOVED y STAGER_CLEANUP_PRESERVES_PREVIOUS.
El catálogo de prueba usa un subdirectorio aislado y deleteSharedPreferences
redirige exclusivamente nombres de candidatos sintéticos, nunca el almacén personal.
Después de la limpieza se deja otro candidato preparado para el ensayo de reinicio.
Después, abrir proceso nuevo y comprobar que load sigue eligiendo el previo:

```powershell
& $adb -s $target shell am force-stop com.example.wearg7
& $adb -s $target shell am start -W -n com.example.wearg7/.storage.CredentialStoreProbe --ez prepare_only true --ez recover true
& $adb -s $target logcat -d -s NEXT02_STORAGE_PROBE:I '*:S'
```

Esperados PREPARED_RESTART_IGNORED, CATALOG_RESTART_CLEANUP y
CATALOG_RESTART_PRESERVES_PREVIOUS=PASS. Estas comprobaciones están preparadas,
**no ejecutadas**. Incluso si pasan, no cierran publicación/recuperación completas
de T032/T033. [Diseño y límites](storage-preparation.md).
