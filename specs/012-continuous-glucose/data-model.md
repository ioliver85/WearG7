# Modelo de datos

Se reutiliza ValidatedReading sin cambios de esquema: generación, mg/dL, tendencia opcional, tiempos civil/monótono, edad recibida, sensorSeconds y secuencia. Última lectura y endpoint viven durante recorrido monitor; no se serializan. GlucoseAdmissionPolicy recibe lectura previa para comparar medición/secuencia entre sesiones del mismo sensor.

Transiciones: iniciar → búsqueda/autenticación/recepción → lectura → espera → búsqueda dirigida. Fallo recuperable → recuperación acotada → lectura/espera o terminal. Cancelación → terminal conservando lectura; descarte explícito → Idle. isRunning permanece true en espera/recuperación y false tras cleanup. Muerte del proceso pierde lectura y PIN; no reinicia.
