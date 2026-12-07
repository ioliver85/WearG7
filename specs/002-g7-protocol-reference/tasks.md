# Tareas: Referencia verificable del protocolo Dexcom G7 y condiciones de reutilización

**Entrada**: Documentos de `specs/002-g7-protocol-reference/`.
**Prerrequisitos**: spec.md, plan.md, research.md, data-model.md, contracts/evidence-delivery.md y quickstart.md.
**Alcance**: Implementación documental del estudio; no modificar aplicación, pruebas, Gradle, dependencias ni arquitectura. No copiar código externo, publicar, instalar ni recopilar datos del sensor.
**Verificación**: Revisión documental explícita conforme a la especificación. No se generan tests Android, fixtures ni compilaciones. Los resultados históricos no cuentan como comprobaciones nuevas.
**Organización**: Tres historias: US1 (P1), US2 (P1) y US3 (P2). Las 24 tareas están completadas documentalmente; incertidumbres y límites en validation.md.

## Formato y rutas

Cada línea ejecutable usa `- [ ] Tnnn [P opcional] [USn si corresponde] descripción con ruta`.
Las rutas son relativas a la raíz del repositorio. Para operaciones de archivos resolverlas desde `D:/src/WearG7` y usar rutas absolutas. [P] indica oportunidades de trabajo en archivos distintos una vez cumplidas las dependencias; no exige agentes ni autoriza escrituras concurrentes en archivos compartidos.

## Fase 1: Preparación

**Objetivo**: Preservar el estado actual y preparar el registro de aceptación, sin reinicializar el proyecto.

- [X] T001 Registrar HEAD completo, rama real, estado Git y hashes SHA-256 iniciales de archivos de app excluyendo build y de configuración raíz/Gradle en specs/002-g7-protocol-reference/sources.md; incluir archivos sin seguimiento relevantes y conservar diferencias preexistentes, sin imprimir secretos ni contenido personal.
- [X] T002 Crear specs/002-g7-protocol-reference/validation.md con registros VAL para FR-001 a FR-014 y SC-001 a SC-006 y estado inicial no realizado; aplicar «los resultados son comprobado, parcial, bloqueado o no realizado con motivo» e identificar qué evidencia deberá enlazarse para cada criterio.

## Fase 2: Fundamentos comunes

**Objetivo**: Fijar fuentes y reglas que necesitan todas las historias. No iniciar historias hasta completar T003–T005.

- [X] T003 Verificar en lectura el repositorio https://github.com/j-kaltes/Juggluco y el commit candidato d8233ce3fe18ae57031a670c0c23677426733830; fijar revisión, fecha de consulta y registros SRC en specs/002-g7-protocol-reference/sources.md con «origen, revisión inmutable, fecha, ruta, símbolo, líneas/localizador, acceso verificado o bloqueo»; justificar cualquier revisión alternativa antes de comparar y usar enlaces a commit completo.
- [X] T004 Crear specs/002-g7-protocol-reference/uncertainties.md con registros UNC y campos «asunto, evidencia disponible, consecuencia, decisión afectada, vía y condición de resolución, estado»; aplicar «abierta → resuelta con evidencia; puede pasar a bloqueada con causa explícita y volver a abierta cuando haya acceso o información nueva. No se resuelve por caducidad» y «Valores desconocidos se marcan con UNC, nunca con valores supuestos. Un campo que no aplica se explica»; registrar inmediatamente cualquier acceso fallido detectado en T003.
- [X] T005 Completar el inventario SRC en specs/002-g7-protocol-reference/sources.md siguiendo llamadas de descubrimiento hasta recepción, incluidas clases base, JNI, código nativo, cabeceras y dependencias de licencias; separar las fuentes realmente leídas de las pendientes y enlazar bloqueos con specs/002-g7-protocol-reference/uncertainties.md, sin incorporar fuentes externas al repositorio.

**Punto de control**: Fuente fijada e inventario suficiente para inspeccionar las siete etapas. Si el acceso impide revisar cobertura, registrar estado parcial/bloqueado y no marcar esta base ni las historias como completas; continuar solo trabajo independiente respaldado por fuentes accesibles.

## Fase 3: US1 - Consultar una referencia verificable (P1, primera entrega útil)

**Objetivo**: Describir el recorrido completo hasta primera glucosa con evidencia o incertidumbres justificadas.
**Validación independiente**: Seguir cada elemento EL hasta SRC o UNC y verificar las siete etapas, sin ejecutar WearG7 ni disponer de hardware.

