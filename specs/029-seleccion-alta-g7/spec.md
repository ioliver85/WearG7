# Selección del sensor durante el alta

## Escenario

Durante el alta pueden anunciarse dos Dexcom G7 cercanos. Si el primer candidato sin vínculo falla la comprobación local de autenticación, WearG7 cierra la conexión y busca de nuevo. Un G7 conectable distinto tiene prioridad. Puede repetirse el candidato anterior una vez cuando es el único disponible. El recorrido termina con «Comprueba el código o acerca el reloj a tu sensor» si la segunda comprobación falla o la búsqueda vence.

## Requisitos

- **RF-01** Seleccionar solo anuncios conectables para el alta y preservar la selección inmediata de un primer candidato.
- **RF-02** Ante un fallo local de verificación de un candidato sin vínculo, liberar la sesión y hacer una única búsqueda adicional con prioridad para un candidato distinto.
- **RF-03** Si solo reaparece el anterior, darle una oportunidad acotada. Terminar con la indicación para comprobar el código o acercar el reloj si falla la segunda verificación, vence la búsqueda o falla el enlace del reintento antes de verificar el sensor.
- **RF-04** Usar el candidato que complete el alta como objetivo del seguimiento. Mantener la reconexión dirigida cuando el sensor ya está vinculado y ante fallos ajenos a la comprobación inicial.
- **RF-05** Mantener una sola sesión, la cancelación y la admisión de lecturas solo tras autenticar y confirmar el guardado. No añadir una pantalla.

## Criterios de éxito

Con dos candidatos sintéticos, el segundo puede completar el alta aunque el primero vuelva a anunciarse. Con un único candidato, dos comprobaciones fallidas terminan el recorrido. La cancelación y los resultados de una generación anterior no alteran el sensor activo.
