# Guía de validación

## Estado

Implementación de búsqueda manual realizada; validación automatizada completada y validación física pendiente. Ver evidencia al final de este documento.

## Prerrequisitos

Desde la raíz del proyecto, disponer del JDK y SDK Android compatibles con el Gradle existente. Para validación física, reloj Wear OS autorizado, APK instalado y permisos concedidos. No incluir códigos, direcciones, lecturas ni identificadores reales en evidencias compartidas.

## Verificación automatizada tras implementar

```powershell
Set-Location D:/src/WearG7
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

Esperado: suite completa sin fallos y APK debug generado. Las pruebas nuevas deben inyectar TestCoroutineScheduler como reloj monotónico; no esperar diez minutos reales en JVM.

| Escenario sintético | Resultado esperado |
| --- | --- |
| Sin candidato a 12/60/599 s | Sigue buscando |
| Sin candidato a 600 s | NotFound, fuente cerrada una vez, no conecta |
| Hallazgo a 5/480/599 s | Retorno inmediato y conexión, sin espera restante |
| Hallazgo a 600 s o después | Rechazado; un único resultado terminal |
| Hallazgo a 599 s, conexión posterior | Cruza 600 s; conserva límites individuales y 60 s previos a autenticación desde hallazgo |
| Aceptación a 599,9 s y limpieza posterior a 600 s | Hallazgo conserva validez; conecta salvo cancelación o error, sin timeout de búsqueda residual |
| Anuncio contra cancelación o timeout | Ambas ordenaciones; cero conexión después de cancelación/vencimiento aceptados |
| Error, permisos o Bluetooth perdidos | Causa original y limpieza |
| Stop, doble pulsación, reintento | Sin actividad residual ni paralela; reintento dispone de plazo nuevo |
| Recuperación tras desconexión | Objetivo dirigido, 12 s de búsqueda, 60 s iniciales, pausas y límites globales intactos |

Conservar CandidateSelectionTest y RecoveryTargetSelectionTest para selectores de recuperación; añadir pruebas del selector manual y de enrutamiento en máquina, sesión, ciclo de vida y UI. Las regresiones de autenticación/guardado/glucosa deben seguir pasando.

## Validación física

1. Registrar modelo del reloj, versiones de sistema/app, condiciones y resultado sin datos personales.
2. Iniciar búsqueda sin sensor detectable; observar continuidad después de 12 s y un minuto, Cancelar legible y agotamiento a diez minutos. Con pantalla activa, mensaje dentro del segundo siguiente. Reintentar y comprobar plazo nuevo.
3. En recorridos separados, cancelar, apagar Bluetooth y abandonar primer plano durante búsqueda. Verificar terminación y ausencia de conexión tardía.
4. Con sensor disponible en condiciones controladas, comprobar paso a conexión tan pronto como se detecte, incluso tras una espera prolongada. No afirmar autenticación ni glucosa si solo se observa hallazgo.
5. Comprobar búsqueda, cancelación y error en tamaños de reloj afectados. No añadir mecanismos para sostener búsqueda en segundo plano como parte de esta funcionalidad.

Medir plazos con tiempo transcurrido, sin ajustar la hora civil como referencia. Registrar lo no reproducible como pendiente, nunca como aprobado.

## Referencias

Contrato detallado: [contracts/search-contract.md](contracts/search-contract.md). Estados y arbitraje: [data-model.md](data-model.md). Decisiones: [research.md](research.md).

## Evidencia de implementación — 2026-11-03

- Preparación T001-T004 completada. Sin nuevas dependencias ni cambios Gradle/SDK. Ignore existente suficiente. CandidateScanner tiene puerto manual obligatorio con ManualSearchBudget; fixtures antiguos adaptados mediante TestCandidateScanner exclusivamente de pruebas.
- Regresión inicial: `:app:testDebugUnitTest --tests '*InitialCandidateSelectionTest' --tests '*ManualSearchAttemptTest'` compiló y ejecutó cinco pruebas: cuatro fallaron con el comportamiento temporal anterior y una pasó. Esto demuestra detección del defecto, no solo incompatibilidad de firmas.
- T005-T010: selector manual, enrutamiento y sesión implementados. Pruebas de hallazgo 5/480/599 s, limpieza desde 599,9 s hasta 600,1 s, presupuesto posterior 60 s y autenticación 120 s pasan junto a ConnectionAttemptTest sin cambiar sus expectativas de autenticación.
- T011-T020: 40 pruebas seleccionadas pasan: InitialCandidateSelectionTest, ManualSearch*, G7UiStateTest, ConnectionAttemptTest, PermissionRecoveryTest y FirstGlucoseLifecycleTest. Se verificaron agotamiento a 600 s, reloj compartido entre capas, igualdad/límite tardío en ambas ordenaciones explícitas, puerto sin cota propia, reserva previa lenta, reintento, pulsaciones repetidas, cancelación durante limpieza aceptada, error, permisos/Bluetooth y stop/clear del ViewModel.
- La prueba de cancelación descubrió un resultado inicial nulo cuando se copiaba antes de finalizar la limpieza. G7StateMachine.execute ahora espera el job de sesión en su finally antes de copiar el resultado. Regresión corregida y verificada.
- Ejecución con JAVA_HOME establecido solo en el proceso a `C:/Program Files/Android/Android Studio/jbr`; el entorno inicial no tenía Java en PATH. Gradle requiere acceso a la caché local fuera del sandbox; ejecución autorizada. No se cambió configuración global.
- `adb devices`: lista vacía. T024 queda pendiente: ningún reloj/sensor autorizado disponible para validar diez minutos reales, latencia visible y legibilidad. Los resultados JVM no prueban interoperabilidad.

### Verificación final T021-T023

- Comando: `$env:JAVA_HOME='C:/Program Files/Android/Android Studio/jbr'; .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`.
- Resultado: BUILD SUCCESSFUL; 258 pruebas en 70 suites, cero fallos, errores y omisiones, según XML de `app/build/test-results/testDebugUnitTest/`. APK debug generado en `app/build/outputs/apk/debug/app-debug.apk`.
- T021: nuevas regresiones en RecoveryIsolationTest prueban búsqueda manual de ocho minutos seguida de recuperación con ventanas de 12 s y pausas 5/15/30 s; un puerto dirigido detenido sigue venciendo a los 60 s previos a autenticación. Las pruebas existentes mantienen tres intentos y presupuesto global de diez minutos desde desconexión, selección dirigida y conflictos.
- T022: revisión de FR-001 a FR-010 y constitución completada. I: cambio localizado en puertos/scanner/tiempos/sesión/máquina y dobles, sin reescritura ni dependencias. II: hallazgo sigue siendo candidato; autenticación, guardado y glucosa mantienen su admisión y estados. III: sin nueva persistencia, transmisión ni registros personales; fixtures sintéticos. IV: regresiones demostradas, suite y compilación aprobadas; hardware pendiente declarado. V: lógica fuera de Compose, Cancelar/Reintentar existentes y primer plano conservados; legibilidad física pendiente en T024.
- No fue necesario cambiar MainViewModel, MainActivity ni textos de producción: sus rutas vigentes pasan las regresiones. El cambio de orden en execute garantiza copiar el resultado después de limpiar la sesión cancelada.
- `git diff --check`: sin errores; Git avisa de normalización LF/CRLF en archivos editados. No se hicieron commits ni acciones remotas. No existe `.specify/extensions.yml`, por lo que no hay hooks before_implement/after_implement.
- Limitaciones: advertencia inicial del SDK sobre esquema XML y avisos de APIs Android obsoletas existentes; no impidieron pruebas ni compilación. Sin comprobación de reloj/sensor real, comportamiento de diez minutos en hardware, legibilidad ni latencia visible real.
