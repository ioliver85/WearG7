# Plan de implementación documental: Referencia verificable G7

**Rama Git real**: `001-existing-pairing-baseline` | **Fecha**: 2026-10-29 | **Especificación**: [spec.md](spec.md)
**Feature activa**: `002-g7-protocol-reference`. El campo BRANCH del script devuelve el identificador resuelto de feature, no necesariamente la rama Git real.

## Resumen

Producir un estudio reproducible de Juggluco y una comparación con WearG7 hasta la primera glucosa. Se mantienen arquitectura, aplicación, pruebas y dependencias. La implementación de esta feature consiste en documentos de evidencia, no en completar el protocolo en la aplicación.

## Contexto técnico

- Formato: Markdown UTF-8 en español; PowerShell y Git existentes para inspección y validación. Sin dependencias nuevas.
- Base local inspeccionada: `25f44f6c78ad9d96ee52191f6cf7e937634ea39f`; no hay diferencias versionadas al iniciar. `specs/` contiene trabajo no registrado que debe conservarse.
- Plataforma existente, solo como contexto: Android/Wear OS, Compose plugin 2.3.21, AGP 9.1.1, Java 17 en opciones de compilación, SDK mínimo 30 y objetivo/compilación 37. No se modifican.
- Almacenamiento del estudio: archivos de esta feature; no base de datos, claves, paquetes personales ni exportaciones de dispositivo.
- Dependencias externas futuras: acceso de lectura a fuentes públicas fijadas de Juggluco y textos de licencia primarios. Una consulta fallida se registra como bloqueo de cobertura.
- Pruebas: revisión de enlaces, referencias cruzadas, cobertura de requisitos, fórmulas y campos frente a las fuentes, privacidad y diferencia antes/después. No se exige Gradle para documentos.
- Escala: siete etapas, cinco áreas de discrepancia y todos los candidatos necesarios hasta la primera glucosa. No hay objetivo de rendimiento de la aplicación en esta feature.
- Incógnitas de diseño resueltas en [research.md](research.md): selección de fuente, preservación local, formato de evidencia, tratamiento de licencias y validación. Las incógnitas de protocolo serán resultados del estudio, no bloqueos para diseñarlo.

## Comprobación de la constitución

| Principio | Antes de investigar el diseño | Después del diseño |
| --- | --- | --- |
| I. Evolución desde el código existente | Conforme: spec, inventario, Gradle, motor, orquestación y prueba sintética inspeccionados | Conforme: comparación por evidencia; ninguna reescritura |
| II. Integridad y estados explícitos | Conforme: clave local y primera glucosa son resultados distintos | Conforme: unidades, campos, errores y evidencia exigidos en el contrato documental |
| III. Privacidad | Conforme: no se necesitan datos personales | Conforme: prohibición de secretos y de copiar capturas/fixtures personales |
| IV. Verificación proporcional | Conforme: trabajo documental | Conforme: guía reproducible; no se equipara revisión con interoperabilidad |
| V. Sencillez y mantenibilidad | Conforme: español y arquitectura preservada | Conforme: sin funciones visuales, servicios o reintentos añadidos |

Resultado previo y posterior: PASA, sin excepciones. No se certifican retroactivamente las carencias heredadas.

## Estructura del proyecto

### Documentación de esta feature

```text
specs/002-g7-protocol-reference/
  spec.md
  checklists/requirements.md
  plan.md
  research.md
  data-model.md
  contracts/evidence-delivery.md
  quickstart.md
  tasks.md                      (fase posterior; no generado ahora)
  sources.md                    (entrega futura)
  protocol-reference.md         (entrega futura)
  comparison.md                 (entrega futura)
  reuse-assessment.md           (entrega futura)
  uncertainties.md              (entrega futura)
  next-features.md               (entrega futura)
  validation.md                 (entrega futura)
```

### Código existente que se consulta, sin modificar

