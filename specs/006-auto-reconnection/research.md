# Investigación: recuperación automática

Fecha: 2026-11-02. Investigación del código local; no se afirma comportamiento del protocolo real por suposiciones. Las decisiones siguientes resuelven el diseño local; la validación de interoperabilidad sigue pendiente.

## R1 — Objetivo y límites de identidad

**Evidencia**: G7Scanner.scanResults construye SensorCandidate con device.address y filtra AdvertisingService. CandidateSelection agrupa por key; hoy findSensor busca cualquier candidato. G7GattClient utiliza ese handle y entrega candidate.key como deviceAddress de la sesión. Nombre, PIN y RSSI no identifican un sensor de forma única.

**Decisión**: fijar key/dirección solo durante el recorrido, exigir nueva observación de la misma dirección al recuperar y autenticar de nuevo. No inferir identidad si cambia dirección; si no aparece, consumir intento como ausencia. Otro candidato nunca sustituye al objetivo.

**Motivo**: continuidad conservadora con la identidad que el código ya ofrece, sin introducir identificadores remotos o persistencia. No demuestra identidad física criptográfica única ni soporta rotación de dirección.

**Alternativas**: elegir único candidato cercano, nombre o código: rechazado por mezcla de sensores. Resolver dirección rotatoria: no existe soporte/evidencia en esta base. Si el sensor real necesita esa ruta, revisar contrato antes de habilitarla.

## R2 — Autenticación de cada sesión

**Evidencia**: G7PairingEngine.authenticate siempre invoca exchange (J-PAKE), luego authenticateKey privado para reto AES y aceptación/bonding. G7StateMachine cierra AuthenticatedSessionResult. AuthenticationProcessProvider recupera y limpia la copia de clave; CredentialWriter no expone lectura. CredentialStore.load corresponde al almacenamiento legado, no a la publicación actual.

**Decisión**: repetir el recorrido completo vigente con el código temporal original y material fresco; nueva aceptación remota y nuevo recibo de publicación por sesión. No reutilizar el terminal Succeeded de otra sesión ni cargar una clave histórica como autorización.

**Motivo**: evita crear un protocolo de reanudación sin evidencia y respeta FR-007, que permite pero no exige reutilizar claves. Repetir J-PAKE con sensor ya vinculado sigue sin demostración física; debe ensayarse explícitamente.

**Alternativas**: conservar clave en una lease y añadir nueva entrada hacia authenticateKey: más superficie sensible y ruta no contratada; descartada en este incremento. Usar HistoricalConfirmed como éxito: inválido. Si J-PAKE repetido es rechazado, terminar con intervención y revisar el diseño, sin fallback automático.

## R3 — Propiedad y publicación incierta

**Evidencia**: AuthenticationProcessProvider reserva por acquire/release. CredentialPublicationCoordinator permite que el trabajador final sobreviva al llamador; AuthenticationAttempt.cancel/fail produce StoragePending si la publicación comenzó. No es lícito prometer detener esa E/S.

**Decisión**: reserva única del recorrido; sesiones hijas secuenciales. Si corte/cancelación deja publicación incierta, terminar ciclo y mantener bloqueo de almacenamiento. Confirmación tardía solo histórica, sin reanudar recepción ni reintentar automáticamente.

**Alternativas**: liberar y volver a adquirir entre pausas permite otro propietario; ignorar incertidumbre viola garantías anteriores. No se modifican backends ni formatos.

## R4 — Tiempo y clasificación

**Evidencia**: ConnectionTimeouts define scan 12 s, connect 15 s, servicios 10 s, operación 5 s, inicial 60 s y autenticación 120 s. Primera lectura tiene 120 s. ConnectionFailure combina fase/categoría, pero Recovery.Retry no distingue errores transitorios.

**Decisión**: política pura con allowlist por fase/categoría; reloj monotónico inyectable y presupuesto global absoluto. Fallo desconocido detiene. Timeout de autenticación, servicios, preparación, guardado o protocolo no se reintenta por parecer temporal.

**Alternativas**: reintentar todo Retry o reiniciar plazos por corte excede alcance y puede crear bucles. El watchdog global complementa, no sustituye, presupuestos de operación.

## R5 — Lifecycle y presentación

**Evidencia**: MainActivity.onStop llama stop; MainViewModel.refresh cancela ante requisitos inválidos; G7StateMachine cancela hoy el Job de sesión y cierra todo en finally. G7App enruta Glucose a GlucoseScreen. FirstGlucoseRecoveryTest comprueba fallos y tardíos, no recuperación automática.

**Decisión**: padre de recorrido separado del hijo de sesión; terminal único protegido por generación/tiempo, también durante pausas. Estado de recuperación propio y tick visual sin efectos de conexión. Cierre tras lectura no inicia ciclo. Descartar candidatos de glucosa al cambiar de sesión.

**Alternativas**: bucle en la pantalla, servicio foreground o scheduler persistente: innecesarios y fuera del alcance.

## Resultado de investigación

Sin incógnitas de diseño local pendientes. Límites explícitos: selección por dirección estable observada y autenticación completa repetida; no equivalen a interoperabilidad acreditada. Los gates físicos de autenticación y glucosa anteriores siguen pendientes según specs/005-first-glucose/validation.md. Un ensayo incompatible obliga a revisar el perfil, no a suavizar aceptación.
