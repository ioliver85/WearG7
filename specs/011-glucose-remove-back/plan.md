# Plan

Cambio localizado en GlucoseScreen.kt: aplicar la condición existente de
fase distinta de Received al bloque completo de acciones de recuperación.
Kotlin y Compose existentes, sin dependencias ni cambios Gradle.

## Constitución
I: inspeccionados pantalla, enrutamiento, ViewModel, máquina, pruebas y Gradle.
II: no cambia el contenido ni la vigencia de las lecturas.
III: sin datos nuevos, registros o persistencia.
IV: ejecutar testDebugUnitTest y assembleDebug. Sin infraestructura Compose de
pruebas UI en Gradle; no añadir dependencias para esta corrección de visibilidad.
La revisión del bloque verifica las seis fases; interacción visual requiere reloj.
V: se elimina una acción innecesaria y se conservan carga y recuperación.
Sin desviaciones ni cambios de arquitectura.
