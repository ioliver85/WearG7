# Reconexión automática del sensor vinculado

**Fecha** 2026-11-20

## Escenarios de usuario y pruebas

### US1 · Recuperar una lectura sin recibir el anuncio (P1)

Con el seguimiento activo, el reloj puede esperar al sensor guardado y vinculado cuando empieza un intento sin un anuncio utilizable. Si dispone de un anuncio, conecta directamente. El alta inicial conserva la conexión directa tras seleccionar el sensor.

### US2 · Cancelar el intento al pausar o cambiar de sensor (P1)

La pausa y el cambio de sensor liberan la conexión en espera. Los avisos tardíos de la sesión anterior se descartan.

### Casos límite

- Si se restaura el seguimiento sin lectura de referencia, se usa el plazo de búsqueda inicial.
- Si vence la ventana, el seguimiento espera a la siguiente. Si se establece el enlace a tiempo, las demás fases conservan sus plazos.
- Si falta el vínculo al elegir la ruta, se usa la búsqueda dirigida existente.

## Requisitos funcionales

- **RF-01** Elegir exclusivamente el sensor del seguimiento activo y comprobar su vínculo antes de usar la conexión automática.
- **RF-02** Conservar la ruta directa al disponer de un anuncio o iniciar el alta y la búsqueda dirigida si falta el vínculo.
- **RF-03** Mantener un propietario por intento. Limitar la espera de conexión al tiempo restante de la ventana, con un máximo de 30 segundos.
- **RF-04** Liberar la conexión al vencer, completar o cancelar el intento. Descartar avisos tardíos.
- **RF-05** Autenticar cada sesión y aplicar las reglas existentes de admisión de lecturas.

## Criterios de éxito

- **CE-01** Cada ventana inicia como máximo una conexión y únicamente para el sensor seleccionado.
- **CE-02** Una espera vencida o cancelada deja cero conexiones abiertas antes del siguiente intento.
- **CE-03** En el reloj, comprobar la recuperación de lecturas con pantalla apagada tras una pérdida temporal de alcance y la cancelación al pausar o cambiar de sensor.
