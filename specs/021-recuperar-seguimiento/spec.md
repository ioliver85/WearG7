# Especificación de la funcionalidad Recuperar el seguimiento tras reinicio

**Rama de trabajo** · main  
**Creada** · 2026-11-15  
**Estado** · Borrador  
**Solicitud** · Recuperar el seguimiento automático del sensor guardado tras reiniciar el reloj o perder el proceso, respetando la pausa voluntaria.

## Escenarios de usuario y pruebas

### Historia 1 — Recuperar el seguimiento activo (P1)

Como usuario que dejó el seguimiento activo, quiero volver a recibir lecturas tras un reinicio o cierre involuntario sin abrir WearG7 ni volver a introducir el código.

**Prueba independiente** · Con el sensor al alcance, reiniciar el reloj y esperar con WearG7 cerrada. Repetir provocando la pérdida involuntaria del proceso.

1. **Dado** un seguimiento activo o en reconexión, **cuando** se reinicia el reloj o se pierde el proceso, **entonces** WearG7 recupera el mismo sensor al volver a estar disponible, utilizando el emparejamiento vigente.
2. **Dada** una recuperación en curso, **cuando** se abre WearG7, **entonces** muestra «Reconectando» hasta admitir una lectura nueva válida, o indica qué acción requiere intervención. Abrir la app mantiene un único seguimiento.

### Historia 2 — Respetar la pausa voluntaria (P1)

Como usuario que pausó WearG7 para usar el sensor con el móvil, quiero que la pausa se mantenga tras reiniciar el reloj o perder el proceso.

**Prueba independiente** · Confirmar la pausa, reiniciar el reloj y observar tres ventanas. Repetir tras perder el proceso y reabrir WearG7.

1. **Dada** una pausa confirmada, **cuando** se reinicia el reloj, se pierde el proceso o se vuelve a abrir WearG7, **entonces** sigue en «Conexión pausada» y el reloj permanece sin buscar ni conectar el sensor.
2. **Dada** una pausa confirmada, **cuando** el usuario pulsa «Reanudar conexión», **entonces** WearG7 intenta recuperar el mismo sensor. Si falla el inicio, conserva la pausa y permite reintentar.

### Casos límite

- Ante ausencia temporal del sensor, reintentar en ventanas posteriores y liberar recursos entre intentos.
- Ante permisos revocados, Bluetooth desactivado o emparejamiento inválido, ofrecer la acción correspondiente al consultar WearG7. Si solo falta activar Bluetooth, conservar la espera y recuperar automáticamente el seguimiento activo al activarlo con WearG7 cerrada.
- Si el estado guardado falta o es ilegible, o se retiró el sensor asociado, esperar una conexión explícita.
- Tras usar «Forzar detención», aplicar el estado guardado cuando el usuario vuelva a abrir WearG7.

## Requisitos

### Requisitos funcionales

- **FR-001** · Guardar localmente si el seguimiento asociado al sensor está activo o pausado. La reconexión cuenta como seguimiento activo. El estado persiste tras reinicios y pérdidas de proceso y se elimina al retirar o sustituir el sensor.
- **FR-002** · Recuperar automáticamente el seguimiento activo una vez que el reloj permita ejecutar WearG7 y se cumplan los requisitos de seguimiento. Usar el mismo sensor y el emparejamiento vigente sin pedir el código. Si Bluetooth está apagado al arrancar o durante el seguimiento, continuar automáticamente al activarlo, aunque WearG7 siga cerrada. Una pausa confirmada impide esta recuperación.
- **FR-003** · Dar prioridad a la pausa confirmada y conservarla hasta que se inicie correctamente una reanudación explícita.
- **FR-004** · Mantener como máximo un seguimiento. Cancelar los intentos al pausar o retirar o sustituir el sensor, liberar sus recursos y descartar sus resultados tardíos.
- **FR-005** · Usar reintentos acotados por ventanas ante una interrupción temporal. Suspender los intentos que requieren intervención e indicar el motivo y la acción disponible.
- **FR-006** · Mostrar «Reconectando» hasta recibir una lectura nueva válida, o el impedimento que requiera intervención. Si queda una lectura anterior disponible, conservar su hora y marcarla como desactualizada a partir de diez minutos. Si falta, indicar que se espera una lectura.
- **FR-007** · Limitar la nueva persistencia al estado del seguimiento y su asociación con el sensor guardado. Mantener la protección de las credenciales.

### Entidades principales

- **Estado del seguimiento** · Intención guardada de seguir el sensor o mantenerlo en pausa.
- **Sensor guardado** · Sensor asociado al emparejamiento que se usa al recuperar el seguimiento.
- **Lectura recuperada** · Medición nueva válida del mismo sensor que confirma la recuperación.

## Criterios de éxito

### Resultados medibles

- **SC-001** · Tras reiniciar el reloj y, en una prueba independiente, tras perder involuntariamente el proceso, recibir una lectura nueva dentro de las dos primeras ventanas completas una vez disponibles los requisitos. Confirmar otra lectura en la ventana siguiente. Completar ambas pruebas sin abrir WearG7 ni introducir el código.
- **SC-002** · Con la pausa confirmada, observar cero búsquedas y conexiones de WearG7 durante tres ventanas tras el reinicio. Repetir tras perder el proceso y reabrir la app. Verificar que solo la reanudación explícita inicia intentos y que un fallo de inicio conserva la pausa.
- **SC-003** · Perder el proceso con el sensor fuera de alcance durante tres ventanas. Tras devolverlo al alcance, recibir una lectura en las dos primeras ventanas completas. Comprobar que el estado distingue la espera de una lectura nueva.
- **SC-004** · Abrir WearG7 durante la recuperación y observar como máximo un seguimiento. Pausar durante un intento y verificar que se liberan sus recursos y se admiten cero resultados tardíos tras la confirmación.
- **SC-005** · En dos ejecuciones con el emparejamiento vigente, reiniciar con Bluetooth desactivado. En la primera, activarlo desde los ajustes del reloj manteniendo WearG7 cerrada y recibir una lectura nueva dentro de las dos primeras ventanas completas elegibles. En la segunda, abrir WearG7 mientras Bluetooth sigue apagado y comprobar que muestra el motivo y ofrece activarlo. Repetir la activación con pausa confirmada y verificar cero búsquedas o conexiones durante tres ventanas.

## Supuestos

- La recuperación amplía el inicio manual tras reinicio de [seguimiento en segundo plano](../016-lecturas-segundo-plano/spec.md) y [reconexión automática](../019-reconexion-automatica/spec.md). Se aplica la [pausa voluntaria](../020-pausa-conexion-sensor/spec.md), cuya alternancia con el móvil requiere validación física.
- El objetivo inicial es Pixel Watch 3 con un G7 emparejado. El plazo se mide desde que el reloj permite ejecutar WearG7, incluido el primer desbloqueo si se requiere, y con permisos, Bluetooth y sensor disponibles.
- «Forzar detención», el borrado de datos y la desinstalación quedan fuera de la recuperación automática. El historial persistente de lecturas queda fuera del alcance.
