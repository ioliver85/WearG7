# Modelo de datos y estados

## Política de intento (efímera)

- Modo: ManualInitial o Recovery, elegido por G7StateMachine según presencia de ciclo.
- manualScanMs: 600000 ms; scanMs: 12000 ms; initialMs: 60000 ms. Duraciones positivas e inyectables para pruebas, sin modificación de los demás límites.
- No almacenar el modo ni los plazos en disco.

## Búsqueda inicial (efímera)

- Origen monotónico al entrar en búsqueda después de requisitos y reserva.
- Vencimiento = origen + manualScanMs; no cambia con anuncios, pulsaciones ni hora civil.
- Resultado: pendiente, candidato aceptado, no encontrado, cancelado o error. Solo una resolución terminal.
- Candidato: SensorCandidate existente, clave y handle temporales; sin PIN, RSSI ni nombre como prueba de identidad. No registrar ni persistir sus atributos.
- Antes de aceptar: comprobar vigencia del recorrido, cancelación y tiempo estrictamente anterior al vencimiento. Los callbacks se admiten durante la operación activa; no se rescatan eventos tardíos por una hora previa de emisión.
- Aceptar un candidato cierra el plazo y desarma su timeout antes de la limpieza. La aceptación a 599,9 s conserva validez aunque la limpieza termine después de 600 s; antes de conectar se comprueban cancelación y vigencia del recorrido sin reevaluar el plazo cerrado.
- La limpieza de fuente finaliza antes de continuar o admitir otro recorrido. Un error de fuente no se convierte en ausencia de sensor.

## Presupuesto previo a autenticación

ManualInitial: se crea después del hallazgo, antes de conectar. Recovery: conserva origen previo a búsqueda. En ambos, initialMs y el arbitraje de InitialDeadline entre authenticate/expire siguen vigentes cuando se arma. Un fallo antes de armar el deadline manual todavía debe fijar InitialOutcome.Failed; cancelación fija Cancelled. AuthenticationStarted solo se fija al alcanzar el hito vigente.

## Transiciones

```text
Requisitos y reserva -> Buscando
Buscando -> Conectando: candidato aceptado antes de 600 s
Buscando -> Error(NotFound): agotamiento
Buscando -> Error(causa): pérdida de requisitos o fallo
Buscando -> Idle: cancelación/stop conforme al flujo vigente
Conectando -> Servicios -> Preparación -> Autenticación: contratos existentes
```

No se introduce un estado de autenticación satisfactoria por hallar un candidato. La ausencia inicial no inicia recuperación automática. Si ocurre desconexión después del hallazgo, el objetivo ya fijado y RecoveryCycle mantienen su funcionamiento existente.

## Invariantes

Un propietario y una reserva por recorrido; cero búsquedas paralelas; cierre del scanner al salir; nada tardío modifica otra generación; cero persistencia nueva. RecoveryTarget y RecoveryCycle conservan campos y reglas actuales.
