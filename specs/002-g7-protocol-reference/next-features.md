# Siguientes alcances candidatos hasta primera glucosa

Propuesta consolidada tras REU-01 a REU-06; el orden técnico no elimina condiciones ni bloqueos de reutilización. No son tareas de implementación de esta feature ni una autorización para modificar la aplicación.

## NEXT-01

- Objetivo: conexión inicial utilizable y con terminación garantizada.
- Tipo/prioridad: corrección, P1; prerrequisito práctico para observar autenticación sin bloqueos.
- Evidencia: [CMP-01](comparison.md#cmp-01), [CMP-03](comparison.md#cmp-03), [CMP-04](comparison.md#cmp-04--tipos-de-escritura-y-suscripción), [CMP-14](comparison.md#cmp-14); [REU-01](reuse-assessment.md#reu-01).
- Conservar: separación scanner/GATT/estado y UUID contrastados. Revisar entrada de PIN/permisos, identidad candidata, límites de operaciones, cancelación y recursos. No trasladar el conjunto multisensor de Juggluco.
- Dependencias: ninguna feature técnica anterior; fuentes fijadas del estudio. Adaptaciones de código externo quedan sujetas a UNC-05.
- Validación requerida: escenarios sintéticos de errores/desconexión y prueba en reloj de entrada/permisos/scan/GATT; [UNC-01](uncertainties.md#unc-01).

## NEXT-02

- Objetivo: J-PAKE compatible y autenticación aceptada por el sensor, con bonding cuando corresponda.
- Tipo/prioridad: corrección y capacidad, P1; no se puede acreditar recepción autenticada sin este paso.
- Evidencia: [CMP-05](comparison.md#cmp-05--serialización-criptográfica), [CMP-06](comparison.md#cmp-06--prefijos-del-hash), [CMP-07](comparison.md#cmp-07--verificación-de-pruebas-recibidas), [CMP-08](comparison.md#cmp-08), [CMP-09](comparison.md#cmp-09), [CMP-10](comparison.md#cmp-10), [CMP-11](comparison.md#cmp-11); [REU-02](reuse-assessment.md#reu-02), [REU-03](reuse-assessment.md#reu-03).
- Conservar: utilidades matemáticas, AES y codec solo tras validar sus contratos; no copiar errores de verificador, padding o material fijo.
- Dependencias: NEXT-01 para integración. Resolver [UNC-02](uncertainties.md#unc-02), [UNC-03](uncertainties.md#unc-03), [UNC-07](uncertainties.md#unc-07) antes de dar compatibilidad criptográfica por establecida. La rama de certificados necesita resolver [UNC-04](uncertainties.md#unc-04); no se puede prometer completar el recorrido mientras siga bloqueada su vía de implementación. UNC-05 condiciona incorporar/adaptar código externo.
- Validación requerida: vectores independientes, proof alterado/código incorrecto, respuesta AES inválida, mensajes truncados, límites y confirmación remota real (UNC-01), sin anunciar éxito por clave local. Puede dividirse en features de J-PAKE y aceptación remota para pruebas separadas.

## NEXT-03

- Objetivo: canal de control y primera glucosa validada.
- Tipo/prioridad: capacidad y corrección, P1; cumple el propósito central de recepción.
- Evidencia: [CMP-12](comparison.md#cmp-12), [CMP-13](comparison.md#cmp-13--parser-de-glucosa-y-validación); [REU-04](reuse-assessment.md#reu-04).
- Conservar: modelo de lectura y separación del parser. Corregir edad y campos solo tras fijar contrato; añadir validaciones de entradas y estados, sin predicciones visibles ni histórico.
- Dependencias: NEXT-02 para recorrido real; [UNC-06](uncertainties.md#unc-06) para formato y rechazos; UNC-05 para adaptación externa.
- Validación requerida: tramas sintéticas válidas/inválidas independientes, unidades/marcas temporales correctas, canal control y primera lectura del sensor con evidencia física (UNC-01).

## NEXT-04

- Objetivo: presentar esa primera lectura con tendencia, antigüedad y estado comprensibles.
- Tipo/prioridad: capacidad, P1 tras recepción; sin presentación no se completa el flujo del MVP.
- Evidencia: [CMP-14](comparison.md#cmp-14), [CMP-13](comparison.md#cmp-13--parser-de-glucosa-y-validación); [REU-05](reuse-assessment.md#reu-05).
- Conservar: Compose/ViewModel/StateFlow y separación de pantalla. Definir ausencia, calentamiento, error y lectura antigua antes de implementar UI.
- Dependencias: NEXT-03 y política de antigüedad de UNC-06. Revisión física de legibilidad e interacción (UNC-01).
- Validación requerida: estados sin datos/con lectura/antiguos y visualización real con unidades y minutos, sin valores de ejemplo presentados como recibidos.

## Después de la primera glucosa

Servicio/segundo plano, reconexión limitada y olvidar sensor siguen pendientes para el MVP completo, según CMP-03/14 y REU-05, pero no se desarrollan ni se especifican exhaustivamente aquí. No se ha convertido backfill, nube, alarmas ni material de firma en funcionalidades nuevas.

## Consolidación de condiciones

T021: NEXT-01 → NEXT-02 → NEXT-03 → NEXT-04 no contiene ciclos. REU-05 favorece conservar arquitectura; REU-06 no se incorpora. Las adaptaciones REU-01/02/04 quedan sujetas a UNC-05. REU-03 bloquea la incorporación literal de firma/certificados por UNC-04: completar el estudio no resuelve ese permiso ni garantiza finalizar autenticación con esta única fuente. Todos los NEXT requieren comprobaciones independientes y físicas posteriores.
