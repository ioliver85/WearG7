# Investigación — Envío de glucosa a Nightscout

## Autenticación, publicación y permiso de escritura

**Decisión** — Usar instancias compatibles con el intercambio de token de API v2, API v3 con seguridad habilitada y una respuesta de estado que exponga permisos por colección. Usar un token con permiso de crear entradas y comprobar `entries` antes de confirmar el éxito de la prueba. [Autenticación oficial](https://github.com/nightscout/cgm-remote-monitor/blob/master/lib/api3/doc/security.md) · [OpenAPI oficial](https://github.com/nightscout/cgm-remote-monitor/blob/master/lib/api3/swagger.yaml)

**Motivo** — El intercambio valida el token y devuelve un JWT temporal. El estado autenticado publica permisos por colección. Ambas peticiones son de lectura. El mismo esquema de autorización sirve para crear entradas. La prueba exige además que el estado v3 rechace una consulta anónima. Con la seguridad v3 deshabilitada, Nightscout puede devolver permisos globales que no representan al token. La compatibilidad se determina por las capacidades comprobables de la instancia. La versión mínima exacta queda fuera del compromiso hasta validar instancias representativas.

**Alternativas consideradas** — El estado público solo prueba accesibilidad. `/api/v1/verifyauth` consulta un permiso global y puede omitir el permiso limitado a crear entradas. Crear una entrada de prueba modificaría el historial. [Código oficial de verifyauth](https://github.com/nightscout/cgm-remote-monitor/blob/master/lib/api/verifyauth.js)

El permiso mínimo es `api:entries:create`. Nightscout puede detectar una coincidencia por fecha y tipo, y exige permiso de actualización para sustituirla. Un token limitado a crear preserva la entrada existente si hay colisión. [Reglas oficiales de estado](https://github.com/nightscout/cgm-remote-monitor/blob/master/lib/api3/specific/status.js) · [Reglas de deduplicación](https://github.com/nightscout/cgm-remote-monitor/blob/master/lib/api3/generic/setup.js)

## HTTPS y plazo total

**Decisión** — Añadir OkHttp, con llamadas cancelables, sin redirecciones, sin autenticadores automáticos ni recuperación automática de fallos de transporte. Marcar la petición de escritura como de un solo uso y verificar en pruebas que un fallo o respuesta de reintento no reenvía el POST. Aplicar un plazo común monotónico de 15 segundos y asignar a cada llamada como máximo el tiempo restante. Cerrar cada respuesta, limitar cuerpos leídos y desactivar caché de respuestas y registros HTTP. [Repositorio oficial de OkHttp](https://github.com/square/okhttp)

**Motivo** — Un timeout de lectura o conexión por separado puede consumir varias ventanas en una operación con autenticación. Un cliente con cancelación explícita permite aislar y limitar la operación aunque se cierre la pantalla o se cambien los ajustes. TLS usa la validación de certificados y hostname del sistema.

**Alternativas consideradas** — Con el cliente de plataforma habría que coordinar por separado los plazos de conexión y lectura, además del cierre y la cancelación del trabajo bloqueante. WorkManager aportaría persistencia y latencia de planificación fuera del alcance de un envío inmediato.

## Entrega desde las lecturas admitidas

**Decisión** — Emitir solo desde la lectura inicial confirmada en `G7StateMachine` y desde la lectura periódica que supera `PeriodicReadingPolicy`. Mantener el control de duplicados entre ambas entradas del publicador. La protección de CPU que usa el seguimiento cubre la adquisición BLE y se libera antes de admitir la periódica. Dar al envío su propia protección temporal.

**Motivo** — Las pantallas pueden volver a componer una lectura y el seguimiento empieza a partir de una semilla que ya se recibió. El código de admisión conoce el valor original incluso cuando la presentación es «BAJO».

**Alternativas consideradas** — Observar la pantalla, la semilla o el flujo de estados puede repetir lecturas. Lanzar la red dentro de la operación BLE retrasaría la adquisición o su cierre.

## Configuración y compatibilidad

**Decisión** — Reusar el patrón cifrado respaldado por Android Keystore en un archivo dedicado. Usar un token de Nightscout con permiso limitado a crear entradas y una URL HTTPS con certificado válido. La prueba requiere la comprobación de permisos descrita en el contrato y muestra un resultado sin confirmar cuando la instancia no la ofrece.

**Motivo** — Separar los ajustes permite borrarlos sin tocar el sensor. El resultado de una prueba es una comprobación de autorización en ese momento. La escritura real puede fallar posteriormente por red, cambios de permisos o almacenamiento remoto.

**Alternativas consideradas** — API_SECRET concede acceso amplio. Un servicio intermediario requeriría despliegue y transferir datos a otro destino. [Documentación de seguridad de Nightscout](https://nightscout.github.io/nightscout/security/)
