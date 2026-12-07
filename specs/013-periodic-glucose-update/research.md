# Investigación: seguimiento posterior

## Evidencia local

Revisión de G7StateMachine.kt, SessionAttempt.kt, FirstGlucoseReceiver.kt, ConnectionPorts.kt, RecoveryCycle.kt, RecoveryPolicy.kt, GlucoseAdmissionPolicy.kt, GlucoseReading.kt, ReadingFreshness.kt, MainViewModel.kt, G7App.kt, GlucoseScreen.kt, MainActivity.kt y configuración Gradle. FirstGlucoseFlowTest espera una solicitud y cierre tras éxito. No se han ejecutado pruebas ni comprobado nuevas lecturas físicas en esta fase.

## 1. Preservar el recorrido inicial

**Decision**: composición externa; mantener intactos máquina inicial, sesión, receptor, autenticación y transporte. Activar tras retorno del job y confirmación de dibujo.
**Rationale**: Received puede publicarse antes de finalizar cleanup y no acredita dibujo. Ambas condiciones evitan solapar sesiones o bloquear la primera presentación.
**Alternatives considered**: prolongar FirstGlucoseReceiver o mantener GATT cambia recepción/cierre inicial; iniciar desde primer estado Received puede preceder a presentación y liberación de reserva; usar servicio retoma el alcance rechazado de 012.

## 2. Fijar sensor sin cambiar el motor

**Decision**: decorador pasivo del scanner, por recorrido, conserva selección única y delega sin cambios; posterior runner exige búsqueda dirigida al endpoint capturado.
**Rationale**: target de G7StateMachine es local y no se exporta. El decorador evita cambiar su API y lógica. ConnectionPorts ofrece search(target, trace) y rechaza adaptadores sin soporte dirigido.
**Alternatives considered**: exportar target desde máquina introduce cambios en archivo protegido; buscar libre en cada ciclo puede elegir otro sensor; persistir endpoint añade ciclo de vida innecesario.

## 3. Reutilizar recepción de una lectura por sesión

**Decision**: sesiones posteriores nuevas con SessionAttempt en modo Recovery, reserva por intento y presupuesto exterior de 120 s.
**Rationale**: SessionAttempt cierra conexión y FirstGlucoseReceiver termina al primer válido; permiten composición sin modificación. El runner no usa G7StateMachine para evitar reintentos anidados.
**Alternatives considered**: mantener conexión no está acreditado por implementación actual; duplicar autenticación/receptor genera dos protocolos a mantener.

## 4. Continuidad y agenda

**Decision**: política externa usa sensorMeasurementSeconds estrictamente creciente y sequence estrictamente creciente, del mismo endpoint. Cadencia desde receivedElapsedMs + 300000 - ageAtReceptionMs; reloj monotónico único.
**Rationale**: GlucoseAdmissionPolicy reinicia previous por sesión, así que no detecta duplicados entre conexiones. La antigüedad recibida permite agenda sin depender de cambios del reloj civil. Igualdad numérica no significa duplicado.
**Alternatives considered**: deduplicar por glucosa pierde mediciones iguales; esperar cinco minutos desde recepción acumula retraso; cambiar política inicial afecta alcance protegido. Reinicio/regresión de secuencia no se interpreta automáticamente como sensor nuevo: detener ante imposibilidad de continuidad dentro de recuperación acotada. No introducir soporte de rollover sin contrato y prueba específica.

## 5. Recuperación y lifecycle

**Decision**: un intento regular, después hasta tres reintentos con límite común de diez minutos. Tras los dos primeros reintentos rápidos, reservar el tercero para la próxima ventana estimada de cinco minutos. Error no recuperable o almacenamiento incierto detiene. Ocultar cancela y volver no reanuda.
**Rationale**: coincide con límites de spec y primitivas existentes, sin modificar comportamiento de conexión inicial ni añadir trabajo de fondo.
**Alternatives considered**: reintentar duplicados indefinidamente es actividad ilimitada; iniciar otra búsqueda manual cambia objetivo; FGS y reinicio automático exceden alcance.

## Resultado

Sin incógnitas de diseño pendientes. La capacidad de adquirir tres ventanas mediante sesiones nuevas requiere validación física durante implementación; no se afirma demostrada por esta investigación local. No se necesitan nuevas versiones de bibliotecas ni decisiones basadas en documentación externa para este diseño por composición.

## 6. Evidencia de aceptación en el reloj — revisión del 2026-11-11

**Decision**: comprobar por separado la cadencia visible y el plazo de cinco segundos de SC-001. Para acreditar el plazo, medir desde la admisión por el coordinador hasta la presentación en la pantalla periódica.
**Rationale**: `GlucoseEvidence` registra hitos del receptor y del dibujo inicial en `GlucoseScreen`. `PeriodicGlucoseScreen` tiene su propia presentación y carece de un hito equivalente de dibujo. El tiempo de la confirmación del receptor precede al filtro de continuidad entre ciclos.
**Alternatives considered**: una observación de pantalla permite comprobar las tres actualizaciones, pero no proporciona el instante de admisión. Usar la recepción del paquete como origen mediría también pasos anteriores al punto de partida de SC-001.
