# Revisión vigente B — 2026-11-02

La opción B está aprobada. [Contrato de publicación](credential-publication.md) sustituye íntegramente las secciones históricas de presupuesto/guardado que exigen cero activación tardía. Espera≤120s, guardado≤5s de espera y cancelación visible≤2s no prometen detener E/S final iniciada. Si falta confirmación tras ese inicio, mostrar «Guardado pendiente de comprobar», sin éxito retroactivo. No admitir otro intento hasta resolver; salida de pantalla libre. Aceptación histórica recuperada nunca autentica sesión nueva. Mensajes/tabla de protocolo restantes se conservan.

# Contrato de autenticación, bonding y presentación — NEXT-02

Contrato candidato de integración para [spec.md](../spec.md). Fuentes y límites en [research.md](../research.md). No es un contrato oficial Dexcom ni acredita funcionamiento físico.

FR-015/016 se desarrollan en [el contrato de publicación](credential-publication.md). Opción B aprobada; G-ANDROID tiene PASS previo para el backend aislado ensayado según validation.md. No habilita por sí solo integración de autenticación, UI o lifecycle. El resultado incierto se mantiene explícito; no se exige ausencia absoluta de finalización tardía.

## Flujo y mensajes

Tras validar las tres rondas y enviar R3 local, mantener la misma sesión y suscripciones; no cerrar ni guardar clave todavía.

| Mensaje | Canal / estructura del perfil | Comprobación |
| --- | --- | --- |
| Inicio de rondas existente | Authentication: 0A 00, 0A 01, 0A 02 | Solo en fase correspondiente. |
| Paquete J-PAKE | CryptoData, ensamblado exacto de 160 bytes | [Perfil criptográfico](crypto-profile.md). |
| Solicitud de autenticación | Authentication: 02 + token local fresco8 + 02 | Diez bytes; token nuevo por intento. |
| Desafío recibido | Authentication: 03 + hashToken8 + desafíoRemoto8 | Perfil estricto de 17 bytes; validar tamaño/cabecera antes de acceder. |
| Respuesta local | Authentication: 04 + AES8(desafíoRemoto8) | Nueve bytes, solo tras comprobar hashToken8. |
| Estado remoto | Authentication: 05 + auth + bond | Perfil estricto de tres bytes; interpretar tabla siguiente. |
| Preparado para bonding | Authentication: 06 19, FF 06 01 o 06 00 | Mensajes exactos observados en R5; no son aceptación. Solo en la ventana posterior a respuesta AES y con prueba remota válida. |

AES8(x) = primeros ocho bytes de AES-128/ECB/NoPadding con clave candidata sobre x||x. Comprobar hashToken8 esperado con comparación de tiempo constante y tamaño exacto. No responder al desafío remoto cuando falla esa comprobación.

Las referencias admiten en algunos parsers tamaños mínimos; el perfil elige tamaños exactos para no ignorar extensiones desconocidas. Cualquier extensión requiere nuevo contraste y pruebas antes de admitirse. El parser de cabecera 03 de R6 es apoyo estructural procedente de g5model, no validación independiente del sensor G7.

Un estado 05 antes de haber enviado la respuesta 04 es UnexpectedMessage; nunca se conserva para convertirlo más tarde en éxito. El nonce fresco comprueba la clave de la sesión, pero el mensaje 05 no contiene identificador de intento ni autenticador adicional documentado: no afirmar resistencia a toda inyección/replay arbitrarios. Los ids locales solo evitan carreras internas.

La evidencia interna de respuesta04 debe originarse en su terminación real de transporte, vinculada a la prueba/token del intento. `receiptPhase=Acceptance`, un booleano libre o una escritura solo iniciada no la acreditan. El inbox registra la ventana cuando llega la notificación y arbitra esa frontera con la terminación:05 anterior se rechaza,05 inmediatamente posterior no se pierde aunque el llamador suspendido aún no haya retornado. T127/T128 deben cubrir ambos órdenes. No clasificar un05 adelantado como válido porque se consuma más tarde.

## Tabla cerrada de aceptación y vinculación

Siempre requieren prueba AES válida del token actual y respuesta 04 completada. Ninguna combinación acepta auth distinto de 1.

La clasificación se realiza en este orden: validar framing/fase, validar los dominios auth={0,1} y bond={0,1,2,3}, y aplicar una única fila de la tabla. Una entrada fuera de dominio nunca llega a la regla de refresh. Las filas de estado05 son mutuamente excluyentes.

