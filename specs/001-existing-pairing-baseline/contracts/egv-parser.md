# Contrato observado del decodificador EGV aislado

FR-007. Fuente: `app/src/main/java/com/example/wearg7/glucose/G7EgvParser.kt`.
No hay llamadas productivas al parser desde la app; documentarlo no integra lecturas.

Entrada: ByteArray de al menos 19 bytes; primer byte 0x4E. Ambas condiciones se exigen
con `require`; los bytes adicionales se aceptan. receivedAt es Instant y por defecto
usa el reloj local en el momento de llamar al parser.

| Salida | Regla observada |
| --- | --- |
| timestamp | receivedAt menos u16 little endian en offset 10 multiplicado por 60 segundos |
| glucoseMgDl | u16 little endian en offset 12, enmascarado con 0x0FFF |
| algorithmState | byte 14 sin signo |
| trendRate | byte 15 con signo / 10.0; valor 0x7F produce null |
| predictedGlucose | u16 little endian en offset 16 & 0x0FFF; cero produce null |
| displayOnly | bit 0 del byte 18 |

Offsets desde cero. Los demás campos no se interpretan. trendRate no tiene unidad
explicitada en el modelo; no se afirma una unidad adicional por inferencia.
No se comprueban CRC, rangos de glucosa, estado del algoritmo ni cronología de sensor.
No existe umbral de antigüedad en la interfaz porque la lectura no se muestra.

`G7EgvParserTest` prueba payload sintético nominal, tendencia desconocida y displayOnly.
No hay pruebas negativas de longitud/opcode ni evidencia física. `G7BackfillParser.kt`
contiene solo un objeto y una interfaz vacíos: no implementa un contrato de backfill.
