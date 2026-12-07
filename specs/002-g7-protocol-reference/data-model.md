# Modelo documental de evidencia

No es un modelo de persistencia de la aplicación. Todos los registros viven en Markdown y utilizan IDs únicos dentro del estudio.

| Entidad / prefijo | Campos obligatorios | Relaciones |
| --- | --- | --- |
| Fuente / SRC | origen, revisión inmutable, fecha, ruta, símbolo, líneas/localizador, acceso verificado o bloqueo | Sustenta elementos, hallazgos y condiciones |
| Elemento / EL | etapa, propósito, precondición, entrada/salida, orden/rama, mensaje/campo, formato/unidad/tiempo cuando aplique, éxito/error, evidencia, nivel | Fuentes; incertidumbre cuando falta evidencia |
| Hallazgo / CMP | elemento, referencia externa, referencia local o ausencia justificada, clasificación, motivo, impacto, validación pendiente | Elemento, fuentes, incertidumbres |
| Candidato / REU | alcance, origen, licencia y avisos, dependencias, condiciones por uso/incorporación/distribución, recomendación y motivo | Fuentes, hallazgos, bloqueos |
| Incertidumbre / UNC | asunto, evidencia disponible, consecuencia, decisión afectada, vía y condición de resolución, estado | Fuentes y cualquier registro afectado |
| Siguiente alcance / NEXT | objetivo, corrección/capacidad/conservación, prioridad razonada, dependencias, validación requerida | Hallazgos, candidatos e incertidumbres |
| Validación / VAL | requisito/criterio, registros de evidencia, comprobación, resultado y límite | FR, SC y registros anteriores |

## Dominios

- Etapa: descubrimiento, conexión, J-PAKE, autenticación, certificados, bonding o recepción.
- Clasificación: coincidente, diferente, ausente, pendiente de verificar. Es única por hallazgo; dividir elementos compuestos si necesitan clasificaciones distintas.
- Nivel de evidencia: código observado, comprobación sintética, inferencia, prueba física. Para afirmaciones mixtas se separa cada evidencia; no se eleva el nivel por asociación.
- Recomendación: conservar código local, adaptar, incorporar o investigar. No implica autorización de ejecución.
- Incertidumbre: abierta → resuelta con evidencia; puede pasar a bloqueada con causa explícita y volver a abierta cuando haya acceso o información nueva. No se resuelve por caducidad.
- Entrega: en preparación → revisable → completa documentalmente; puede ser parcial o bloqueada. Completa exige cobertura inspeccionada y trazabilidad, no interoperabilidad.

## Invariantes

1. Cada EL tiene fuente o UNC; cada etapa tiene al menos un EL y sus ramas identificadas o inciertas.
2. Cada CMP referencia un EL y ambas bases; la ausencia requiere búsqueda y alcance inspeccionado, no solo falta de un archivo homónimo.
3. Todo REU tiene condiciones respaldadas o UNC que bloquea la decisión concreta.
4. Todo NEXT llega a evidencia o UNC a través de CMP/REU; dependencias sin ciclos y prioridad justificada.
5. Valores desconocidos se marcan con UNC, nunca con valores supuestos. Un campo que no aplica se explica.
6. VAL cubre FR-001 a FR-014 y SC-001 a SC-006; los resultados son comprobado, parcial, bloqueado o no realizado con motivo.
7. Ningún registro incluye secretos, códigos reales, identificadores ni lecturas personales. No hay transición del estado documental a «sensor conectado».