| Entrada válida en la fase esperada | Estado Android | Decisión |
| --- | --- | --- |
| 05 con auth fuera de {0,1} o bond fuera de {0,1,2,3} | Cualquiera | UnsupportedRemoteStatus, sin interpretar el resto como refresh o rechazo. |
| 05 con auth en {0,1} y bond=3 | Cualquiera | RemoteRefreshRequired; terminar sin borrar vínculos ni credenciales anteriores. |
| 05 con auth=0 y bond en {0,1,2} | Cualquiera | RemoteRejected; no asegurar que el PIN sea incorrecto. |
| 05 01 00 | Cualquiera | UnsupportedRemoteStatus; combinación no soportada, sin atribuir necesidad de certificados. |
| 05 01 01 | Bonded | Aceptación del perfil satisfecha; devolver resultado confirmado. |
| 05 01 01 | Bonding | Conservar aceptación provisional y esperar Bonded dentro del mismo plazo; no volver a enviar desafíos. |
| 05 01 01 | None | InconsistentBondState: no deducir que existe vínculo; no iniciar uno por ese estado aislado. |
| 05 01 02 | Bonded | Rama existente observada en R5; perfil candidato soportado con prueba AES y auth=1. Exigir contraste físico; no generalizar a otras variantes. |
| 05 01 02 | None o Bonding | UnsupportedAuthenticationPath con motivo CertificatesBranchUnavailable: el recorrido R5 entraría en intercambio de certificados; no inventar un atajo por createBond. |
| Mensaje exacto preparado para bonding, en ventana permitida | None | Iniciar bonding una vez; seguir exigiendo estado05 válido actual antes de éxito. |
| Mensaje exacto preparado para bonding, en ventana permitida | Bonding/Bonded | Esperar o reutilizar vínculo; sin solicitud duplicada y sin aceptación implícita. |

Casos de precedencia obligatorios: 05 00 03 → RemoteRefreshRequired; 05 FF 03 → UnsupportedRemoteStatus; 05 00 FF → UnsupportedRemoteStatus. Para auth/bond válidos y None/Bonding/Bonded, la matriz contiene 2×4×3=24 combinaciones con un único resultado.

### Identificación acotada de la rama de certificados

En este perfil no existe un opcode admitido denominado «solicitud de certificados». El desencadenante documentado es únicamente 05 01 02 con estado Android None/Bonding, después de prueba AES válida y respuesta04: la decisión del recorrido R5 lleva a intercambio de certificados. Esto describe una rama de la referencia, no demuestra que el sensor real exija certificados.

Por ese desencadenante usar «La ruta de autenticación de este perfil incluye certificados no disponibles». Un opcode/extensión desconocido, un auth/bond fuera de dominio o 05 01 00 se informa como respuesta/variante no soportada, sin atribuirle certificados. Ninguna otra firma se reconoce sin nueva evidencia y actualización del contrato. No iniciar, solicitar ni transmitir certificados.

Los mensajes preparados para bonding fuera de esa ventana son inesperados. Una petición de bond puede llegar antes del estado 05: el enrutador debe poder seguir recibiendo aceptación mientras el adaptador espera Bonded. Al completar vínculo, reevaluar la tabla con la aceptación pendiente, si existe; sin ella se sigue esperando hasta el límite.

No se ha demostrado que el recorrido de primer emparejamiento de un sensor virgen evite certificados. Por tanto, soportar el adaptador y los mensajes listados no garantiza que un ensayo real pueda alcanzar esa rama. Una ruta bloqueada debe informar el error, no insertar órdenes ficticias. La rama 05 01 02 es evidencia de implementación externa y no equivalencia universal; una discrepancia observada bloquea afirmar compatibilidad.

No solicitar 4E ni abrir recepción de glucosa: corresponden a NEXT-03.

## Transporte y recepción

