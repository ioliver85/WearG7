# Validación de recuperación automática — 2026-11-02

## Estado de entrega

Implementación local disponible: 31/33 tareas completadas. T018 (MAN-01) y T025 (MAN-02/MAN-03) pendientes por falta de reloj/sensor y superficies Wear redondas. No se acredita autenticación ni reconexión física o recepción real. Sin commit ni publicación.

## Base y preparación — T001/T002

Inspección de código, pruebas, Gradle y documentos completada. Rama main con cambios locales de NEXT-03 anteriores a este trabajo, preservados. AGP 9.1.1, Gradle 9.3.1, Java compatible 17, SDK y dependencias se mantienen. .gitignore cubre build, .gradle, .kotlin, IDE, credenciales y logs; no se encontraron configuraciones Docker/Node/Terraform/Helm que requieran ignores adicionales. No se ignora el wrapper JAR necesario.

Checklist requirements.md: 16/16, consultado sin editar sus marcas. No existe .specify/extensions.yml; sin hooks previos ni posteriores. JBR instalado de Android Studio disponible para Gradle. adb devices: cero dispositivos. emulator -list-avds: solo Medium_Phone_API_37.0, que no sustituye un reloj redondo.

## Implementación y ajustes de integración

G7StateMachine posee el recorrido, reserva única, requisitos actuales y cancelación. SessionAttempt es la extracción del recorrido de una sesión que antes estaba en G7StateMachine; conserva autenticación completa, router, recepción y publicación confirmada. Se usó archivo separado para mantener explícito el límite entre sesión y ciclo, en lugar de una función grande en el mismo archivo del plan. No cambia el protocolo ni los formatos cifrados.

Cada sesión tiene generación única, material provisional y router nuevos. El resultado tipado separa lectura, fallo con fase/timestamp, cancelación y publicación pendiente. El objetivo permanece en el contexto del recorrido; StoragePending es una variante separada del fallo. La variante AuthenticationOnly y los interruptores receiveGlucose/automaticRecovery permiten regresiones de sesión aislada; la ruta normal de producción recibe glucosa y habilita recuperación.

Los intentos se buscan por dirección observada y con un handle fresco/coherente. La selección libre conserva su comportamiento; el puerto dirigido sin implementación falla cerrado, nunca vuelve a búsqueda libre. G7GattClient verifica dirección del handle. Esto es continuidad del extremo del perfil FR-002, sin prueba criptográfica de identidad física única ni inferencia de rotación.

El recorrido conserva la reserva durante las pausas, cierra cada sesión antes de la siguiente y limita recuperación a tres intentos y 600 s desde el corte observado, con pausas 5/15/30 s. Solo Disconnected con objetivo inicia ciclo; la tabla cerrada de fallos decide su continuación. Cada intento repite J-PAKE, prueba remota y publicación; no carga credenciales legadas ni abre recepción por confirmación histórica.

Cancelación y publicación del resultado comparten árbitro; eventos tardíos no pueden reemplazar un terminal cancelado. El timeout global envuelve todas las fases. Una E/S final ya iniciada conserva StoragePending al cancelar/vencer; no se promete abortarla ni convertir una confirmación histórica en éxito de sesión. El contador de tres intentos no oculta rechazo o guardado incierto.

La UI española muestra fase, intento, cuenta atrás, cancelación, agotamiento e intervención. El tick solo presenta tiempo; no inicia conexiones. MainViewModel actualiza requisitos también durante pausa. onStop conserva parada/descarte, sin reinicio en onResume. Datos parciales se descartan entre sesiones y salir de pantalla descarta el resultado; la edad de una lectura exitosa sigue el contrato 005.

## Evidencia de ejecución

Comando final con JAVA_HOME apuntando a C:/Program Files/Android/Android Studio/jbr, sin actualizar herramientas:

    .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:compileReleaseKotlin --console=plain

Resultado: BUILD SUCCESSFUL. XML revisados en app/build/test-results/testDebugUnitTest: **239 pruebas, 0 fallos, 0 errores, 0 omitidas**. Son 27 pruebas adicionales respecto a las 212 documentadas de la base de primera lectura. APK debug: app/build/outputs/apk/debug/app-debug.apk. SHA256: B61C21509EF9848AEB206DFF55A9C4CD0EEDC2DBBA65FFD5DE30B9930951591C.

Los tests iniciales de nuevos tipos/puertos no compilaban antes de implementar esas entradas, confirmando su ausencia, no un fallo de comportamiento medido. Dos regresiones sí reprodujeron fallos de comportamiento durante la integración y se corrigieron antes del resultado final:

