# Plan

Usar el estado tipado `Recovery.EditCode` en la pantalla compartida de conexión y reconexión para omitir la acción principal redundante. El botón de edición existente sigue llamando directamente al formulario.

La modificación se limita a la presentación. Se mantienen el protocolo, los datos y las transiciones existentes. Cubrir el código incompleto, la reconexión, el reintento y el bloqueo de almacenamiento con una prueba de regresión. Compilar la APK y comprobar el botón en Wear OS cuando pueda probarse sin interrumpir el seguimiento.