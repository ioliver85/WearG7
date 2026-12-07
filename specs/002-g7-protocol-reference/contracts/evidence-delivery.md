# Contrato de entrega de evidencia

Interfaz documental entre quien elabora el estudio y quien lo revisa. No crea una API ni cambia el contrato BLE. Registros e invariantes en [data-model.md](../data-model.md).

## Archivos de resultados a producir durante la implementación documental

| Archivo | Contenido mínimo | Consumidor |
| --- | --- | --- |
| sources.md | SRC, revisión externa y local, estado inicial, diferencias y evidencia de acceso | Todas las historias |
| protocol-reference.md | EL por siete etapas, orden/rama, UUID, comandos, formatos, fragmentación, unidades/tiempos, entradas inválidas, éxito/error y SRC/UNC | US1 |
| comparison.md | CMP por elemento y secciones explícitas para hash, serialización, verificación, escrituras y parser | US2 |
| reuse-assessment.md | REU por candidato, fuentes de licencia/avisos/dependencias y condiciones diferenciadas | US3 |
| uncertainties.md | UNC con consecuencias, decisiones afectadas y resolución | Todas las historias |
| next-features.md | NEXT ordenados hasta primera glucosa, dependencias y criterios futuros | Propietario/mantenedor |
| validation.md | VAL para FR/SC, cobertura numérica, enlaces, privacidad, preservación y estado de entrega | Revisor |

Estos archivos son entregas futuras, no artefactos que este plan afirme ya completados.

## Formato y reglas de referencias

- Markdown UTF-8, texto español e IDs estables como encabezados para enlaces entre documentos.
- Fuente externa: URL de archivo en commit completo más símbolo y líneas. Fuente local: ruta relativa al repositorio, revisión y símbolo; hash adicional si difiere de HEAD.
- Cada conclusión compara observaciones concretas. Una declaración de ausencia indica dónde y qué llamadas se inspeccionaron.
- Recomendaciones de reutilización se condicionan a fuentes y condiciones. No se insertan bloques de código ajeno, claves privadas, capturas personales o datos de sensor.
- Si no puede confirmarse un dato, se enlaza UNC; no se rellena por similitud ni se inventan comandos.

## Aceptación de la entrega

Debe poder seguirse FR/SC → VAL → EL/CMP/REU/NEXT → SRC o UNC. Se comprueban las siete etapas y las cinco discrepancias, todos los candidatos y la ausencia de referencias huérfanas. Todo enlace local debe existir y todo enlace externo que soporte una conclusión debe haberse consultado en la revisión fijada o figurar como bloqueo.

Completa documentalmente: cobertura inspeccionada, revisión terminada y condiciones/pendientes explícitos. Parcial/bloqueada: faltan fuentes o revisión de cobertura; no se presenta como éxito. La interoperabilidad física sigue separada en todos los casos.
