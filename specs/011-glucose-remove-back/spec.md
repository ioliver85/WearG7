# Mantener la pantalla de glucosa tras la lectura
Fecha: 2026-11-03.

## Comportamiento observado
GlucoseScreen muestra «Volver» en Received. La acción llama a edit y descarta
la lectura para regresar al código. Es innecesaria en la pantalla de consulta.

## Requisitos y aceptación
- FR-001: Received no muestra «Volver» ni «Reintentar», incluso si la lectura envejece.
- FR-002: Preparing/Waiting conservan «Cancelar»; TimedOut/Cancelled/Failed
  conservan «Reintentar» (o permisos en ajustes) y «Volver».
- FR-003: conservar valor, antigüedad, avisos y ciclo de vida existentes.

No se añade gestión de sensores ni recepción continua. Comprobación visual en
reloj pendiente, separada de la compilación y las pruebas unitarias.
