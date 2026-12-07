# Plan: actualización periódica

Fecha: 2026-11-03 · Rama real: main · [Especificación](spec.md)

## Resumen

Extender el recorrido existente con modo monitor. Cada recepción sigue siendo acotada a 120 s y libera GATT. Tras éxito se espera hasta cinco minutos desde el instante monótono estimado de medición (mínimo 5 s para evitar bucle), se busca exclusivamente el endpoint retenido y se autentica de nuevo. No mantener GATT o recursos activos durante la espera. Cada éxito resetea recuperación; fallos recuperables posteriores abren ciclo de tres intentos/diez minutos.

## Contexto técnico

Kotlin, Compose, coroutines 1.10.2, Android/Wear min 30, target/compile 37. Sin nuevas dependencias ni cambios Gradle. Credenciales con almacenamiento cifrado existente; lecturas y PIN solo en memoria. JUnit y coroutines-test; testDebugUnitTest y assembleDebug. Un sensor/un recorrido/un propietario.

## Constitución: comprobación previa y posterior al diseño

I: inspeccionados recepción, máquina, ViewModel, Activity, servicio, pruebas y Gradle; conservar cambios locales.
II: reutilizar parser, validez y antigüedad; sembrar filtro con lectura anterior, sin renovar duplicados.
III: sin nueva persistencia/transmisión; notificación sin glucosa, PIN ni sensor.
IV: pruebas de regresión multicíclo, duplicados, reconexión y cancelación; validación física separada pendiente.
V: servicio connectedDevice con notificación y detener; cancelar esperas, GATT y reserva al finalizar. Sin actividad automática tras muerte del proceso. Cumple sin excepciones nuevas.

## Estructura y cambios

- protocol/G7StateMachine.kt: modo monitor optativo, endpoint retenido, última lectura y espera entre sesiones; proyección de estado sin ocultar lectura.
- protocol/SessionAttempt.kt y FirstGlucoseReceiver.kt: propagar lectura anterior al filtro.
- glucose/GlucoseAdmissionPolicy.kt: rechazar mediciones iguales/anteriores entre sesiones.
- MainViewModel.kt: estado running, modo background y cancelación explícita conservando lectura.
- service/G7ReceptionOwner.kt: instancia de proceso de MainViewModel fuera de ViewModelStore de Activity.
- service/G7ConnectionService.kt y AndroidManifest.xml: FGS connectedDevice con detener, sin reinicio automático.
- MainActivity.kt: usar propietario común, mantener recepción al salir.
- ui/GlucoseScreen.kt: estado de seguimiento en español.

## Verificación

Mantener modo de una lectura para pruebas existentes y habilitar monitor en propietario de producción. Agregar pruebas usando modo monitor explícito, reloj virtual, dos intervalos, duplicados entre sesiones, corte posterior al éxito, detención durante espera y lifecycle background. Servicio real, suspensión, notificación y legibilidad requieren reloj. No instalar ni publicar sin instrucción adicional.

## Refinamiento de temporización con pantalla apagada

El servicio evita cancelación por Activity, pero delay usa uptime y puede posponer solicitudes durante sueño. NextReadingWakeup usa AlarmManager ELAPSED_REALTIME_WAKEUP con OnAlarmListener en memoria, sin permiso de alarmas exactas ni reinicio de proceso. Una reserva parcial de CPU con timeout de seis minutos protege únicamente cada sesión; se libera en finally antes de espera. No mantener CPU durante los cinco minutos. Doze puede diferir la alarma: validación física pendiente, sin prometer temporización exacta bajo todas las políticas de energía. T012 cubre esta diferencia.

## Plan de corrección de regresión

Conservar el propietario de proceso y alarma de cinco minutos. Eliminar arranque FGS de MainViewModel.startDiscovery: observar transición a Glucose Preparing/Waiting/Received (solo después de autenticar y confirmar guardado). Mantener la ventana de diálogo de vinculación original antes de esa transición. Retirar petición de POST_NOTIFICATIONS del botón conectar y solicitarla tras activación del seguimiento con Activity RESUMED, sin bloquear inicio del servicio. Identificar cada ejecución por contador local y condicionar cancelación de servicio/notificación a ese contador; evita onDestroy de servicio anterior cancelando nuevo intento. No alterar AES/J-PAKE para acomodar una respuesta no verificada.

Pruebas: orden de arranque, error de servicio después de autenticar, generación anterior que intenta cancelar/fallar la nueva, retorno tras ocultar y dos intervalos ya existentes. Build/JVM y lectura real separados. Estas correcciones eliminan interferencias introducidas por 012; no se presentan como prueba de la causa del hash no coincidente sin reproducción física.

T016: ampliar writePacket existente con delay(40) antes de cada fragmento y al terminar paquete, respetando cancelación y presupuesto del intento. Regresión de transporte sin latencia: medir final CryptoData → siguiente Authentication en las tres transiciones mediante G7RoundPacingTest, con margen 35 ms frente a objetivo 40 ms. Ejecutar antes/después, compilar e instalar en reloj autorizado para intento dirigido por propietario. Mantener demás funcionalidades.
