# Contrato candidato criptográfico — NEXT-02

Perfil elegido para implementación y contraste, no especificación oficial del fabricante ni compatibilidad física acreditada. Fuentes R1–R4 de [research.md](../research.md). Gate: ejecutar fixtures independientes antes de integrar el perfil en el motor; no añadir fallback que acepte ambas codificaciones.

## Dominio y representación

- Curva P-256/prime256v1 y orden n de la dependencia actual, sin constantes privadas nuevas.
- Paquete de ronda: exactamente 160 bytes. Offsets 0..31 X, 32..63 Y del punto público; 64..95 X y 96..127 Y del compromiso de prueba; 128..159 respuesta escalar r.
- Cada campo: unsigned big endian de 32 bytes con padding a la izquierda. No retirar ceros iniciales ni agregar byte de signo.
- Puntos recibidos: coordenadas en campo, punto sobre curva, no infinito, pertenencia al subgrupo; validar antes de operaciones. Puntos base y punto compartido derivados tampoco pueden ser infinitos.
- Respuesta r en [0,n-1]; 0 es admisible si satisface la prueba. No aplicar mod(n) para aceptar n o valores fuera de dominio.
- Secretos y nonces: muestras uniformes independientes en [1,n-1] mediante rechazo, nunca constantes. Inyección determinista solo desde pruebas.
- Código: cuatro caracteres ASCII 0..9, sin normalización numérica; entero positivo big endian de sus cuatro bytes ASCII. Conservar ceros iniciales. La utilidad PinCodec se alinea con la validación ASCII ya aplicada por UI.

## Hash y prueba

Identidad local ASCII client; remota ASCII server. No tomar identidad del contenido libre de un paquete ni permitir intercambio de roles.

Para base B, compromiso V y público A:

```text
encodePoint(P) = 04 || X32 || Y32
item(bytes) = uint32BE(length(bytes)) || bytes
c = positiveInteger(SHA256(item(B) || item(V) || item(A) || item(partyId))) mod n
r = (v - secret*c) mod n
valid = [r]B + [c]A == V
```

En la expresión del hash los puntos se sustituyen por encodePoint; cada uno ocupa 65 bytes. La longitud del identificador también tiene cuatro bytes. La comparación es igualdad de puntos normalizados, no desigualdad ni condición nativa heredada.

## Bases y clave compartida

Denotar L1/L2 públicos locales, S1/S2 públicos remotos, x2 segundo secreto local y s secreto del código:

- R1/R2 recibidas: base generadora G, identidad server.
- R3 recibida: base S1 + L1 + L2, identidad server.
- R3 local: base L1 + S1 + S2; público = [x2*s mod n]base; prueba con identidad client y nonce nuevo.
- Punto compartido K = [x2](S3 - [x2*s mod n]S2).
- Clave candidata = primeros 16 bytes de SHA256(X(K)32), conservando ceros iniciales.
- Verificar S1 y S2 antes de formar bases; verificar S3 con su base antes de derivar K o responder R3.

Conservar funciones existentes donde coincidan; separar parseo crudo de ValidatedRound para impedir usar valores no verificados. El test actual de tres paquetes no es una transcripción válida independiente: debe sustituirse por un extremo sintético que corresponda realmente a la sesión cliente.

## Matriz independiente mínima

| Caso | Resultado esperado |
| --- | --- |
| Transcripción válida independiente de tres rondas | Cada prueba válida y misma clave esperada en ambos extremos. |
| Coordenada con primer byte cero, r con ceros y X(K) con cero inicial | Mismos bytes/hash/clave que fixture; sin serialización mínima ni desplazamiento. |
| Bits altos activos, sin byte de signo | Longitud fija y entero positivo. |
| Mutar público, compromiso, r, partyId y base de cada ronda | Rechazo antes de usar valores; cero resultado confirmado. |
| r=0 en dominio y ecuación con desafío controlado; r=n/n+1/máximo de256bits inválidos | Aceptar cero en dominio y verificar la ecuación; no presentar el desafío controlado como transcripción SHA-256. Rechazar fuera de dominio sin normalizar. |
| Punto fuera de curva, infinito/degeneración de base | Error de prueba/dominio; no excepción genérica sin fase. |
| 159/160/161 bytes, fragmentos vacíos y exceso al ensamblar | Solo 160 exactos aceptables; rechazo acotado del resto. |
| RNG entrega 0, n, n+1 y después valores válidos | Se descartan las muestras inválidas; ronda3 solicita nuevas muestras. |
| Prefijo de un byte o X mínima, usando mismos datos sintéticos | Discrepancia detectada frente al perfil de referencia. |

Fixtures generados por cálculo independiente de producción y con esperados fijos; registrar procedimiento y revisión, sin llamar a G7JPake/ZeroKnowledgeProof/P256 para calcular el oráculo. Contrastar además con R3 cuando sea viable sin incorporar su código. Los fixtures no se han generado ni ejecutado durante el plan.