- [X] T006 [P] [US1] Crear specs/002-g7-protocol-reference/protocol-reference.md con etapas «descubrimiento, conexión, J-PAKE, autenticación, certificados, bonding o recepción» y registros EL con «etapa, propósito, precondición, entrada/salida, orden/rama, mensaje/campo, formato/unidad/tiempo cuando aplique, éxito/error, evidencia, nivel»; respetar «Cada EL tiene fuente o UNC; cada etapa tiene al menos un EL y sus ramas identificadas o inciertas».
- [X] T007 [US1] Documentar descubrimiento y conexión en specs/002-g7-protocol-reference/protocol-reference.md: selección de candidato, UUID, servicios/características, suscripciones, propiedades y tipos de operación, tiempos límite, desconexión y liberación observados, con símbolos y fuentes fijadas; indicar lo no encontrado sin inventarlo.
- [X] T008 [US1] Documentar J-PAKE en specs/002-g7-protocol-reference/protocol-reference.md: comandos, rondas, fragmentación, serialización, parámetros, generación/verificación de pruebas y derivación, incluyendo entradas inválidas y resultados observados; tratar constantes y fórmulas como hechos del código, no como recomendaciones automáticas.
- [X] T009 [US1] Documentar autenticación, certificados y bonding en specs/002-g7-protocol-reference/protocol-reference.md, siguiendo desafíos, respuestas, estados y ramas de claves nuevas o persistidas hasta habilitar datos; identificar qué acepta el sensor según el código y qué necesita confirmación independiente.
- [X] T010 [US1] Documentar primera recepción en specs/002-g7-protocol-reference/protocol-reference.md: solicitudes, notificaciones, formato, offsets, anchura y signo de campos, unidades, tiempo/antigüedad, indicadores, estados, validaciones y rechazos; separar campos existentes en la trama de funciones excluidas del MVP, sin añadirlas a la aplicación.
- [X] T011 [US1] Revisar cobertura y referencias de US1 en specs/002-g7-protocol-reference/validation.md y registrar incógnitas o contradicciones en specs/002-g7-protocol-reference/uncertainties.md; aplicar «código observado, comprobación sintética, inferencia, prueba física» y «Para afirmaciones mixtas se separa cada evidencia; no se eleva el nivel por asociación», sin dar por realizada ninguna prueba sintética o física.

**Punto de control**: US1 revisable por sí sola. Una entrega útil de referencia no cierra el resto de la feature ni demuestra interoperabilidad.

## Fase 4: US2 - Saber qué conservar y qué falta (P1)

**Objetivo**: Clasificar la base existente y priorizar diferencias hasta primera glucosa.
**Validación independiente**: Contrastar ambos códigos fijados, comprobar cada clasificación y las cinco áreas obligatorias, y seguir las recomendaciones hasta sus fuentes.

- [X] T012 [US2] Crear specs/002-g7-protocol-reference/comparison.md con registros CMP por EL y campos «elemento, referencia externa, referencia local o ausencia justificada, clasificación, motivo, impacto, validación pendiente»; aplicar «coincidente, diferente, ausente, pendiente de verificar. Es única por hallazgo; dividir elementos compuestos si necesitan clasificaciones distintas» y «Cada CMP referencia un EL y ambas bases; la ausencia requiere búsqueda y alcance inspeccionado, no solo falta de un archivo homónimo»; revalidar el inventario 001 contra el checkout e identificar alcanzable/aislado/esqueleto.
- [X] T013 [US2] Contrastar hash, serialización y verificación de pruebas en specs/002-g7-protocol-reference/comparison.md, leyendo crypto/ZeroKnowledgeProof.kt, G7JPake.kt, P256.kt, PinCodec.kt, SharedKeyDeriver.kt, protocol/G7PairingEngine.kt bajo app/src/main/java/com/example/wearg7/ y sus pruebas en app/src/test/java/com/example/wearg7/ frente a los símbolos SRC de Juggluco; confirmar, matizar o refutar los hallazgos previos, incluidas limitaciones de vectores sintéticos y posibles errores de la referencia.
- [X] T014 [US2] Contrastar tipos de escritura GATT y parser en specs/002-g7-protocol-reference/comparison.md, leyendo bluetooth/G7GattClient.kt y glucose/G7EgvParser.kt bajo app/src/main/java/com/example/wearg7/ y pruebas relacionadas frente a las fuentes SRC; revisar unidades de antigüedad, offsets, máscaras, indicadores, condiciones de validez y efecto esperado de las diferencias sin corregir código.
- [X] T015 [US2] Completar en specs/002-g7-protocol-reference/comparison.md las etapas restantes, navegación de lectura y límite del flujo, contrastando G7StateMachine, G7BondManager, G7CertificateAuthenticator, G7ConnectionService y G7App bajo app/src/main/java/com/example/wearg7/; enlazar incertidumbres en specs/002-g7-protocol-reference/uncertainties.md y registrar la revisión independiente de las cinco áreas en specs/002-g7-protocol-reference/validation.md.
- [X] T016 [US2] Crear propuesta técnica preliminar de siguientes alcances en specs/002-g7-protocol-reference/next-features.md con registros NEXT y campos «objetivo, corrección/capacidad/conservación, prioridad razonada, dependencias, validación requerida»; aplicar «Todo NEXT llega a evidencia o UNC a través de CMP/REU; dependencias sin ciclos y prioridad justificada», identificar componentes conservables y limitar el orden hasta primera glucosa; señalar condiciones de reutilización todavía pendientes de US3.

