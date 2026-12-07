# Contrato de sesión y UI

## Propiedad y handoff

1. G7StateMachine conserva propiedad de SessionConnection y reserva CredentialWriter desde acquire hasta cerrar GATT en finally. release solo después del cierre, también tras cancelar, overflow o error.
2. Un SessionNotificationRouter inicia su único collect antes de prepareAuthentication y permanece hasta cierre. AuthenticationInbox consume el puerto lógico de autenticación, no vuelve a suscribirse al Flow bruto. Preservar orden local y las pruebas de fronteras 04/05 existentes.
3. Rutas: autenticación estricta durante su fase; transición de publicación con política explícita de cuarentena/descarte de mensajes sin abrir lectura; control admitido solo tras handoff. No guardar notificaciones preexistentes para convertirlas luego en primera lectura. Overflow termina sesión en todas las fases. Notificaciones inesperadas de auth mantienen su política estricta; no se convierten en control.
4. Tras publish, verificar Succeeded, coroutine activa, generación actual y ausencia de cancelación/error bajo exclusión de transición. StoragePending y resolución histórica nunca abren recepción.
5. Cancelar watchdog auth y retirar presupuesto AuthenticationAttempt de GattSession; instalar FirstGlucoseAttempt con reloj monotónico. No llamar remainingMs de un AuthenticationAttempt terminado. El handoff no reinicia ni modifica los plazos previos.
6. Mantener disconnectWatcher hasta terminar recepción. Nuevas etapas PreparingGlucose/ReceivingGlucose con errores propios; catches consultan primero fase/terminal de lectura, evitando la rama actual que convierte cancelación tras Succeeded en Authenticated.
7. Preparar control (capacidad, CCCD y escritura) bajo deadline global de recepción. Cada operación GATT usa min(5000, restante). No aplicar timeout de recepción de 20 s de autenticación a la espera de glucosa de 120 s.
8. Un terminal atómico gana; timestamps de callback y comprobación monotónica de deadline impiden éxito al límite o tras cancelación. Cerrar sesión y detener router/watchdogs una vez. Recibido el resultado, UI no depende de disconnected producido por cierre local.

## Presentación

- Integrar GlucoseScreen en G7App con un modelo puro derivado del estado; no interpretar bytes en Compose.
- Espera: «Esperando lectura», salida «Cancelar». Estado del sensor sin lectura mediante mensaje respaldado o «Estado del sensor no interpretable»; sin valor ficticio.
- Mostrar glucosa en mg/dL, «Hace N min» y «Tendencia no disponible» en la primera lectura de la sesión, según la [especificación de tendencia](../../017-tendencia-cinco-minutos/spec.md).
- Desactualizada: aviso textual además del valor, sin depender solo del color. La espera puede seguir con candidato antiguo; el éxito requiere uno actual.
- Terminal sin lectura actual: explicación y «Reintentar»/«Volver» según causa. Reintentar recorre conexión/autenticación existente, sin bucle automático.
- Resultado exitoso: indicar «Recepción finalizada» para no aparentar monitorización continua; presentar en<=1s desde el último de recepción completa y confirmación exitosa de solicitud, ambos anteriores al deadline; actualizar edad desde recepción original con tick de hasta 1 s mientras esté visible. Volver descarta dato.
- Error de recepción no cambia el éxito de guardado ni reutiliza credenciales de una manera nueva. Mantener reglas de admisión de almacenamiento, pero StorageStatus.Active no oculta el botón Cancelar durante lectura.
- MainActivity.onStop/MainViewModel.stop/onCleared terminan recepción; sin servicio ni Job de recepción propiedad del proceso. El worker de publicación de NEXT-02 conserva su comportamiento independiente.
- Controles >=48 dp y contenido desplazable en 192/227 dp redondos; revisar escala de fuente de sistema y todas las fases.

## Pruebas contractuales de integración

Callback síncrono tras solicitud; notificaciones durante publicación; cero huecos/suscriptores duplicados; consumidor lento/overflow; presupuesto auth ya Succeeded; CCCD fallido; escritura fallida; cancelación durante preparación y al recibir; desconexión tras éxito local; storage incierto con éxito histórico tardío; dos ViewModels; stop/recreación; diez ciclos con contadores de cierre y reserva.
