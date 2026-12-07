# Incertidumbres y decisiones afectadas

Consulta: 2026-10-29. Ninguna fila afirma validación física. Los campos técnicos documentados reflejan código observado; los impactos son inferencias explícitas. Los enlaces llevan a fuentes fijadas en [sources.md](sources.md).

## UNC-01

- Asunto: interoperabilidad con Pixel Watch 3 LTE/Wear OS 6 y G7 europeo.
- Evidencia: SRC-01 a SRC-10 y SRC-L01 a SRC-L09; no se usó hardware.
- Consecuencia/decisión: no declarar autenticación ni glucosa real; condiciona aceptación final de NEXT-01 a NEXT-04.
- Vía/condición: prueba posterior con versiones de reloj, sistema y sensor registradas, fases, respuesta remota y primera lectura, sin publicar datos personales.
- Estado: abierta. La ausencia de prueba física no impide cerrar este estudio documental.

## UNC-02

- Asunto: validación de pruebas recibidas en Juggluco aparentemente invertida y no impuesta por Java.
- Evidencia: SRC-02 validateZeroKnowledgeProof compara con 1; SRC-11 documenta que igualdad devuelve 0; SRC-01 getcert ignora el booleano dexPutPubKey, SRC-03 decide guardado de clave según ese resultado.
- Consecuencia/decisión: no copiar el verificador ni la gestión de su resultado; bloquea adopción literal en NEXT-02.
- Vía/condición: vectores independientes válidos/alterados, comparación de puntos y prueba negativa del flujo completo antes de corregir WearG7.
- Estado: abierta. La contradicción del código está comprobada por inspección; su efecto exacto con un sensor no está ensayado.

## UNC-03

- Asunto: serialización mínima nativa frente a ancho fijo local.
- Evidencia: SRC-02 tobytes/byteify/mkSharedKey usan BN_bn2bin, SRC-L05 fija 32 bytes; curvas/puntos nominales coinciden.
- Consecuencia/decisión: no afirmar equivalencia en coordenadas/escalares con ceros iniciales; condiciona NEXT-02.
- Vía/condición: definir con otra referencia verificable o vectores de borde la codificación requerida y probar ceros iniciales sin usar datos personales.
- Estado: abierta; no se han ejecutado vectores nuevos.

## UNC-04

- Asunto: procedencia, derecho de reutilización y necesidad del material fijo de firma y certificados.
- Evidencia: SRC-01 contiene certificados, SRC-02 mkkeyC/getchallenge emplea material de firma fijo; se identifican símbolos sin reproducir bytes ni valores de claves.
- Consecuencia/decisión: la licencia del programa no basta como prueba de procedencia o permiso sobre todo material incorporado; REU-03 y su adopción literal quedan bloqueados.
- Vía/condición: aclarar origen, permisos y alternativa técnica verificable; comprobar qué exige la variante del sensor antes de incorporar cualquier material. No contactar a terceros ni copiarlo en esta feature.
- Estado: bloqueada para incorporación; estudio de existencia y dependencia completado.

## UNC-05

- Asunto: elección de licencia de una futura obra combinada y dependencias exactas.
- Evidencia: SRC-12 y cabeceras GPL-3.0-or-later; SRC-11/21 muestran cabeceras OpenSSL con licencia propia; SRC-10 carga biblioteca dinámica y no acredita binario efectivo; SRC-17 es información general de Bouncy Castle, no licencia comprobada del artefacto exacto; SRC-L10 no contiene decisión de licencia raíz.
- Consecuencia/decisión: no afirmar compatibilidad global ni distribuir adaptaciones sin resolver condiciones. No adoptar el cargador nativo; conservar arquitectura actual como opción preferida.
- Vía/condición: decisión explícita sobre futura incorporación/distribución, inventario de artefactos exactos y avisos/licencias; revisar compatibilidad y obligaciones con sus textos primarios. No se asume automáticamente la excepción de bibliotecas del sistema.
- Estado: abierta; bloquea una conclusión global de distribución, no la documentación ni la conservación de código local.

## UNC-06

- Asunto: contrato externo definitivo de tramas, estados y validez.
- Evidencia: SRC-03 usa campos empaquetados, edad en segundos y filtros de rango/calentamiento; SRC-L07 difiere. El recorrido inspeccionado no demuestra un CRC EGV adicional ni significado normativo de todos los estados/indicadores. SRC-01 concatena fragmentos sin defensa previa de todos los tamaños.
- Consecuencia/decisión: no inventar CRC/comandos ni tratar checks incompletos como validez clínica; condiciona NEXT-03.
- Vía/condición: otra fuente primaria verificable, vectores sintéticos independientes válidos/inválidos y prueba física posterior. Definir rechazos, estado no utilizable y antigüedad en la feature de recepción.
- Estado: abierta.

## UNC-07

- Asunto: nonce fijo de tercera ronda y aleatoriedad de referencia.
- Evidencia: SRC-02 makeRound3Cert comparte constante con SRC-L05; queda localizado el posible origen, sin prueba histórica de copia ni justificación de seguridad.
- Consecuencia/decisión: similitud no acredita necesidad del nonce fijo; no perpetuarlo automáticamente en NEXT-02.
- Vía/condición: contrastar el esquema con otra implementación y justificación criptográfica verificable, además de vectores independientes.
- Estado: abierta.

## Acceso y contradicciones resueltas durante el estudio

La API/raw de GitHub permitió leer todas las fuentes seleccionadas. La primera URL GNU sin .en dio timeout y fue sustituida por la FAQ oficial accesible (SRC-16). Una URL de documentación OpenSSL no era accesible; el contrato de comparación está en la cabecera del mismo commit (SRC-11), por lo que no queda cobertura sin inspeccionar por ese acceso. No se exige que la referencia esté libre de defectos para documentarla.
