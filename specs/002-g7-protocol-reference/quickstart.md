# Guía de validación del estudio documental

## Prerrequisitos

PowerShell, Git y acceso de lectura a las fuentes públicas fijadas. No se requieren reloj, sensor, ADB, credenciales ni instalaciones nuevas. Esta guía valida resultados del estudio cuando existan; el plan por sí solo no los produce.

## Resolver la feature

Desde la raíz del repositorio:

```powershell
$env:SPECIFY_FEATURE_DIRECTORY = 'specs/002-g7-protocol-reference'
& ./.specify/scripts/powershell/check-prerequisites.ps1 -Json
```

Esperado tras planificar: FEATURE_DIR termina en 002-g7-protocol-reference y se encuentra plan.md. Tras generar tareas puede añadirse -RequireTasks -IncludeTasks. La rama real se comprueba separadamente:

```powershell
git -c safe.directory=D:/src/WearG7 branch --show-current
git -c safe.directory=D:/src/WearG7 rev-parse HEAD
git -c safe.directory=D:/src/WearG7 status --short
```

## Escenario 1: referencia y cobertura (US1)

Comprobar presencia de entregas futuras:

```powershell
$featurePath = Join-Path (Get-Location) 'specs/002-g7-protocol-reference'
$required = 'sources.md','protocol-reference.md','comparison.md','reuse-assessment.md','uncertainties.md','next-features.md','validation.md'
$required | ForEach-Object { [pscustomobject]@{ Archivo = $_; Existe = Test-Path (Join-Path $featurePath $_) } }
```

Durante planificación es normal que falten esos siete archivos; no indica que el plan haya fallado. Para aceptar el estudio deben existir todos. Revisar las siete etapas, seguir cada fuente fijada y comprobar símbolos y ramas contra el código; una URL que responde no acredita que apoye la afirmación. Aplicar el [contrato](contracts/evidence-delivery.md).

## Escenario 2: comparación (US2)

Para cada EL comprobar CMP, clasificación única y justificación en ambas bases. Revisar por separado las cinco áreas de FR-006. Seguir cada NEXT hasta evidencia o UNC y comprobar que el orden no presupone componentes ya operativos. Esperado: 100 % cubierto y ninguna recomendación sin trazabilidad.

## Escenario 3: reutilización (US3)

Seguir cada REU hasta licencia, cabeceras, avisos y dependencias en fuentes primarias. Revisar condiciones de incorporación y distribución y decisiones bloqueadas; no aceptar una recomendación solo porque el repositorio sea público. Esperado: 100 % de candidatos con conclusión respaldada o incertidumbre explícita.

## Escenario 4: revisión final y preservación

```powershell
rg -n 'NEEDS CLARIFICATION|\$ARGUMENTS|\[FEATURE NAME\]|\[DATE\]' specs/002-g7-protocol-reference --glob '!quickstart.md'
git -c safe.directory=D:/src/WearG7 diff -- app build.gradle.kts settings.gradle.kts gradle.properties gradle gradlew gradlew.bat
```

Revisar también esta guía manualmente para comprobar que no contiene marcadores pendientes; se excluye de la búsqueda para evitar detectar el propio ejemplo.

Esperado: cero marcadores de plantilla y ninguna diferencia nueva en código/configuración respecto al inicio. Si había cambios iniciales, contrastar hashes y estado antes/después sin restaurarlos ni borrarlos. Inspeccionar también archivos sin seguimiento: diff no los incluye.

Revisar todos los enlaces locales, IDs y FR/SC y realizar lectura de privacidad, sin imprimir potenciales secretos encontrados. Registrar en validation.md resultados reales, cobertura, limitaciones y revisión de los cinco principios. No ejecutar Gradle para una entrega exclusivamente documental ni presentar pruebas históricas como ejecución actual.

## Casos negativos obligatorios de revisión

- Falta una fuente: debe existir UNC y estado parcial/bloqueado si impide revisar cobertura.
- Una recomendación no tiene evidencia: no se acepta hasta enlazarla o convertirla en investigación pendiente.
- Una diferencia coincide con la conversación pero no con la fuente: corregir el hallazgo, no la aplicación.
- Solo hay pruebas sintéticas: no declarar aceptación del sensor ni primera glucosa real.
- Hay datos personales en material externo: no incorporarlos al estudio.

## Resultado esperado

validation.md debe separar planificación terminada, estudio documental terminado y hardware pendiente. Solo el segundo acredita la feature ejecutada; ninguno de los dos primeros acredita el MVP funcionando.