- Conservar UUID actuales. Authentication requiere WRITE con respuesta e INDICATE; CryptoData requiere NOTIFY y WRITE_NO_RESPONSE para este perfil observado en R5. Validar capacidades por canal y CCCD antes de iniciar; falta de capacidad → Incompatible, sin cambiar de modo silenciosamente.
- Esta es una diferencia deliberada respecto de NEXT-01, que mantuvo escritura con respuesta para todo. Extender GattPlatform con política explícita por canal; no cambiar scanner ni política de selección.
- Fragmentos crypto de hasta 20 bytes. Una sola escritura/descriptor activa; comprobar inicio, estado y callback. La terminación local de una escritura sin respuesta no acredita recepción remota.
- Separación mínima de 40 ms entre fragmentos crypto sin respuesta como política candidata observada en R5; espera cancelable y dentro del presupuesto. No copiar reintentos indefinidos del referente.
- Mantener callbacks Android modernos/legacy y copias de bytes. Una sola suscripción lógica al flujo antes del primer envío; enrutador por fase/canal, cola de 32 eventos, error ReceiveOverflow ante falta de capacidad. GattSession debe propagar tryEmit=false, no descartar mensajes en silencio.
- Ronda entrante: exactamente 160 bytes, sin sobrantes ignorados. Fragmento vacío, exceso, canal o secuencia incompatible → error. No intentar deduplicar fragmentos por igualdad de bytes: dos fragmentos válidos podrían coincidir.
- Plazo de recepción absoluto por fase, no renovado por cada fragmento. Notificaciones duplicadas de fase terminada no avanzan otra vez; si el protocolo no permite distinguirlas, se falla de forma conservadora.
- Android no aporta id de escritura; un duplicado arbitrario del mismo UUID durante otra operación no es distinguible por un id inventado. Conservar serialización y cierre tras fallo, documentar limitación física.

## Puertos y resultados internos propuestos

- AuthMessageCodec: bytes y fase → evento tipado o fallo; sin Android ni almacenamiento. Sin valores por defecto que conviertan un parse fallido en auth=0/bond=0.
- BondController: observar estado y ensureBonded para dispositivo interno, generación y plazo restante. No recibe PIN/clave.
- Adaptador Android: registrar ACTION_BOND_STATE_CHANGED antes de leer/iniciar; filtrar objetivo, releer estado; None inicia una vez, Bonding espera, Bonded devuelve. createBond=false o SecurityException falla inmediatamente con recuperación adecuada.
- API30–36: createBond() público. API37: variante TRANSPORT_LE pública con guardia. No reflexión, eliminación de vínculos ni autoaceptación de diálogos.
- Al salir, retirar receptor exactamente una vez. En API37 cancelar únicamente el proceso iniciado por este intento cuando corresponda; en API30–36 puede continuar en el sistema y su evento tardío se ignora. No prometer deshacer un bond.
- Estado actual: BondPlatform aún no expone cancelación; close del controlador solo retira observación. T133/T134 extienden ese puerto para intentar cancelBondProcess público de API37, verificado en el SDK local, solo para solicitud propia aún en curso. Guardia API y manejo de false/seguridad/indisponibilidad sin bloquear cierre local ni pedir privilegios nuevos; no garantizar cancelación efectiva del sistema. Nunca cancelar vínculo ajeno/existente. Bonding→None observado es vinculación fallida, sin atribuir rechazo humano; None inicial no lo es. Sigue siendo obligatorio cerrar la sesión aunque el sistema continúe vinculando.
- Motor: devuelve AuthenticatedSessionResult solo cuando hay RemoteKeyProof, RemoteAcceptance y condición de vínculo satisfecha; nunca devuelve una credencial provisional como resultado exitoso.
- Máquina: admite un intento sin cola, mantiene guardias de generación y verifica resultado, plazo y cancelación antes de autorizar guardado. Un error tipado del motor conserva fase/categoría; no convertirlo en Platform genérico.

## Presupuesto, cómputo y terminación

60 s hasta StartingJPake según NEXT-01. Desde ese hito, deadline monotónico de 120 s, incluido bonding/interacción humana. Cada operación usa min(límite propio, tiempo restante). Recibir respuesta ≤20 s, operación GATT ≤5 s; una espera humana de bonding puede usar el presupuesto restante completo.

Cómputos de pruebas/R3/derivación usan la espera cancelable y capacidad limitada de SessionPreparation, o su extracción mínima compartida. Nunca usar un cálculo no cooperativo dentro de un withContext que impida terminar el intento. Descartar resultados tardíos; no acumular trabajadores/cálculos al reintentar.

La autorización de persistencia es una fase activa (Persisting), no un resultado terminal ni una sección que desarme cancelación/deadline. Fijar su deadline en min(deadlineAuth, inicioPersistencia+5s). El plazo global de120s incluye el guardado y no se amplía; la cancelación sigue teniendo respuesta visible≤2s durante esa fase.

El coordinador solo transita a éxito cuando recibe persistencia comprobada del intento activo antes de ambos deadlines y sin cancelación previa. Antes del inicio final, fallo comprobado → StorageFailure y vencimiento → StorageTimeout/AuthenticationTimeout según límite. Después del inicio final, falta de confirmación o resultado no verificable → StoragePending, incluso al cancelar/desconectar; no colapsarlo a fallo remoto. A igualdad con el deadline vence el plazo. Una cancelación posterior a un éxito ya publicado no cambia ese resultado.

