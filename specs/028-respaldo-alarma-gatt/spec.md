# Respaldo de la ventana sin anuncio G7

**Fecha** 2026-11-20

## Escenario de usuario

Con el seguimiento activo y una lectura de referencia, WearG7 escucha el anuncio del sensor hasta diez segundos después de la hora esperada. Un anuncio conectable dentro de la ventana permite iniciar la lectura de inmediato. Si vence la espera, el reloj intenta una conexión directa con el dispositivo vinculado.

## Requisitos

- **RF-01** Mantener la escucha hasta la hora prevista más diez segundos. Seleccionar como máximo un intento por ventana y liberar la espera que haya perdido.
- **RF-02** Descartar anuncios no conectables, ajenos al sensor o fuera de plazo.
- **RF-03** Cuando vence el respaldo dentro de la ventana, conectar directamente al sensor vinculado y limitar la conexión al plazo restante. Si falta el vínculo, conservar la búsqueda dirigida y el tratamiento vigente de emparejamiento.
- **RF-04** Saltar una ventana vencida y cancelar al confirmar la pausa o abandonar el seguimiento. La restauración sin referencia conserva la estrategia de la función 027.
- **RF-05** Mantener la autenticación por sesión y las reglas de admisión de lecturas.

## Criterios de éxito

- **CE-01** Un anuncio conectable entre la hora prevista y el segundo diez gana al respaldo.
- **CE-02** Sin anuncio utilizable, el respaldo empieza a partir del segundo diez y antes del cierre de la ventana. Para el sensor vinculado, inicia una conexión directa sin un segundo escaneo.
- **CE-03** Una alarma fuera de ventana o una espera cancelada no abre GATT para esa ventana.
