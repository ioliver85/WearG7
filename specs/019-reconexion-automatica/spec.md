# Reconexión automática del seguimiento

## Escenario

El seguimiento ya reintenta los cortes breves. Al agotar tres reintentos o diez minutos, actualmente se detiene y requiere volver a conectar.

Como usuario, quiero que el reloj siga recuperando las lecturas aunque el sensor permanezca fuera de alcance durante varias ventanas.

## Requisitos

- FR-001. Agotada la recuperación rápida de 016, buscar automáticamente el mismo sensor en ventanas posteriores.
- FR-002. Mostrar «Reconectando» junto a la última lectura, su antigüedad y tendencia. Volver a la cadencia normal al recibir una lectura válida posterior.
- FR-003. Acotar cada intento y liberar sus recursos. Terminar ante cancelación o impedimento que requiera intervención. Mantener el inicio explícito tras reiniciar el proceso.

## Aceptación

Con la pantalla apagada, mantener el sensor fuera de alcance más allá de la fase rápida. Acercarlo y comprobar que llegan dos lecturas consecutivas sin tocar la app. Verificar con tiempo simulado las pausas entre intentos, los plazos y la cancelación.
