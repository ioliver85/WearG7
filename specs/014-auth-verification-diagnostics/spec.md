# Especificación: diagnóstico verificable de autenticación G7

**Fecha**: 2026-11-03. **Rama**: main. **Estado**: alcance acordado por instrucción del propietario de investigar y corregir, usando Juggluco si es necesario.

## Escenarios de usuario y pruebas

### US1 — Distinguir fallo local de rechazo remoto (P1)

Como propietario quiero conocer dónde falla la autenticación para corregirla con evidencia.
Prueba independiente: hash sintético incorrecto frente a rechazo explícito remoto.
Aceptación: la comprobación local fallida se identifica como tal y sigue impidiendo aceptación/guardado/lectura. Un rechazo explícito del sensor conserva su motivo remoto. La interfaz no atribuye al sensor una discrepancia comprobada localmente.

### US2 — Correlación sin secretos (P1)

Quiero seguir petición, respuesta y comprobación por intento sin registrar claves, código, token, hash ni paquetes.
Aceptación: logs limitados a eventos cerrados, opcode/longitud/canal y contexto efímero; confirmar orden de petición y recepción. Una respuesta inválida o atrasada nunca omite la verificación. Si dos escrituras legítimas al mismo canal completan, el diagnóstico no anuncia que la segunda se descartó.

### Casos límite

Respuesta inválida, respuesta perteneciente a token/clave anterior, callback duplicado o tardío, callback en operación diferente, fallo de escritura y fallo del sink diagnóstico. El diagnóstico no cambia resultados ni tiempos del protocolo.

## Requisitos

- FR-001: Distinguir evidencia de discrepancia local del token y rechazo remoto explícito, conservando categoría de fallo y política de detención existentes.
- FR-002: Registrar inicio/fin de escritura de petición, metadatos de respuesta y resultado de comprobación sin secretos ni identificadores remotos.
- FR-003: Emitir callback observado para coincidencias procesadas y callback descartado únicamente cuando se rechazan; conservar algoritmo de completado existente.
- FR-004: Mantener operaciones de autenticación, matemáticas, PIN, recepción de primera glucosa y seguimiento 013. Ningún hash incorrecto se acepta.
- FR-005: Contrastar referencia fijada de Juggluco y distinguir similitudes, diferencias y posibles hipótesis de causas demostradas. No copiar código de referencia a producción.

## Criterios de éxito

- SC-001: Pruebas sintéticas distinguen comprobación local fallida de rechazo remoto y no permiten aceptación con token/clave incorrectos.
- SC-002: Dos escrituras correctas repetidas se completan sin falso descarte; callbacks fuera de operación conservan su clasificación y no alteran estado.
- SC-003: Suite completa y compilación pasan; logs de pruebas no contienen código, claves ni paquetes sintéticos usados como centinelas.
- SC-004: Diagnóstico instalado identificable para siguiente intento físico; no declarar autenticación recuperada sin evidencia física de aceptación y lectura.

## Supuestos y evidencia

Dos registros físicos aportados terminan en VERIFYING antes de glucosa. La etiqueta actual se origina también en comprobación local AES. Una APK anterior y pausas 40 ms ya fallaron según 012/validation.md; no repetirlas como solución demostrada. El propietario amplía autorización para investigar/corregir autenticación, sin autorizar omitir validación ni borrar datos/vínculos. Referencia técnica: Juggluco, commit d8233ce3fe18ae57031a670c0c23677426733830. Fuente bajo out/auth-reference, ignorada, no incorporada a la app.
