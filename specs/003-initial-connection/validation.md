# Validación NEXT-01 — 2026-10-29

## Estado de entrega

Implementación y verificaciones JVM/compilación completadas. **44/47 tareas completadas**; T041, T042 y T047 pendientes de validación física. No se declara interoperabilidad ni finalización física de NEXT-01.

Base revisada: aplicación Wear OS existente, módulo app, Gradle/SDK y pruebas previas. Se mantienen UUID, versiones de dependencias, tres rondas del motor, formato de credenciales y almacenamiento cifrado. Las adaptaciones dentro del motor afectan únicamente a la ejecución de la preparación: cálculo fuera del hilo de interfaz y espera cancelable independiente, sin modificar las matemáticas ni las tramas.

## Comandos ejecutados y resultados

PowerShell, con JAVA_HOME apuntando al JBR de Android Studio:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain
```

Resultado final: **BUILD SUCCESSFUL; 62 pruebas, 0 fallos, 0 errores**. Informes XML en `app/build/test-results/testDebugUnitTest/`; informe HTML en `app/build/reports/tests/testDebugUnitTest/index.html`.

APK generado: `app/build/outputs/apk/debug/app-debug.apk`. No instalado ni publicado. No se ha creado commit ni remoto.

La regresión de presentación de clave local se ejecutó antes de corregirla: falló al encontrar «Emparejado»; pasó tras cambiar la presentación. El primer ensayo de ViewModels falló por tareas del ámbito de prueba que sobrevivían a resetMain; se corrigió la limpieza de esos ámbitos. La ejecución final anterior incluye esas regresiones y los tests previos del proyecto.

Advertencias de compilación: APIs Bluetooth antiguas, usadas para mantener compatibilidad API30, y almacenamiento cifrado existente deprecado. No se actualizaron dependencias ni se cambió su almacenamiento para silenciar advertencias. Se observó también aviso de versiones XML del SDK en la primera ejecución; no impidió compilar.

## Evidencia sintética

PASS JVM acredita el comportamiento bajo los dobles indicados, no su reproducción en un sensor.

| Caso | Resultado | Evidencia |
| --- | --- | --- |
| AUTO-01 | PASS JVM | PairingCodeTest: ASCII, longitud y ceros iniciales; edición táctil pendiente |
| AUTO-02 | PASS JVM | ConnectionPrerequisitesTest/PermissionRecoveryTest: permisos, rationale, ajustes, ubicación y estados de Bluetooth; diálogos Android reales pendientes |
| AUTO-03 | PASS JVM de política/flujo | CandidateSelectionTest: ausencia, único, duplicados, ambigüedad, ventana completa y limpieza al cancelar; anuncios Android/lotes/filtrado real requieren hardware |
| AUTO-04 | PASS JVM de sesión | GattSessionTest/GattSessionRaceTest: enlace 15 s, servicios 10 s, escritura/descriptor 5 s, incompatibilidad y rechazo de inicio con cierre; capacidades Android se revisaron en código |
| AUTO-05 | PASS JVM | InitialDeadline y ConnectionAttemptTest: plazo hasta StartingJPake, hueco anterior al hito, continuidad de rondas después y rechazo de hito fuera de plazo |
| AUTO-06 | PASS JVM | Cancelación de adquisición, operaciones y receptor; GattHandleOwner cierra handle tardío/adelantado; no se espera confirmación remota de cierre |
| AUTO-07 | PASS JVM | Callbacks duplicados, objetivo distinto, cierre concurrente y disconnect fallido; cero pendientes y cierre único |
| AUTO-08 | PASS JVM | ConnectionAdmissionTest: pulsaciones sin cola; ConnectionAttemptTest: diez ciclos sobre el mismo controlador sin guardado ni actividad acumulada |
| AUTO-09 | PASS JVM y revisión | Recuperación tipada; servicios como etapa ocupada; clave local sin éxito remoto ni identidad en UI; logs de direcciones retirados del recorrido |
| AUTO-10 | PASS JVM | G7PairingEngineTest: regresión válida previa, cancelación durante escritura y recepción; ConnectionAttemptTest: señal de desconexión cancela recorrido sin guardar |

Las pruebas de reloj monotónico/tiempo virtual no miden latencia real del sistema operativo. Cancelación, onStop y propietario se conectan en Activity/ViewModel; la interacción con recreación del sistema queda en la matriz física.

## Validación física

ADB consultado: **0 dispositivos autorizados conectados**. No se intentó instalar en un dispositivo no seleccionado ni se guardaron seriales. No se dispone de evidencia de reloj/sensor en esta sesión.

| Casos | Estado | Pendiente |
| --- | --- | --- |
| MAN-01 | PENDIENTE | Tacto/teclado/edición, tamaños redondos de 192 y 227 dp, legibilidad |
| MAN-02 | PENDIENTE | Permisos y ajustes reales API30/API31+, retorno y cambios de Bluetooth/ubicación |
| MAN-03 | PENDIENTE | Anuncios reales y selección de candidato |
| MAN-04 | PENDIENTE | Tiempo observado hasta autenticación iniciada o error, con reloj y sensor |
| MAN-05 | PENDIENTE | Presentación y revisión de diagnóstico en dispositivo, sin datos privados |
| MAN-06 | PENDIENTE | Cancelación/desconexión real, salida/recreación y diez ciclos |

Seguir [quickstart.md](quickstart.md) cuando haya dispositivos disponibles. Un error acotado no acredita aceptación remota; completar J-PAKE compatible y primera glucosa siguen fuera de NEXT-01.

## Revisión de alcance y constitución

- I: Evolución dentro de scanner, cliente, máquina, ViewModel y pantallas existentes; puertos y sesión separan Android de lógica comprobable, sin biblioteca BLE/DI nueva. GattSession concentra la propiedad antes dispersa en callback/conexión; no sustituye protocolo ni UUID.
- II: Etapas y errores explícitos; hito inicial separado del resultado local final. No se presenta glucosa ni éxito remoto inventado.
- III: Códigos/candidatos en memoria; dirección/nombre solo internos y en credenciales cifradas existentes, no en mensajes ni logs del recorrido afectado. Fixtures exclusivamente sintéticos.
- IV: Regresiones y compilación pasadas; evidencia física expresamente pendiente. Los tests no acreditan interoperabilidad.
- V: Entrada visible de al menos 48 dp, controles desplazables, recuperación en español, cancelación por Job y cierre idempotente. La legibilidad e interacción física aún requieren T041/T042.

FR-001/002/013 → entrada, validación, admisión y edición; FR-003/004/008 → política de prerrequisitos/Activity; FR-005/006 → selección acotada; FR-007/009 → sesión y supervisor hasta hito; FR-010/014/015 → errores tipados, presentación y diagnóstico; FR-011/012 → cancelación, propietario y cierre. SC-001/003/007 requieren prueba física; SC-002/004/005/006 tienen evidencia sintética y comprobación física pendiente.

## Límites y diferencias de ejecución

- No se añaden reconexión automática, servicio autónomo, selector multisensor, bonding ni aceptación remota.
- Android no aporta identificador por escritura: se serializa y se invalida la sesión tras timeout/fallo. Un duplicado arbitrario del mismo UUID durante otra escritura exitosa no puede distinguirse por un id local; se conserva esta limitación del diseño.
- La fachada de plataforma y propiedad del handle permiten probar adquisición/cierre sin mocks vacíos del SDK. No se ha simulado el framework Android entero ni se ha añadido una dependencia para ello.
- La recuperación del recorrido ya no espera a que termine la preparación criptográfica: SessionPreparation usa un trabajador daemon, sin cola, FutureTask e interrupción solicitada al cancelar. Si el cálculo finito no atiende la interrupción, puede terminar más tarde; su resultado se descarta y los reintentos mientras el trabajador esté ocupado fallan de forma acotada en lugar de acumular cálculos. No se puede forzar desde Kotlin la interrupción de una llamada nativa bloqueada. Pruebas con barreras retienen el cálculo hasta después de terminar el recorrido y verifican cero guardados. Los objetivos reales de 2/60 s siguen pendientes de medición en hardware.
- La regresión de copia local siguió ciclo rojo/verde; el resto de pruebas se incorporó durante construcción e integración, sin afirmar un historial TDD estricto para cada tarea.
- Hooks: `.specify/extensions.yml` ausente; sin hooks before/after implement que ejecutar.

## Correcciones de convergencia T044-T046

- T044: MainActivity delega la decisión del botón en MainViewModel.primaryAction. Las pruebas invocan esa misma ruta. Un candidato de plataforma no disponible muestra error sin intentar activar Bluetooth; los demás bloqueos muestran primero su causa y ejecutan ajustes solo al activar la recuperación ofrecida. No se conecta automáticamente al retornar.
- T045: las regresiones retienen deliberadamente un cálculo no cooperativo mediante una barrera. Con withContext(Default) ambas fallaron por tiempo de espera al cancelar o expirar el plazo. Con SessionPreparation el recorrido termina dentro del límite de prueba de 1 s (menor que 2 s) antes de liberar el cálculo; se verifica cierre único, cero guardados y descarte posterior. El ensayo del plazo inicial usa 250 ms inyectados, sin ampliar los 60 s de producción. La capacidad de cálculo es uno y la cola es cero: diez reintentos durante el cálculo retenido no ejecutan diez cálculos adicionales.
- T046: se añaden cancelaciones en búsqueda/enlace/servicios/preparación/rondas, retorno y recreación simulada de Activity mediante el ViewModel retenido, destrucción real de ViewModelStore y eventos antiguos entregados durante otro intento activo. La carrera del hito comprueba el plazo ya vencido y el resultado único; no se usan esperas largas para ordenar callbacks.
- Las regresiones de cancelación por etapa encontraron un fallo adicional real: el cierre del descriptor pendiente podía entregar ConnectionFailure antes de propagarse CancellationException, mostrando desconexión en vez de cancelación voluntaria. Se corrige la prioridad de la causa explícita antes de publicar el error.
- Sensibilidad de guardias: al retirar temporalmente ambas comprobaciones de generación, oldCallbacksCannotChangeNewActiveAttempt falló por aserción; archivo restaurado byte a byte mediante finally. Con las guardias restauradas pasan todas las pruebas.
- Último comando completo: `:app:testDebugUnitTest :app:assembleDebug --console=plain`, BUILD SUCCESSFUL, 62 pruebas sin fallos ni errores. UUID y archivos Gradle sin cambios para esta feature; git diff --check correcto tras normalizar finales de archivo.
- Validación física T047: ADB consultado de nuevo, 0 dispositivos autorizados conectados. MAN-01 a MAN-06 y T041/T042/T047 permanecen pendientes; no se instala ni se declara interoperabilidad.
