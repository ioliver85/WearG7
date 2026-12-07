# Contrato de sesiones y recuperación

## Entrada y propiedad

startDiscovery sigue siendo acción manual de un recorrido completo. Un único guard y reserva abarcan intento inicial, pausas e intentos automáticos. Cada sesión interna tiene generación, router, GATT y presupuestos propios. Devolver un resultado exige cerrar todos sus receptores y GATT; no libera la reserva del recorrido.

El puerto de búsqueda dirigida recibirá RecoveryTarget explícito y devolverá Found del mismo extremo, NotFound, Ambiguous o fallo tipado. No puede implementar fallback a findSensor sin filtro. Los callbacks tardíos de scan/GATT se ignoran tras cierre. El escaneo mantiene filtro de servicio y cancelación en finally. El puerto sin objetivo conserva selección inicial vigente.

## Elegibilidad (orden de precedencia)

1. Cancelación manual, stop, onCleared, terminal ya asentado o vencimiento global: nunca reintentar.
2. Lectura ya admitida y cierre normal: conservar éxito, nunca crear ciclo.
3. Publicación pendiente/incierta o fallo de almacenamiento: detener con bloqueo; nunca interpretar el corte como permiso para otro intento.
4. Fallo de requisitos, identidad o autenticación: intervención.
5. Solo con objetivo conocido y sin condiciones anteriores, Disconnected involuntario puede crear ciclo. La causa debe conservarse aunque el hijo termine mediante CancellationException.
6. Dentro de ciclo, aplicar la siguiente allowlist; fuera de ella no crear recuperación por NotFound/Timeout.

| Categoría y fase | Dentro de ciclo |
| --- | --- |
| Disconnected involuntario, sin bloqueo de publicación | Otro intento si hay presupuesto |
| NotFound en Scanning dirigida | Otro intento si hay presupuesto |
| Timeout en Scanning o Connecting | Otro intento si hay presupuesto |
| Timeout / terminal TimedOut en ReceivingGlucose | Otro intento si hay presupuesto |
| InitialDeadline con última fase efectiva Scanning o Connecting, sin otro error | Otro intento si hay presupuesto |
| Timeout en Services, Preparing, PreparingGlucose, rondas, confirmación o Bonding | Intervención |
| AuthenticationTimeout, InvalidProof, InvalidMessage, UnexpectedMessage, ReceiveOverflow | Intervención |
| Permissions, BluetoothOff/Unavailable, LocationOff, InvalidCode | Acción vigente; sin reintento automático |
| Ambiguous, Incompatible, RemoteRejected/RefreshRequired, UnsupportedAuthenticationPath/RemoteStatus, InconsistentBondState, BondFailed | Intervención |
| StorageFailure/Timeout, StoragePending/Unresolved | Bloqueo de almacenamiento vigente |
| Platform, fallo desconocido o combinación no enumerada | Intervención |

InitialDeadline solo es recuperable si la última fase efectiva era búsqueda o conexión; si alcanzó servicios/preparación, detener con intervención. El watchdog actual informa Preparing de forma genérica: conservar explícitamente la fase efectiva al producirse el vencimiento para decidir sin inferencias. Nunca usar Recovery.Retry como clasificación.

## Resultado al terminar un intento

El tercer intento termina como Exhausted por contador únicamente si su fallo es recuperable. Un fallo no recuperable termina como InterventionRequired también en el intento 3; un guardado incierto conserva StoragePending y su bloqueo, con InterventionRequired como terminal del ciclo cuando aún no exista otro. El vencimiento global nunca oculta publicación incierta ni sustituye un terminal ya asentado. Cancelar o vencer detiene la recuperación, pero no convierte el guardado pendiente en un almacenamiento resuelto.

## Presupuestos y arbitraje

Tres intentos automáticos. Pausas 5000/15000/30000 ms según modelo. No se consume intento durante delay; se consume al comenzar búsqueda. Si el plazo global vence en pausa, no comienza otro intento. Durante sesión se usan plazos locales existentes truncados al restante global. Tiempo monotónico, sin reinicio por mensajes/cortes. El éxito requiere admisión antes del límite; llegada/confirmación a >=deadline se rechaza.

El corte invalida/cancela al hijo; el padre recoge su resultado después de cleanup. Cancelación del padre no se convierte en fallo del hijo recuperable. Antes de cada intento se consulta el estado actual de requisitos; refresh durante pausa también termina el ciclo. La UI no programa conexiones.

## Autenticación y glucosa

Por sesión: preparación, J-PAKE completo con código temporal del recorrido, prueba AES remota, aceptación/bonding actuales, publicación confirmada y primera lectura según contratos 004/005. Material provisional nuevo; ningún recibo/terminal anterior acredita la sesión. No se carga CredentialStore legado ni se añade autenticación abreviada.

Las referencias de orden y ventana de recepción se reinician por sesión; los mensajes deben pertenecer al router/generación nuevos. No se trasladan mensajes en cola, candidatos ni confirmaciones. Se preserva la edad original y no se relajan validadores para obtener éxito.

## Almacenamiento y salida

Una publicación final ya iniciada puede terminar después de cancelar; mostrar guardado pendiente cuando corresponda. Su resolución es histórica y nunca inicia un intento/recepción automáticamente. Release del recorrido no anula el bloqueo del coordinador. Un nuevo recorrido manual debe superar acquire y requisitos vigentes.

## Límite del perfil

La misma dirección observada es continuidad de extremo BLE, no identidad física criptográfica. Si rota, se informa ausencia y agota según presupuesto; nunca se busca sustituto por nombre/RSSI/PIN. Repetir J-PAKE tras vínculo previo requiere ensayo real. Rechazo o variante no soportada termina sin fallback; no se acredita FR-002/SC-001 físicamente mediante fixtures.
