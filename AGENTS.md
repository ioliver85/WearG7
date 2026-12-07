# WearG7

## Proyecto existente

Esta carpeta contiene una aplicación Android/Wear OS implementada en Kotlin y
Jetpack Compose, con código en `app/src/main` y pruebas en `app/src/test`.
Antes de proponer cambios, revisar el código, las pruebas y la configuración
Gradle relacionados. Partir de la implementación actual y preservar su
comportamiento salvo que el cambio solicitado indique lo contrario.

## Spec Kit con Codex

- Integración instalada: Codex mediante skills en `.agents/skills`.
- Plantillas, flujo y scripts PowerShell: `.specify`.
- La constitución vigente está en `.specify/memory/constitution.md` y rige las
  especificaciones, planes, tareas y revisiones del proyecto.
- Trabajar en español y seguir el orden: especificación (qué), plan (cómo y con
  qué), tareas e implementación. Usar las skills `$speckit-constitution`,
  `$speckit-specify`, `$speckit-clarify`, `$speckit-plan`, `$speckit-tasks`,
  `$speckit-analyze` y `$speckit-implement` según corresponda.
- Al documentar funcionalidades existentes, distinguir comportamiento observado,
  requisitos nuevos y cuestiones pendientes. No tratar el código existente como
  trabajo por implementar ni reescribirlo para adaptarlo a una plantilla.
- Para cambios de código, ejecutar las verificaciones pertinentes; las pruebas
  unitarias Android pueden ejecutarse con `.\gradlew.bat :app:testDebugUnitTest`.
- No incluir credenciales, datos de sensores ni registros personales en las
  especificaciones o ejemplos.

El proyecto tiene un repositorio Git local. La configuración de un remoto y la
publicación requieren una instrucción explícita.
