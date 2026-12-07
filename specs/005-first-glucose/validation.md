# Validación NEXT-03 — 2026-11-02

## Estado de entrega

Implementación local disponible:37/40 tareas completadas. T018(MAN-02), T034(MAN-03) y T038(MAN-01) pendientes. No hay aceptación remota ni glucosa real acreditadas por esta ejecución. No se hizo commit ni publicación.

## Base y alcance observado

Base Git main, sin cambios iniciales de código; documentos005 sin registrar. Se conservaron AGP9.1.1, Gradle9.3.1, Java17 y dependencias/SDK. Checklist16/16, sin hooks registrados. .gitignore ya cubría outputs, estado local, credenciales y logs; no hizo falta añadir ignores de herramientas ausentes.

Discrepancias resueltas: edad en segundos, displayOnly en nibble de glucosa, predicción10bits solo en parser aislado, longitud exacta19 y política separada de admisión; antes se cerraba tras auth y permanecía un presupuesto terminado. Solo perfil local NEXT-03/1: status0/state06/nibble0/glucosa39..501 y tiempo coherente; no se infiere semántica normativa ni CRC/variantes. Orden explícito sin wrap inferido.

## Implementación y coordinación

La máquina mantiene sesión/reserva hasta cierre y utiliza un router continuo creado antes de preparar auth. Se integra mediante SessionConnection delegada: AuthenticationInbox y G7PairingEngine conservan su receptor lógico y reglas existentes; no fue necesario reescribir sus archivos para cambiar el origen del Flow. La fase de publicación descarta datos y nunca abre lectura por resolución histórica. La fase de glucosa tiene ventana, ordinal y presupuesto propios. Cancelación/errores de lectura no se sustituyen por Authenticated. La interfaz ya permite cancelar en US1; US3 completa recuperación y regresiones.

Se conservó un interruptor de alcance interno receiveGlucose=false únicamente para regresiones que verifican autenticación aislada en ConnectionAttemptTest; el valor por defecto y el recorrido de producción tienen recepción habilitada. AuthenticationLifecycleTest ejecuta ahora el recorrido habilitado y espera Waiting tras la nueva autenticación; sigue comprobando que un guardado pendiente con éxito histórico no solicita glucosa.

La actualización visible de edad usa el reloj monotónico en GlucoseScreen y repeatOnLifecycle STARTED, en lugar de un ticker residente en MainViewModel. Es una adaptación equivalente a T024: función de texto pura probada, tick<=1s solo con pantalla activa, sin recepción adicional. Volver/onStop descarta el dato; no SavedStateHandle ni persistencia. El observador debug comparte el mismo timestamp del callback, evitando diferencias artificiales de1ms entre entrada y contraste.

## Evidencia de pruebas JVM y compilación

Comando ejecutado con JAVA_HOME apuntando al JBR instalado, sin actualizar herramientas:

    .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:processReleaseMainManifest :app:compileReleaseKotlin --console=plain

Resultado final: BUILD SUCCESSFUL. XML verificados en app/build/test-results/testDebugUnitTest:212 pruebas,0 fallos,0 errores,0 omitidas (34 más que las178 documentadas de la base). APK debug SHA256:F9FFD9482A5EF8B9441BD3F57165502DA2201CC26C07A0530BF5D9D317D4FAC2.

Regresión antes de corregir el parser: FirstGlucoseParserRegressionTest ejecutó2 pruebas y fallaron ambas (segundos/nibble). Después pasan. Fundamentos de presupuesto/router/fixtures y GattSessionRaceTest pasaron antes de integrar UI. La implementación completa no se presenta como TDD íntegro: algunas regresiones de integración se completaron durante la integración.

La primera suite completa encontró una aserción previa de G7ProofFlowTest que contaba cualquier fragmento con primer byte04 como comando auth; se corrigió para comprobar también característica Authentication, sin cambiar criptografía. Al habilitar recepción en la regresión de lifecycle, su expectativa final Authenticated quedó obsoleta; se actualizó a Waiting sin cambiar las comprobaciones de guardado pendiente/exclusión. Se corrigieron errores intermedios de literales/imports antes de la ejecución final; no se contabilizan como aprobación.

| Grupo | Cobertura ejecutada | Límite |
| --- | --- | --- |
| AUTO-P | Parser, fronteras de glucosa, longitud/opcode, segundos/nibble/info, estado/status, orden9combinaciones y wrap | Perfil local; sin dato real |
| AUTO-T |119999/120000ms,599/600s, edad desde recepción y regresión monotónica | Tiempo lógico, no latencia física |
| AUTO-G | Capacidades exactas control, presupuesto auth terminado sustituido, escritura acotada y cierre | Plataforma sintética, no Android BLE real |
| AUTO-H/S | Respuesta durante escritura con confirmación retrasada, fracaso de escritura, guardado fallido/pendiente/histórico | Aceptación remota sintética |
| AUTO-L | Diez ciclos, stop/onCleared/recreación, exclusión durante recepción, desconexión/permisos y datos tardíos | No prueba recursos del stack físico |
| AUTO-U | Mensajes españoles, estados sin datos y vigencia; composición debug/release compila | Sin legibilidad/tacto acreditados |
| AUTO-D | toString redactado, ausencia de logging/persistencia en recorrido nuevo, herramientas debug aisladas | No se hizo captura de datos personales |
| Oráculo | Interpretación independiente, mutaciones de valor/unidad/edad/flags/tendencia/latencia y frontera de vigencia | No valida exactitud clínica ni sensor |

El observador y preview se compilan solo en debug, con puerto sin observador instalado en release. Se verificó su ausencia en manifiesto y clases release; las clases normales FirstGlucoseAttempt/Receiver/Presentation sí deben estar en release. Se descartan metadatos del observador al abandonar pantalla o terminar sin lectura actual. El contraste de texto se realiza en el punto de dibujo; no se tomó como evidencia física por compilarlo o probarlo en JVM.

## Validación visual pendiente

adb devices: cero dispositivos conectados. emulator -list-avds: solo Medium_Phone_API_37.0. No hay reloj/AVD Wear OS redondo192/227dp. T038/SC-005 pendientes: controles>=48dp y desplazamiento definidos en código, no se acredita tamaño táctil ni legibilidad por inspección. No se usa el teléfono como sustituto.

## Validación física pendiente

T018/SC-001 y T034: no hay reloj/sensor disponible. MAN-02/03 no ejecutados. No se afirma aceptación NEXT-02, primera lectura real, plazos físicos<=1s, bonding operativo ni interoperabilidad. MAN-02 también debe comprobar el envejecimiento real; SC-003 queda parcial por esa parte física. Los pasos y el contraste sin registros personales están en quickstart.md y contracts/evidence.md.

## Trazabilidad y constitución

FR-001..012 tienen implementación y cobertura sintética indicada; FR-013 revisado sin persistencia/exportación/logging de glucosa; FR-014 mantiene cierre visual pendiente; FR-015 preserva separación de evidencias. SC-002/006 acreditados localmente; SC-001/005 pendientes, SC-003/004 con lógica probada y medición física pendiente.

I: evolución de capas existentes con diferencias delimitadas. II: procedencia, tiempo, admisión y estados explícitos. III: datos sintéticos y retención temporal, sin cambio de cifrado. IV: regresiones, suite/build y límites separados. V: UI española, limpieza y controles definidos; verificación visual pendiente. No hay desviaciones constitucionales ocultadas como resultados aprobados.