## Fase 5: US3 - Decidir la reutilización con condiciones explícitas (P2)

**Objetivo**: Ofrecer recomendaciones por candidato con procedencia, condiciones y bloqueos concretos.
**Validación independiente**: Seguir cada ficha REU a fuentes primarias de licencia, avisos y dependencias y revisar su recomendación, sin incorporar código ni decidir una licencia nueva.

- [X] T017 [P] [US3] Crear inventario inicial de candidatos por alcance en specs/002-g7-protocol-reference/reuse-assessment.md, a partir de SRC y cabeceras/dependencias inspeccionadas, con campos «alcance, origen, licencia y avisos, dependencias, condiciones por uso/incorporación/distribución, recomendación y motivo»; dejar identificados los puntos sin evidencia para incorporación posterior a UNC, sin presuponer permiso por disponibilidad pública.
- [X] T018 [US3] Completar y reconciliar candidatos en specs/002-g7-protocol-reference/reuse-assessment.md con EL/CMP; consultar licencia raíz, avisos por archivo, autoría y dependencias necesarias en la revisión fijada y fuentes primarias aplicables, ampliar SRC en specs/002-g7-protocol-reference/sources.md si procede y distinguir condiciones observadas de interpretaciones y decisiones pendientes.
- [X] T019 [US3] Emitir recomendaciones por candidato en specs/002-g7-protocol-reference/reuse-assessment.md aplicando «conservar código local, adaptar, incorporar o investigar. No implica autorización de ejecución» y «Todo REU tiene condiciones respaldadas o UNC que bloquea la decisión concreta»; registrar decisiones bloqueadas, consecuencias y vías de resolución en specs/002-g7-protocol-reference/uncertainties.md sin copiar código, adoptar licencia o publicar.
- [X] T020 [US3] Validar candidatos, procedencia, enlaces y recomendaciones de US3 en specs/002-g7-protocol-reference/validation.md; comprobar cobertura de todos los candidatos y condiciones por incorporación/distribución, sin interpretar una conclusión parcial como autorización global ni cerrar bloqueos sin evidencia.

## Fase 6: Revisión final transversal

**Objetivo**: Entregar resultados coherentes, trazables y con límites verificables.

- [X] T021 Consolidar orden y dependencias de specs/002-g7-protocol-reference/next-features.md con conclusiones REU y UNC, preservando la prioridad técnica y explicitando incorporaciones condicionadas; revisar que todos los NEXT llegan a CMP/REU y SRC/UNC, sin funcionalidades excluidas ni tareas de código en esta feature.
- [X] T022 Reconciliar referencias SRC/EL/CMP/REU/UNC/NEXT/VAL en los siete documentos de resultados de specs/002-g7-protocol-reference/ y completar cobertura en specs/002-g7-protocol-reference/validation.md; aplicar «VAL cubre FR-001 a FR-014 y SC-001 a SC-006; los resultados son comprobado, parcial, bloqueado o no realizado con motivo», contar siete etapas, cinco análisis y todos los candidatos y resolver IDs huérfanos o enlaces locales rotos.
- [X] T023 Ejecutar la guía specs/002-g7-protocol-reference/quickstart.md y registrar comprobaciones y límites reales en specs/002-g7-protocol-reference/validation.md: revisar apoyo efectivo de enlaces externos, casos negativos, español, privacidad y ausencia de marcadores; aplicar «Ningún registro incluye secretos, códigos reales, identificadores ni lecturas personales. No hay transición del estado documental a «sensor conectado»», sin exponer posibles secretos encontrados.
- [X] T024 Comparar hashes, inventario de archivos y estado Git con T001 y cerrar specs/002-g7-protocol-reference/validation.md con resultado en preparación, revisable, completa documentalmente, parcial o bloqueada según evidencia, revisión de los cinco principios constitucionales y límites físicos; preservar cambios iniciales y declarar cualquier revisión de cobertura no completada, sin ejecutar Gradle ni presentar el MVP como operativo.