El writer de producción recibe solo resultado remoto comprobado y utiliza stager/coordinador B existentes. Preparar no sustituye el control activo ni emite recibo. Arbitrar inicio lógico final frente a cancelación/plazo bajo exclusión breve; E/S fuera del bloqueo. Una escritura autorizada ya iniciada puede finalizar tarde y recuperarse como aceptación histórica, nunca como éxito retroactivo. No admitir siguiente intento mientras siga sin resolver; así ningún escritor antiguo reemplaza una publicación posterior. Prepared no es seleccionable por orden/fecha.

No basta envolver una escritura mutable en withTimeout ni ignorar su resultado. T121/T122 acreditan el backend B aislado en el entorno registrado; T131/T132 conectan resultado, publicación, admisión y propiedad tras sus otros prerrequisitos. No se reactivan T032/T033/T035 históricos ni garantía A. Cambiar backend/recibo/recuperación exige revalidación proporcional; un PASS anterior no acredita código posterior ni otros entornos.

Pruebas obligatorias: escritura retenida antes/después de inicio lógico final, cancelación,5s,119→120s, intento de nueva admisión durante E/S, fallo y reinicio por frontera. Comprobar terminal inmutable, salida≤2s, recibo de operación válido, previo recuperable o incertidumbre explícita. Al liberar escritura tardía, solo resolución histórica; siguiente intento permitido únicamente tras resolución y cierre anterior. AUTO-LC1 cubre recreación de ViewModel y propietario único; proceso nuevo es prueba separada.

Cierre idempotente de GATT, receptor, inbox, temporizadores y material provisional en finally. Mantener prioridad de cancelación voluntaria frente a fallos provocados por su propio cierre.

## Confianza y persistencia

CredentialWriter deja de admitir material provisional. Versionar metadatos cifrados junto a campos existentes; sin marca → LegacyUnconfirmed. No usar credenciales heredadas como atajo en este alcance.

Guardar únicamente tras confirmación del intento activo mediante publicación B, no mediante apply del writer legado. Conservar previo y resolver control durable con backend existente. Fallo no verificable después del inicio final mantiene StoragePending/Unresolved y bloqueo, sin promesa de rollback. El gate real ya ejecutado no sustituye las regresiones de integración. No cambiar cifrado ni persistir PIN/token/transcripción. No borrar credenciales confirmadas anteriores ante rechazo del sensor.

La confianza persistida describe una aceptación pasada; cargarla nunca produce Autenticado para una sesión nueva. Tras aceptar, cerrar la sesión como ahora, sin afirmar conexión permanente o datos recibidos.

## Interfaz y errores

| Fase/causa | Texto orientativo | Recuperación |
| --- | --- | --- |
| Verificación de rondas | Verificando intercambio con el sensor | Cancelar |
| AES/estado pendiente | Esperando confirmación del sensor | Cancelar |
| Bonding | Confirma la vinculación en el reloj | Cancelar; conservar diálogo gestionado por Android |
| Aceptación y guardado completados | Autenticación aceptada por el sensor | Volver a conectar; aclarar que aún no hay lecturas |
| Prueba/mensaje inválido | El intercambio recibido no es válido, indicando ronda/fase | Reintentar; no culpar al código sin prueba |
| Rechazo remoto | El sensor no ha aceptado la autenticación | Revisar código y reintentar manualmente |
| Rama de certificados documentada | La ruta de autenticación de este perfil incluye certificados no disponibles | Volver; indicar limitación del perfil sin atribuirla a una respuesta desconocida |
| Estado desconocido | No se reconoce la respuesta de autenticación | Volver/reintentar manualmente, sin prometer solución |
| Bond incompleto | No se completó la vinculación | Revisar Bluetooth y reintentar |
| Timeout | Tiempo agotado durante la fase indicada | Acercar reloj y reintentar |
| Almacenamiento | No se pudo guardar la autenticación confirmada | Reintentar; sin éxito final |
| Cancelado | Conexión cancelada | Entrada editable y conectar |

Estados públicos sin nombres/direcciones de sensor ni bytes. Mantener acciones de al menos 48 dp y contenido desplazable de NEXT-01; revisar tamaños redondos de 192/227 dp. Una aceptación no navega a glucosa y una clave local deja de guardarse como desenlace exitoso.

El [contrato de presentación vigente](authentication-ui.md) precisa aceptación separada de guardado, pendiente, recuperación inicial, resolución histórica y bloqueo de conexión. En esos estados el texto «reintentar» de la tabla solo se habilita cuando la admisión global lo permite; salir nunca espera la E/S.
