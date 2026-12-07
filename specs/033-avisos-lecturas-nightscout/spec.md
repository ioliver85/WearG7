# Avisos de lectura perdida y confirmación de Nightscout

**Fecha** 2026-11-20

## Comportamiento observado

El seguimiento periódico conserva la última lectura y registra el resultado de la ventana. Nightscout ya distingue las respuestas confirmadas, deduplicadas, rechazadas e indeterminadas. La pantalla carece de una confirmación por lectura.

## Escenarios y requisitos

### US1 · Aviso de lectura perdida

- **FR-001** El reloj debe emitir una notificación local con sonido y vibración según sus ajustes cuando el seguimiento activo resuelva una ventana prevista sin admitir una lectura o detecte que llegó tarde. Si un despertar revela varias ventanas omitidas, se agrupan en un aviso. El aviso funciona con la pantalla de la app cerrada.
- **FR-002** Cada ventana evaluada debe generar como máximo un aviso. El alta sin lectura de referencia, la pausa voluntaria y la cancelación de una ventana no generan avisos. Tras recuperar una lectura, las pérdidas posteriores vuelven a avisar.
- **FR-003** La pantalla de seguimiento debe ofrecer «Activar avisos» cuando estén bloqueados. Denegar el permiso permite seguir leyendo el sensor.

### US2 · Confirmación del envío de la lectura visible

- **FR-004** Con Nightscout activo y una lectura visible, su estado aparece junto al valor. Distingue «Enviando», «Enviado», «Sin confirmar» y «Sin envío». Esto incluye la primera lectura, las lecturas periódicas y «BAJO» cuando tiene un valor publicable.
- **FR-005** Solo se muestra «Enviado» para la lectura exacta confirmada o deduplicada por el servidor con la configuración activa. Una respuesta tardía, un cambio de configuración o el éxito de una prueba de conexión no certifican la lectura visible.
- **FR-006** Al desactivar Nightscout se oculta el estado. Si se activa con una lectura ya visible, muestra «Sin envío» hasta que llegue una lectura publicable. El estado vive en memoria durante el proceso y se conserva al salir de la pantalla dentro de ese proceso.

## Criterios de éxito

- Con avisos permitidos, una ventana fallida genera un aviso en el momento en que el seguimiento determina la pérdida. Con dos ventanas fallidas consecutivas se emite un aviso por cada una. Con una lectura recibida a tiempo o una pausa voluntaria se emiten cero avisos nuevos.
- Para dos lecturas sucesivas, cada una muestra su propio estado. Un envío pendiente pasa a «Enviado» si se confirma o a «Sin confirmar» si falla o agota su plazo. La desactivación retira el indicador.

## Supuestos

La aplicación evalúa pérdidas a partir de la primera lectura admitida. El reloj aplica sus permisos, su volumen y su modo de silencio. El aviso describe la recepción y omite los valores de glucosa. La pantalla conserva la antigüedad de la última lectura.
