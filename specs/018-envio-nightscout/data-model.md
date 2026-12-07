# Modelo de datos — Envío a Nightscout

| Entidad | Campos | Validación y vida útil |
| --- | --- | --- |
| Ajustes guardados | URL base, token, activación | URL HTTPS con host, sin credenciales embebidas, consulta ni fragmento. Se admite prefijo de ruta. Token obligatorio para habilitar. Guardado cifrado y atómico. Ausencia o error de lectura implica envío inactivo. |
| Formulario | URL y token introducidos, activación propuesta | Estado efímero. Token oculto y excluido del estado serializado de la interfaz. La prueba usa una copia independiente. |
| Revisión de ajustes | Generación en memoria, asociada a los ajustes efectivos | Cambia al publicar nuevos ajustes o borrar. Invalida llamadas y JWT de una revisión anterior. |
| Medición exportable | Valor original entero en mg/dL y hora estimada de medición | Solo se forma desde una lectura admitida. Rango actual 14–501 mg/dL. Entre 14 y 39 se conserva el número y la pantalla sigue mostrando «BAJO». Convertir la hora a época Unix en ms. |
| Control de repetición | Clave local de continuidad del endpoint y última medición aceptada, usando tiempo de medición del sensor y secuencia | Memoria de proceso, acotada al sensor vigente. Mantener el marcador al reanudar seguimiento o cambiar ajustes. Reiniciar al sustituir el sensor. La supresión cubre la continuidad observable dentro del proceso. Registrar también con el envío inactivo. Nunca incluir este marcador en el cuerpo ni en registros. |
| JWT | Token temporal y expiración indicada por el servidor | Memoria de proceso por revisión. Renovar antes de usar si caducó. Ante rechazo invalidar para la siguiente lectura, sin reenviar la actual. La prueba hace un intercambio independiente. |
| Resultado | En curso, confirmado, URL inválida, inaccesible, incompatible, token rechazado, permiso insuficiente o sin confirmar | Sin textos arbitrarios del servidor. La pantalla presenta únicamente el resultado de la versión actual del formulario. |

**Transiciones** — Ausente → guardado inactivo → activo → inactivo. Borrar devuelve a ausente. Un error al guardar conserva la última configuración válida y se muestra en pantalla. La prueba conserva el estado guardado. Un intento de lectura termina en confirmado, rechazado, cancelado o resultado remoto indeterminado. El cuerpo de la medición se libera al finalizar. La retención de la copia remota depende de Nightscout.
