# Primer vínculo autónomo mediante certificados

Fecha: 2026-11-03. El propietario requiere WearG7 independiente y autoriza reutilizar
material público de Juggluco. La revisión automática rechazó persistir el scalar
privado de firma dentro de la APK por conflicto con la regla de claves del proyecto.
El propietario autorizó después expresamente la excepción de `exception.md` y la
revisión permitió importar ese scalar compartido como recurso extraíble de la APK.
Se implementa el flujo con un firmante inyectable y un proveedor de referencia;
certificados, scalar compartido, avisos y pruebas quedan dentro del alcance.

## Requisitos
- Ruta auth=1/bond=2 sin vínculo y auth=2/bond=2 tras J-PAKE/AES: intercambio de dos certificados, desafío firmado
  y listo remoto antes de crear vínculo Android; sin otra app, teléfono, JNI o red.
- Conservar pruebas J-PAKE/AES y callback de respuesta ligados al mismo intento.
  Resultado confirmado solo tras certificados completados y Bonded real.
- auth=2/bond=2 requiere certificados incluso si Android ya está vinculado. No
  equivale a éxito; la confirmación debe llevar un recibo del intercambio ligado
  al mismo callback de respuesta AES. Otros pares con auth=2 no se aceptan.
- Validar framing, estado, índice, límites DER y firma del desafío contra certificado
  remoto. No afirmar confianza PKI no provisionada: la sesión ya exige prueba AES.
- Fragmentación hasta 20 bytes, plazos absolutos existentes, cancelación y limpieza.
- En recepción DER no exigir cabecera Authentication previa: aceptar datos Crypto
  primero o sin cabecera de tamaño. Derivar el tamaño exacto de la longitud DER
  definida y canónica, acotada a 4096 bytes. Si llega metadata, validar una sola
  cabecera del índice actual y exigir coherencia con DER; no omitir errores.
- Sin certificados, firmas, claves, desafíos, PIN o datos personales en logs.
- En confirmación, registrar antes de validar opcode, longitud y canales; para
  mensajes 05 de exactamente tres bytes, registrar authStatus/bondStatus numéricos,
  incluso fuera del dominio admitido. No inferirlos de mensajes desconocidos ni
  ampliar la aceptación por añadir diagnósticos.
- Sin firmante aprovisionado, fallo explícito antes de enviar certificados; nunca
  fingir éxito o sustituir firma por bytes sintéticos en producción.
- Tras firmar y enviar 0D/00/02, admitir 0D de nueve bytes únicamente en esta
  fase como aviso opaco de fin del intercambio. No interpretar ni registrar los
  ocho bytes siguientes como estado de éxito. Enviar 06/19 y exigir BondReady
  reconocido dentro del plazo antes de emitir el recibo y solicitar Bonded Android.
- Cuando la pantalla del sistema oculte la Activity durante la fase final del
  desafío/vínculo, conservar el intento acotado para permitir confirmar Android.
  No relanzar ni traer la Activity al frente. Al volver, reutilizar el mismo intento.
  Fuera de esa ventana, onStop conserva su cancelación actual. Cancelar explícito,
  destrucción del ViewModel y vencimiento del intento siguen cerrando recursos.
  Si acaba la ventana y la Activity sigue oculta, detener la sesión tras una gracia
  de un segundo para permitir el retorno del diálogo; no iniciar recuperación oculta.

## Aceptación
Transporte simulado: certs, firma y listo remoto permiten solicitar vínculo y esperar
Bonded, sin publicación anticipada. Firma incorrecta, mensaje inválido, timeout y
cancelación no publican. Ruta con vínculo existente se conserva. Validación física
pendiente hasta probar en reloj/sensor; el recurso aprovisionado no demuestra
aceptación remota ni recepción real de glucosa.

## Precarga para la primera solicitud

Preparar la identidad local antes del intercambio de autenticación y registrar
los milisegundos desde la recepción del estado que activa la ruta de certificados
hasta el inicio de la primera escritura. Conservar las comprobaciones del
protocolo y el tratamiento de identidad no disponible. La causa del corte
observado sigue pendiente de validación física.
