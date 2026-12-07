# Plan de selección del sensor durante el alta

`SessionAttempt` identifica el fallo local de verificación con vínculo ausente antes de liberar GATT. `G7StateMachine` inicia un solo intento nuevo por esa causa, usando el flujo de alta con un plazo de búsqueda de hasta seis minutos y los límites vigentes de conexión y autenticación. La pantalla reutiliza la búsqueda y el error editable.

`G7Scanner` mantiene un escaneo de anuncios conectables. Si reaparece el candidato anterior después de los primeros quince segundos, espera hasta dos segundos por otro candidato antes de usar ese anuncio. Un candidato distinto se selecciona en cuanto aparece. `FollowupTargetTracker` permite sustituir el candidato solo en la búsqueda de alta adicional y en la misma generación.

## Constitución

I. Reutilizar puertos, sesión y pantalla. II. Preservar autenticación, guardado y admisión. III. Los candidatos son efímeros y sus identificadores no se registran. IV. Comprobar selección, limpieza, plazo y protección del vínculo con pruebas. V. Reutilizar búsqueda, cancelación y edición del código.
