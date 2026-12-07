# Conservar lectura al minimizar
Fecha: 2026-11-03. Estado: especificada.

## Contexto observado
El usuario confirma vinculación y recepción en reloj. Al minimizar y volver pide el código. onHostStopped llama a stop, que descarta lectura y transforma Received en Idle. Validación física de corrección pendiente.

## Escenarios de usuario y casos límite
US1 (P1): después de una lectura, tres ciclos de minimizar/volver a la misma instancia conservan glucosa sin introducir código. Antigüedad continúa aumentando.
US2 (P1): minimizar durante espera cancela recepción y libera conexión, respetando excepción temporal del diálogo del sistema. Salir o editar explícitamente conserva descarte.
Casos límite: minimizar durante limpieza posterior a lectura, lectura antigua y ausencia de lectura; no inventar valores ni reiniciar fecha de recepción.

## Requisitos
- FR-001: conservar lectura al minimizar y volver a la misma instancia.
- FR-002: conservar referencia temporal y avisos de antigüedad existentes.
- FR-003: mantener cancelación y limpieza al ocultarse y excepción del diálogo.
- FR-004: mantener descarte al salir explícitamente o editar, sin nueva persistencia.

## Entidades
Lectura validada existente con valor y referencia temporal originales.

## Criterios de éxito
- SC-001: tres ciclos de minimizar/volver conservan lectura sin pedir código.
- SC-002: al superar umbral existente se muestra aviso de desactualización.
- SC-003: ocultar durante espera cierra una conexión sin iniciar otra automáticamente.

## Supuestos y alcance
Retorno a la misma instancia después de lectura. Recuperación tras muerte de proceso o cierre completo y recepción continua en segundo plano fuera de esta corrección. Sin datos nuevos almacenados ni registros personales.
