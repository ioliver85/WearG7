# Checklist de calidad: Referencia verificable del protocolo G7

**Propósito**: Validar la especificación antes de planificar.
**Creada**: 2026-10-29
**Feature**: [spec.md](../spec.md)
**Semántica**: Las marcas acreditan calidad de requisitos, no investigación realizada ni interoperabilidad.

## Calidad del contenido

- [x] No prescribe lenguajes, frameworks, APIs ni estructura de implementación.
- [x] Se centra en el valor y decisiones del propietario y mantenedor.
- [x] Explica propósito y límites para los interesados; los términos técnicos delimitan el estudio.
- [x] Completa todas las secciones obligatorias.

## Integridad de requisitos

- [x] No quedan marcadores de aclaración.
- [x] Los requisitos son comprobables y no ambiguos.
- [x] Los criterios de éxito son medibles.
- [x] Los resultados no dependen de una tecnología de elaboración del estudio.
- [x] Las tres historias tienen escenarios de aceptación.
- [x] Se identifican casos límite.
- [x] El alcance y las exclusiones son explícitos.
- [x] Se identifican dependencias y supuestos.

## Preparación de la feature

- [x] Todos los requisitos tienen criterios de aceptación identificables.
- [x] Las historias cubren referencia, comparación y decisión de reutilización.
- [x] Los criterios cubren los resultados solicitados.
- [x] No se adelanta el plan ni la implementación de correcciones.

## Notas de revisión

- Primera revisión: 16/16 criterios satisfechos.
- Trazabilidad: US1/SC1 cubren FR-001/003/004; US2/SC2/4/5 cubren FR-002/005/006/011; US1 y casos límite/SC1/5 cubren FR-007/010; US3/SC3 cubren FR-008/009; SC6 cubre FR-012/013; SC4 cubre FR-014.
- FR-004 pide documentar UUID, comandos y formatos como objeto del estudio; no fija valores ni prescribe cómo implementar la aplicación.
- FR-009: «esta feature no autoriza copiar ni cambiar la licencia del proyecto». No se adopta una licencia ni se presupone compatibilidad legal.
- FR-007: «Derivar una clave no acredita aceptación remota ni recepción de glucosa». Se distinguen los niveles de evidencia exigidos por la constitución.
- Se admiten incertidumbres justificadas, pero no cerrar como completa una cobertura sin revisar por falta de acceso a fuentes.
- Lista para `$speckit-plan`, sin aclaraciones obligatorias. La investigación se realizará en las tareas posteriores.
