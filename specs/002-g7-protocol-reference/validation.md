# Validación documental y cierre

Fecha: 2026-10-29 (Europe/Madrid). **Resultado: completa documentalmente**. Las 24 tareas de investigación/comparación se completaron. No se acredita interoperabilidad física ni permiso irrestricto de incorporación. El bloqueo de material de firma UNC-04 y las demás incertidumbres siguen vigentes para futuras features.

## Evidencia por requisito y criterio

«Comprobado» significa que el documento satisface el requisito de investigación y sus pendientes están explícitos; no que el protocolo o la aplicación funcionen con un sensor. Las comprobaciones sintéticas y físicas figuran separadas más abajo.

| Registro | Requisito | Resultado | Evidencia y comprobación |
| --- | --- | --- | --- |
| VAL-001 | FR-001 | Comprobado | [sources.md](sources.md): API confirmó commit, archivos y símbolos fijados con huellas y fecha |
| VAL-002 | FR-002 | Comprobado | sources.md: HEAD/rama/estado y 62 hashes; [comparison.md](comparison.md) distingue recorrido, aislado y esqueleto |
| VAL-003 | FR-003 | Comprobado | [protocol-reference.md](protocol-reference.md): 7/7 etapas, 13 EL, ramas de credenciales/certificados/bond |
| VAL-004 | FR-004 | Comprobado | EL-01 a EL-13: mensajes, campos, tiempos, errores y fragmentación observados; límites externos en [UNC-06](uncertainties.md#unc-06) |
| VAL-005 | FR-005 | Comprobado | 14 CMP con clasificación única, fuentes locales/externas, motivo, impacto y prueba pendiente |
| VAL-006 | FR-006 | Comprobado | Hash CMP-06; serialización CMP-05/08; verificación CMP-07; escrituras CMP-04; parser CMP-13: cinco áreas explícitas |
| VAL-007 | FR-007 | Comprobado | Referencia/comparación etiquetan código observado e inferencias; sin nuevos resultados sintéticos o físicos |
| VAL-008 | FR-008 | Comprobado | [reuse-assessment.md](reuse-assessment.md): 6/6 REU con procedencia, licencia/avisos, dependencias y condiciones o incertidumbre |
| VAL-009 | FR-009 | Comprobado | Tres adaptaciones condicionadas, una conservación y dos investigaciones; UNC-04/05 impiden afirmar adopción global |
| VAL-010 | FR-010 | Comprobado | [uncertainties.md](uncertainties.md): 7/7 UNC con asunto, evidencia, consecuencia, decisión, vía/condición y estado |
| VAL-011 | FR-011 | Comprobado | [next-features.md](next-features.md): 4 NEXT ordenados, dependencias acíclicas, conservación y validación requerida hasta primera glucosa |
| VAL-012 | FR-012 | Comprobado | Lectura de privacidad de las siete entregas: sin PIN reales, claves, identificadores, capturas ni glucosa personal; constantes estructurales no son datos personales |
| VAL-013 | FR-013 | Comprobado | 62 hashes sin cambios; inventario protegido estable y diff de app/Gradle vacío; sin código, dependencias, instalación o publicación |
| VAL-014 | FR-014 | Comprobado | Esta matriz cubre FR/SC; enlaces e IDs revisados; no queda cobertura sin inspeccionar por acceso fallido |
| VAL-015 | SC-001 | Comprobado | 7/7 etapas y 13/13 EL con fuente o incertidumbre localizada; no es certeza externa del protocolo |
| VAL-016 | SC-002 | Comprobado | 14/14 CMP clasificados y justificados; 5/5 áreas contrastadas; pendientes de borde declarados |
| VAL-017 | SC-003 | Comprobado | 6/6 REU con recomendación y condiciones o bloqueo; ninguno autorizado por mera similitud |
| VAL-018 | SC-004 | Comprobado | Recorrido manual desde NEXT/REU hacia CMP/EL, SRC y UNC; conclusiones autocontenidas sin necesitar el chat |
| VAL-019 | SC-005 | Comprobado | 7/7 UNC con vía de resolución y 4/4 NEXT con prioridad, dependencias y prueba pendiente |
| VAL-020 | SC-006 | Comprobado | Cero cambios protegidos y cero datos personales en la entrega; ninguna afirmación de éxito físico |

## Comprobaciones realizadas

- Prerrequisitos Spec Kit ejecutados con RequireSpec/RequireTasks/IncludeTasks: feature 002 y documentos de diseño/tareas resueltos correctamente. Rama Git real conservada: 001-existing-pairing-baseline.
- Checklist requirements.md: 16 marcados, cero pendientes; leído sin modificar. No hay otro checklist. No existen hooks before/after_implement en archivo de extensiones porque .specify/extensions.yml no existe.
- Siete archivos de resultados presentes; trece EL, catorce CMP, seis REU, siete UNC y cuatro NEXT con IDs únicos.
- Enlaces y anclas locales revisados automáticamente; conclusiones y referencias externas contrastadas contra archivos descargados de la revisión inmutable. No se considera evidencia el mero estado HTTP: se leyeron símbolos y llamadas para cada área.
- Inspección de licencias por archivo, dependencias, textos GPL fijados y FAQ/licencia primaria GNU/Bouncy Castle. El fallo inicial GNU se resolvió con su versión oficial inglesa; la semántica OpenSSL se contrastó con el header incluido en la revisión, no con una URL inaccesible.
- Búsqueda de marcadores con exclusión del propio ejemplo quickstart: sin coincidencias. Revisión manual adicional de quickstart: sin campos pendientes de plantilla.
- Revisión de privacidad y español: sin incorporar material fijo de firma, bloques de certificados, claves, datos ni registros reales. No se copiaron fuentes externas al repositorio; solo se almacenaron temporalmente para inspección fuera de él.
- Estado Git inicial/final: `?? specs/`; sin diferencias versionadas de app/configuración. Se compararon las huellas T001 de 62 archivos y el inventario protegido, con cero cambios y sin archivos de aplicación añadidos/eliminados. Documentación preexistente 001 preservada.
- Ignores existentes revisados: cubren build/cachés/SDK local/claves/logs/entornos; no se necesitó alterar .gitignore ni añadir tooling ajeno.

## Puntos de control por fase

- T001–T002: bases/huellas iniciales y matriz VAL preparadas.
- T003–T005: commit verificado, registro de incertidumbres y fuentes directas/transitivas inventariados.
- T006–T011 (US1): referencia observada de siete etapas revisable sin hardware.
- T012–T016 (US2): comparación de ambas bases, cinco áreas críticas y propuesta preliminar de prioridades.
- T017–T020 (US3): seis candidatos con condiciones, avisos y recomendaciones; sin licencia global supuesta.
- T021–T024: prioridades consolidadas con condiciones, referencias/cobertura reconciliadas, guía ejecutada y preservación verificada.

## Casos negativos revisados

| Caso | Comprobación | Resultado |
| --- | --- | --- |
| Fuente inaccesible | Dos accesos web fallidos tienen fuentes primarias alternativas recuperadas | No se ocultó falta de acceso; no queda una etapa sin inspeccionar |
| Referencia potencialmente defectuosa | EC_POINT_cmp==1 frente a igualdad=0 y retorno JNI ignorado | CMP-07/UNC-02, no copiado como solución |
| Similitud sin compatibilidad acreditada | Fórmulas/nonce similares con padding distinto y sin vector independiente | CMP-08 pendiente, UNC-03/07 |
| Permiso no acreditado | Material fijo de firma y dependencia binaria incierta | REU-03/06 y UNC-04/05; incorporación bloqueada/condicionada |
| Test local que replica supuesto | Edad y displayOnly en tests del parser, prueba del motor sin aceptación remota | CMP-13/08; no se presentan como prueba del G7 |
| Datos sensibles en fuente externa | Símbolos descritos sin copiar bytes del material de firma ni capturas | Se preserva privacidad de la entrega |

## Comprobación de la constitución

| Principio | Resultado documental |
| --- | --- |
| I. Evolución desde código | Conforme: inspección local y conservación verificada; no se convierte utilidad aislada en capacidad |
| II. Integridad y estados | Conforme: unidades y campos contrastados, pendientes explícitos, clave distinta de aceptación y glucosa |
| III. Privacidad | Conforme: no se incorporan credenciales ni datos; almacenamiento de aplicación intacto |
| IV. Evidencia reproducible | Conforme: revisiones, símbolos, huellas, cobertura y límites; no se atribuye interoperabilidad a pruebas sintéticas |
| V. Sencillez/mantenibilidad | Conforme: español, alcance documental y arquitectura preservada |

No se requieren excepciones ni enmiendas. Las carencias heredadas se registran sin corregirlas fuera del alcance.

## No realizado y límites

Pruebas Android/Gradle: no realizadas en esta feature documental. Vectores criptográficos nuevos: no ejecutados. Instalación ADB, scan real, autenticación remota, primera glucosa, batería y segundo plano en reloj: no realizados. La validación histórica 001 es contexto, no ejecución actual.

El estudio está completo como documentación y sus incertidumbres siguen abiertas o bloqueadas según su naturaleza. Las siguientes features necesitan resolver evidencia criptográfica, permisos/procedencia del material fijo y contrato de lecturas antes de prometer un MVP operativo. No se autoriza mediante este cierre copiar material ni distribuir adaptaciones.