- Corte inmediatamente después de publicación confirmada y antes de recepción: el resultado AuthenticationOnly podía ocultar el corte. Ahora el fallo conserva precedencia y el ciclo recupera.
- Vencimiento global durante publicación final suspendida: podía terminar como Exhausted. La sesión ahora transiciona explícitamente su AuthenticationAttempt al cancelar/fallar y conserva StoragePending incluso si el writer todavía no ha vuelto.

No se presenta toda la implementación como TDD íntegro: algunas pruebas de integración/aislamiento completaron la cobertura sobre fundamentos ya implementados. La reserva, publicación y parsing existentes no se relajaron para pasar pruebas. fixtureMachine de primera lectura usa automaticRecovery=false para conservar pruebas del intento aislado; las nuevas pruebas ejercitan el valor por defecto de producción.

| Grupo | Evidencia automatizada ejecutada | Límite |
| --- | --- | --- |
| AUTO-01 | RecoveryTargetSelectionTest y AutoReconnectionTest: dirección exacta, ajenos, rotación no inferida, conflicto de handles, cancelación de fuente, ausencia de fallback, objetivo no identificado | No prueba BLE Android físico ni unicidad física |
| AUTO-02 | RecoveryPolicyTest, RecoveryTerminationTest: fronteras 4999/5000,14999/15000,29999/30000, tiempos reales lógicos 5000/20000/50000 y cero cuarto intento automático | Sin tolerancia física medida |
| AUTO-03 | RecoveryTerminationTest: 599999/600000 y matriz global en scan, connect, services, prepare, auth, publish, read y pausa; presupuesto no renovado | Reloj controlado, no reloj real del sensor |
| AUTO-04 | Matriz completa de FailureCategory por ConnectionStage; desconocidos/rechazos/timeouts auth detienen; rechazo en intento 3 es intervención | No valida respuestas de sensor real |
| AUTO-05 | Reautenticación/publicación por sesión, corte pospublicación, publicación incierta en intento 3 y al vencer, AuthenticationLifecycleTest conserva resolución histórica sin éxito nuevo | Backends sintéticos y regresiones; sin nuevo ensayo cifrado Android |
| AUTO-06 | Cancelación/permisos en pausa, cierre por deadline en todas las fases, stop/onCleared/recreación; regresiones ConnectionAttemptTest de cancelación por etapas | Recursos de plataforma simulados |
| AUTO-07/08 | RecoveryIsolationTest: diez ciclos, nuevo recorrido manual, mensajes de sesión cerrada ignorados, reserva única y cero admisión ajena durante pausa | No demuestra fugas del stack BLE físico |
| AUTO-09 | RecoveryPresentationTest: cuenta atrás por techo, fases y acciones, Active propio no oculta Cancelar; debug/release compilan | No acredita legibilidad ni tacto en reloj |
| AUTO-10 | RecoveryPrivacyTest: representaciones redactadas; revisión de contexto/UI sin nueva persistencia, exportación ni logging personal | No se capturaron datos personales |

## Validación física y visual pendiente

T018/SC-001: no hay reloj/sensor conectado; no se ejecutaron los tres ensayos de recuperación ni se contrastó glucosa real. Repetir J-PAKE tras vínculo previo y la continuidad de dirección deben demostrarse físicamente; incompatibilidad implica revisar perfil, sin fallback.

T025: no se ejecutó MAN-02 físico ni MAN-03 en 192/227 dp. El código conserva scroll y objetivos >=48 dp, pero compilación/mapeos no acreditan legibilidad o tamaño táctil. SC-002/003 tienen evidencia lógica y mediciones físicas pendientes; SC-006 pendiente. No se usó el AVD de teléfono como sustituto.

## Trazabilidad y constitución — T030/T032/T033

FR-001..013: implementación y pruebas de ciclo/selección/autenticación/lifecycle descritas. FR-014: sin persistencia/exportación/logging nuevos; FR-015: UI definida, validación visual pendiente; FR-016: evidencia separada. SC-004/005 comprobados sintéticamente; SC-001/006 pendientes; SC-002/003 parciales por sus medidas físicas.

I: evolución desde árbol local preservado, sin reescritura criptográfica. II: procedencia, sesión y edad conservadas, sin éxito por autenticación aislada. III: material temporal y backend cifrado vigente, diagnósticos redactados. IV: suite/build y regresiones documentadas con límites. V: UI española y limpieza acotada, revisión física/visual pendiente. No hay desviaciones constitucionales declaradas como aprobadas.

Enlaces locales revisados y git diff --check sin errores (solo avisos de normalización LF/CRLF). Los archivos nuevos de producción se revisaron también por espacios finales. Checklist no modificado. La implementación local no equivale a aceptación completa hasta ejecutar las dos tareas manuales pendientes.
