# Plan de reconexión automática del sensor vinculado

## Resumen

El servicio usa el intento periódico existente. Si la alarma gana al anuncio o el servicio restaura sin referencia, el ejecutor puede pedir al conector una sesión para el mismo sensor vinculado. Si Android no confirma el vínculo al elegir la ruta, conserva el escaneo dirigido.

## Contexto técnico

Kotlin, corrutinas y pruebas JUnit existentes. Android resuelve el dispositivo desde su lista de vinculados por coincidencia exacta con el objetivo. Solo esta rama usa `connectGatt(autoConnect = true)`. La espera de enlace queda limitada al menor de 30 segundos y el tiempo restante de la ventana, o del presupuesto inicial si se restaura sin referencia. Un fallo de un intento ya iniciado conserva el calendario de recuperación. Se mantiene la alarma y el anuncio como orígenes del intento.

## Constitución

I. Reutilizar el servicio, el ejecutor, el conector y la sesión. II. Mantener la autenticación y la admisión vigentes. III. Registrar solo el modo de conexión y el plazo. IV. Verificar rutas, terminación y cancelación con dobles. Dejar constancia de la prueba física. V. Mantener la interfaz y la limpieza de recursos existentes.

## Estructura

- `FollowupSessionRunner.kt` habilita la ruta para ventanas sin candidato. `SessionAttempt.kt` ejecuta una sola ruta y conserva la preparación, autenticación y lectura comunes.
- `ConnectionPorts.kt` y `G7GattClient.kt` resuelven el dispositivo vinculado y crean la sesión acotada.
- `GattSession.kt` permite esperar la liberación GATT antes de abandonar el intento, incluso si un callback inició el cierre.
