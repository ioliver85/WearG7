# Respaldo de lecturas durante Doze

## Escenario y alcance

Con el seguimiento activo y una lectura de referencia, WearG7 debe poder intentar la lectura si el sistema aplaza las alarmas ordinarias durante Doze. El anuncio del sensor sigue siendo la vía principal. El caso observado dejó vencer la ventana antes de entregar su alarma.

## Requisitos

- **RF-01** Programar un solo respaldo por ventana a los diez segundos de la hora prevista. Usar una alarma que pueda ejecutarse durante Doze cuando el reloj lo admita. Conservar una alternativa compatible si no está disponible.
- **RF-02** Si gana un anuncio válido, cancelar el respaldo. Si vence la ventana a los treinta segundos, saltar al ciclo siguiente. Mantener la cancelación al pausar y la conexión y autenticación ya vigentes.
- **RF-03** Identificar en diagnósticos cuándo se arma y se entrega la alarma, si se entrega algún anuncio y si llega tarde o carece de capacidad de conexión.
- **RF-04** Conservar el arranque sin referencia y evitar permisos y excepciones de batería nuevos.

## Criterios de éxito

En pruebas, anuncio y alarma producen un solo intento. La plataforma antigua o que rechaza la nueva alarma conserva su respaldo. En el Pixel Watch 3, medir durante Doze el modo de alarma, su retraso y la admisión de lecturas a lo largo de varias ventanas.