## Dependencias y orden de ejecución

```text
T001 → T002 → T003 → T004 → T005
                            ├→ T006 → T007 → T008 → T009 → T010 → T011
                            └→ T017 (inventario inicial independiente)
T011 → T012 → T013 → T014 → T015 → T016
T015 + T017 → T018 → T019 → T020
T016 + T020 → T021 → T022 → T023 → T024
```

Los IDs siguen el orden de lectura por fases; el grafo gobierna la oportunidad opcional de adelantar T017. US1 no depende de US2/US3. US2 necesita el recorrido de US1, pero su revisión no exige terminar US3; sus recomendaciones son preliminares hasta T021. US3 puede comenzar por las fuentes, pero su inventario final necesita los hallazgos de US2. Estas dependencias son explícitas: independencia de validación no significa independencia de todas las fuentes compartidas.

Toda actualización de sources.md, uncertainties.md o validation.md se hace secuencialmente. Los enlaces a resultados aún inexistentes son referencias de trabajo, no evidencia de que estén terminados. No marcar una tarea completa si su resultado exigido está bloqueado; registrar el bloqueo y continuar solo lo independiente.

## Oportunidades de paralelismo por historia

- US1: después de T005, T006 puede ejecutarse junto a T017, pues escriben protocol-reference.md y reuse-assessment.md respectivamente y leen fuentes fijadas.
- US2: después de T011, las tareas de comparison.md son secuenciales; si T017 sigue pendiente, puede avanzarse durante T012–T014, sin modificar fuentes ni registros compartidos. No hay paralelismo seguro entre tareas de US2 que escriben el mismo archivo.
- US3: T017 puede adelantarse durante US1 o la comparación. T018–T020 esperan T015 y son secuenciales por sus referencias y archivos compartidos.

No se marcan [P] tareas que requieren resultados todavía incompletos dentro de la ventana indicada, ni se exige delegación para aprovechar estas oportunidades.

## Estrategia de entrega incremental

1. Preparación y fundamentos: fijar y preservar bases, sin volver a implementar la aplicación existente.
2. MVP documental: US1 (T006–T011), con T001–T005 como prerrequisito. Entregar referencia revisable y declarar lo pendiente; no publicar ni detener automáticamente el resto del encargo.
3. Añadir US2 para saber qué conservar y qué corregir; registrar prioridades técnicas preliminares.
4. Añadir US3 y consolidar decisiones condicionadas; completar la revisión transversal.
5. La feature solo está completa tras aceptar todas las historias y el cierre documental. La ejecución física y las correcciones necesitan features posteriores.

## Trazabilidad

| Requisitos / resultados | Tareas |
| --- | --- |
| FR-001/002 | T001, T003, T005, T012 |
| FR-003/004; SC-001 | T006–T011 |
| FR-005/006; SC-002 | T012–T015 |
| FR-007 | T011, T015, T020, T024 |
| FR-008/009; SC-003 | T017–T020 |
| FR-010; SC-005 (incertidumbres) | T004, T011, T015, T019, T022 |
| FR-011; SC-005 (prioridades) | T016, T021 |
| FR-012/013; SC-006 | T001, T023, T024; restricciones de todas las tareas |
| FR-014; SC-004 | T002, T022, T023 |

Total: 24 tareas completadas documentalmente. US1: 6; US2: 5; US3: 4; preparación/fundamentos: 5; revisión transversal: 4. Dos tareas [P], una oportunidad de trabajo concurrente entre archivos distintos. No hay tareas de cambios de código. Los resultados documentales están en los siete archivos de entrega; no se afirma interoperabilidad física.
