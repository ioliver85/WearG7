# Plan: conservar lectura al minimizar
Fecha: 2026-11-03. Especificación: [spec.md](spec.md).

## Resumen y contexto técnico
Kotlin, Android/Wear OS minSdk 30, compile/target 37; Compose y lifecycle existentes. JUnit4 y coroutines-test. Sin dependencias nuevas ni cambios Gradle. Estado retenido solo en memoria de MainViewModel.
Separar suspensión del host de stop destructivo: nuevo método privado cancela máquina e intento sin discardReading; invocarlo al ocultarse (también después de gracia del diálogo). stop explícito conserva descarte. onCleared descarta lectura por limpieza de datos al destruir propietario.

## Constitución antes y después del diseño
I: inspeccionados Activity, ViewModel, máquina, pantalla, pruebas y Gradle; cambio localizado sobre modificaciones locales existentes.
II: conservar lectura y tiempo originales, sin simular vigencia ni nuevos datos.
III: sin nueva persistencia, códigos ni registros personales.
IV: regresión reproducible con fixtureMachine/GlucoseSession; ejecutar unitarias y assembleDebug. Validación física separada pendiente.
V: sin cambios visuales; antigüedad existente; cancelación y limpieza de recursos conservadas.
Sin desviaciones ni cambios de arquitectura.

## Estructura y fases
Documentación en specs/010-preserve-minimized-state. Código en app/src/main/java/com/example/wearg7/MainViewModel.kt. Regresiones en app/src/test/java/com/example/wearg7/FirstGlucoseLifecycleTest.kt. Primero regresión, después corrección, verificación y resultados.
