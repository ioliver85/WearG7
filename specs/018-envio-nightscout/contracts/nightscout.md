# Contrato — WearG7 y Nightscout

## Ajustes en el reloj

«Nightscout» abre el formulario con URL base HTTPS y token oculto. «Guardar» aplica los valores válidos. La activación requiere ajustes completos y permite desactivar sin borrar. «Borrar configuración» elimina los ajustes y desactiva el envío. «Probar conexión» usa el borrador, muestra progreso e impide una segunda prueba simultánea. Si el borrador cambia, cancelar la prueba o ignorar su resultado obsoleto. Comunicar cada error con una acción concreta, como revisar URL, red, token o permisos.

## Transporte HTTPS

Resolver las rutas debajo de la URL base, conservando su prefijo. No seguir redirecciones. Validar TLS con la confianza normal del reloj. Codificar el token de intercambio como un segmento, mantenerlo fuera de logs y usar Bearer en las llamadas v3. El presupuesto monotónico de 15 segundos cubre la operación completa.

| Operación | Petición | Interpretación |
| --- | --- | --- |
| Autenticar | `GET /api/v2/authorization/request/{accessToken}` | Exigir una respuesta válida de intercambio con `token`, `iat` y `exp`. HTTP 401 de la ruta de intercambio produce «Token rechazado». Una respuesta ajena al contrato no confirma autenticación. |
| Comprobar seguridad | `GET /api/v3/status` sin credencial | Exigir que el servidor rechace el acceso anónimo antes de confirmar permisos. Una respuesta de estado exitosa sin autenticación implica que el permiso del token no se puede confirmar. |
| Probar permiso | `GET /api/v3/status` con el JWT recién obtenido | Exigir HTTP 200 y el estado Nightscout esperado. Confirmar si `result.apiPermissions.entries` contiene el permiso `c`. Un mapa válido sin `entries` o sin permiso de creación implican «Permiso insuficiente». Ausencia de un esquema interpretable implica «Sin confirmar». |
| Publicar | `POST /api/v3/entries`, JSON, con Bearer | Confirmar creación con HTTP 201, estado 201 en el cuerpo e identificador. Clasificar HTTP 200 con `isDeduplication: true` e identificador de la coincidencia como deduplicación explícita. Un 403 en una colisión termina el intento y conserva la entrada existente con el token de solo creación. Respuestas inesperadas o pérdida de conexión no confirman la escritura y no disparan otro POST para esa lectura. |

Una ruta inexistente o una respuesta ajena a Nightscout se trata como destino incompatible. TLS, DNS, falta de red o expiración del plazo se tratan como problemas de acceso. Para distinguir un token desconocido de una ruta inexistente, clasificar el 401 de intercambio como rechazo y el 404 como incompatibilidad. Cubrir ambos con fixtures. La prueba ejecuta solo GET.

## Cuerpo de publicación

Objeto individual con `type: "sgv"`, `sgv` en mg/dL, `units: "mg"`, `date` en milisegundos desde época Unix y `app: "WearG7"`. Enviar una entrada por POST. Omitir identificadores del sensor, predicciones, tendencias y valores sin admitir. Interpretar el acuse a partir del estado HTTP, el estado en el cuerpo y el identificador según el contrato. Las respuestas se descartan tras la interpretación.

Fuentes — [Tutorial oficial](https://github.com/nightscout/cgm-remote-monitor/blob/master/lib/api3/doc/tutorial.md) · [Esquema de API v3](https://github.com/nightscout/cgm-remote-monitor/blob/master/lib/api3/swagger.yaml)

## Compatibilidad con API v1 mediante API_SECRET

El usuario puede seleccionar el modo v1 y guardar el secreto en el mismo almacén cifrado. WearG7 publica una sola lectura en `POST /api/v1/entries` con un array SGV de un elemento. Usa el SHA-1 del secreto en la cabecera `api-secret`, según el esquema clásico de Nightscout. El destino, los datos enviados y su ciclo de vida siguen las reglas de FR-004 y FR-007. El botón comprueba accesibilidad con `GET /api/v1/status.json` sin credenciales y muestra que el permiso de escritura sigue sin confirmar. La compatibilidad de escritura con TinyScout queda pendiente de validación real.
