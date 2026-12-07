# Plan

## Diseño

- El coordinador periódico comunica una pérdida al clasificar una ventana con referencia como fallida o tardía. Si un anuncio despierta en una ventana posterior, se avisa de las omitidas. El servicio comprueba que conserva la sesión y publica en un canal local independiente con el sonido del sistema y vibración.
- La pantalla de seguimiento ofrece acceso al permiso o a los ajustes del canal cuando están bloqueados. La notificación permite volver a la app y se reemplaza en cada nuevo aviso.
- El publicador conserva un intento con su lectura admitida y la instancia de configuración que lo originó. Los resultados solo modifican ese intento mientras siga vigente. El estado se resuelve para la lectura presentada y se muestra en el componente común de glucosa.
- El aviso y el estado se basan en el seguimiento y envío existentes. Se reutilizan el permiso declarado, el alcance del publicador, su plazo y la clasificación de respuestas. El indicador carece de almacenamiento persistente y el aviso omite valores e identificadores del sensor.

## Verificación y constitución

El cambio parte de los puntos de admisión y diagnóstico existentes. Los estados distinguen pérdida, espera y confirmación. Las pruebas sintéticas cubren las ventanas, la cancelación y la confirmación ligada a una lectura y a su configuración. La notificación y la presentación conservan los límites del sistema y requieren comprobación física de sonido, vibración y legibilidad.