```text
app/build.gradle.kts
app/src/main/AndroidManifest.xml
app/src/main/java/com/example/wearg7/
  bluetooth/  crypto/  protocol/  glucose/  storage/  service/  ui/
app/src/test/java/com/example/wearg7/
  bluetooth/  crypto/  protocol/  glucose/  ui/
specs/001-existing-pairing-baseline/
```

Decisión: separar decisiones de diseño en research.md de resultados verificables en los siete documentos futuros. El contrato es una interfaz de entrega al revisor; no añade endpoints ni modifica BLE.

## Fase 0: investigación del diseño completada

Determinar cómo fijar fuentes y bases, representar evidencia y conflictos, evaluar condiciones y validar un estudio sin hardware. Decisiones y alternativas en research.md. La consulta externa exhaustiva del protocolo se reserva a las tareas del estudio; este plan no presenta ese trabajo como completado.

## Fase 1: diseño completado

Modelo de registros e invariantes en data-model.md, esquema y aceptación de entrega en contracts/evidence-delivery.md y validación en quickstart.md. No quedan aclaraciones de diseño bloqueantes.

## Ejecución documental prevista para las tareas posteriores

1. Registrar revisión local, estado inicial y hashes de archivos de aplicación/configuración; fijar y comprobar la revisión externa y licencias.
2. Inventariar fuentes y seguir llamadas desde descubrimiento hasta primera glucosa, incluyendo ramas opcionales y dependencias JNI/nativas.
3. Documentar mensajes, formatos, fragmentación, unidades, tiempos, rechazos y condiciones por etapa. Registrar evidencia ausente en uncertainties.md.
4. Comparar con WearG7, resolver o delimitar las cinco discrepancias y señalar candidatos conservables. No copiar automáticamente defectos de la referencia.
5. Examinar procedencia, licencias por archivo y dependencias; emitir recomendaciones condicionadas y bloqueos concretos, sin cambiar licencia ni incorporar código.
6. Ordenar siguientes features según dependencias hasta primera glucosa; enlazar hallazgos y evidencias.
7. Revisar FR-001 a FR-014 y SC-001 a SC-006, privacidad, fuentes y preservación. Emitir resultado completo/parcial/bloqueado y límites.

Las historias US1 y US2 entregan valor independiente; la comparación necesita fuentes fijadas. US3 puede inventariar licencias en paralelo con el recorrido, pero sus recomendaciones finales dependen de candidatos identificados. No se exige paralelismo para implementar el estudio.

## Trazabilidad y aceptación

| Requisitos | Documento futuro | Aceptación |
| --- | --- | --- |
| FR-001/002 | sources.md | Revisiones, diferencias locales y localizadores reproducibles |
| FR-003/004/007 | protocol-reference.md | Siete etapas, mensajes/campos y evidencia o incertidumbre |
| FR-005/006 | comparison.md | Clasificación por elemento y cinco análisis explícitos |
| FR-008/009 | reuse-assessment.md | Candidatos, condiciones, dependencias y recomendaciones |
| FR-010 | uncertainties.md | Decisión afectada y vía de resolución |
| FR-011 | next-features.md | Orden justificado hasta primera glucosa |
| FR-012/013/014 | validation.md y conjunto | Privacidad, preservación, cobertura y referencias |

## Riesgos y medidas

- Fuente inaccesible: registrar bloqueo; no declarar completa la cobertura no revisada.
- Referencia defectuosa o ambigua: conservar observación y desacuerdo, con comprobación pendiente; no trasladarlo al código.
- Condiciones no concluyentes: bloquear solo la incorporación afectada y documentar la resolución necesaria.
- Deriva local o externa: comparar siempre revisiones concretas y diferencias; no usar enlaces a rama móvil como evidencia final.
- Datos personales en fuentes: documentar estructura sin reproducir registros, códigos, claves o identificadores.

## Complejidad

No se requieren excepciones constitucionales, bibliotecas nuevas ni cambios arquitectónicos. El comando termina en diseño; tasks.md y los resultados del estudio se producirán después.
