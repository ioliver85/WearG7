# Especificación de lecturas en segundo plano y con pantalla apagada

**Rama de trabajo** `main`  
**Fecha** 2026-11-11  
**Estado** Borrador  
**Entrada** Mantener las lecturas periódicas al ocultar WearG7 o apagar la pantalla, con recuperación acotada y control del consumo.

## Escenarios de usuario y pruebas

### Comportamiento observado

El seguimiento visible busca una lectura aproximadamente cada cinco minutos. Al ocultar la app se detiene el seguimiento ordinario. Una recuperación ya en curso puede seguir buscando sin plazo al ocultarla, pero al recuperar una lectura se detiene cuando vuelve a la espera. Tras la detención, reabrir la app requiere iniciar la conexión de nuevo. El servicio declarado carece de lógica de seguimiento. La evidencia física acredita una actualización posterior. La aceptación de tres ventanas consecutivas y la recuperación con la versión actual siguen pendientes. [Validación de 013](../013-periodic-glucose-update/validation.md)

### Historia 1 — Consultar la última lectura al volver (P1)

Como usuario, quiero que el reloj siga recibiendo glucosa mientras uso otra pantalla o dejo el reloj en reposo, para consultar la última medición disponible al volver.

**Prioridad** Es el flujo principal de uso diario.

**Prueba independiente** Obtener una primera lectura, salir de WearG7 durante tres ventanas y repetir con la pantalla apagada.

1. Con seguimiento activo y sensor disponible, al ocultar WearG7 o apagar la pantalla se reciben nuevas mediciones sin interacción. (FR-001)
2. Al volver, aparece la última lectura disponible con su tendencia, antigüedad y estado de seguimiento. Abrir y ocultar la app repetidamente conserva la misma sesión. (FR-002, FR-003)
3. Ante datos repetidos, anteriores, inválidos o de otro sensor, la antigüedad sigue avanzando desde la última medición válida. (FR-003)

### Historia 2 — Recuperar un corte de señal (P2)

Como usuario, quiero que el reloj intente recuperar el sensor durante un corte breve y me indique cuándo debo intervenir.

**Prioridad** Permite superar interrupciones breves y limita el consumo si el sensor sigue ausente.

**Prueba independiente** Provocar un corte con pantalla apagada. En una ejecución, devolver el sensor antes de agotar el presupuesto de recuperación. En otra, mantenerlo ausente.

1. Durante el corte se conserva la última lectura con su antigüedad y se indica que se está recuperando el seguimiento. Una lectura válida posterior del mismo sensor dentro del presupuesto restablece la cadencia. (FR-003, FR-004)
2. Al agotar el presupuesto o surgir un impedimento que requiera intervención, cesa la búsqueda. Al volver se muestra el estado detenido con el motivo y la acción disponible. (FR-004, FR-005, FR-006)

### Historia 3 — Consultar el estado del seguimiento y medir su consumo (P2)

Como usuario, quiero saber cuándo WearG7 sigue activo y reconocer si se interrumpió.

**Prioridad** Permite distinguir una sesión activa de una interrumpida y comprobar su consumo.

**Prueba independiente** Provocar una pérdida de Bluetooth durante la espera y durante la recuperación. En una prueba aparte, comparar el consumo de una sesión prolongada con seguimiento activo y otra con el seguimiento detenido.

1. Mientras el seguimiento está activo, el reloj muestra un indicador cuando el sistema permite mostrar la notificación. El indicador externo muestra únicamente el estado general. (FR-006)
2. Al perder Bluetooth, cesa la actividad pendiente. Si se vuelve a abrir WearG7 en la misma ejecución, aparece el estado detenido y la lectura conserva su antigüedad. (FR-003, FR-006)
3. Entre ventanas, el reloj puede permanecer en reposo mientras escucha anuncios BLE filtrados sin encender la pantalla. (FR-007)

### Casos límite

- Volver a WearG7 durante una adquisición muestra el estado de esa sesión. Las respuestas tardías de una sesión detenida se descartan aunque ya se haya iniciado otra.
- Si se pierde un permiso, se desactiva Bluetooth o una restricción del reloj impide continuar, el seguimiento termina e informa del impedimento.
- Tras cierre del proceso, cierre forzado o reinicio del reloj, el usuario vuelve a iniciar el seguimiento de forma explícita.
- Si la antigüedad es indeterminable, se indica como desconocida.

## Requisitos

### Requisitos funcionales

- **FR-001** — Tras completar la conexión inicial y mostrar una primera lectura válida, mantener el seguimiento del mismo sensor al ocultar la app o apagar la pantalla, también con ambas condiciones a la vez. Iniciar el seguimiento automáticamente tras la primera lectura, con los permisos necesarios para adquirir datos. La autorización de notificaciones del sistema no condiciona la recepción. Buscar la siguiente medición alrededor de los cinco minutos desde la última válida.
- **FR-002** — Mantener como máximo un seguimiento activo y una adquisición en curso. Al volver a la app, mostrar el estado y la última lectura de esa sesión.
- **FR-003** — Reemplazar la última lectura únicamente por una medición válida posterior del sensor seleccionado. Mostrar juntos el valor en mg/dL, la tendencia cuando esté disponible y la antigüedad de esa medición. Indicar que está desactualizada desde los diez minutos cumplidos o que su antigüedad es desconocida cuando no se pueda determinar. Durante un corte y tras detener, conservar la lectura disponible en la ejecución actual con su tiempo original.
- **FR-004** — Después de fallar una adquisición programada, recuperar únicamente el mismo sensor con un máximo de tres intentos adicionales y diez minutos en total desde el fallo, incluidas las pausas y cualquier intento en curso. Separar los intentos con pausas y reservar el último para la siguiente ventana estimada si cabe en el plazo. Si se agota cualquiera de los límites sin lectura nueva, detener y ofrecer recuperación manual. Una lectura posterior válida restablece la cadencia y el presupuesto. El plazo incluye el tiempo en suspensión. Si vence durante un intento, el escaneo debe cesar y la conexión de ese intento debe cerrarse dentro del plazo. Toda lectura recibida a partir del vencimiento se descarta.
- **FR-005** — Detener ante permisos revocados, Bluetooth desactivado, restricciones del reloj que impidan continuar, error no recuperable o guardado de emparejamiento sin resolver. Indicar el motivo y el paso manual disponible. Activar el seguimiento únicamente después de que el flujo vigente complete la conexión y validación iniciales.
- **FR-006** — Indicar el estado activo en WearG7 y en la notificación cuando el sistema la muestre. El seguimiento no tiene un interruptor ni una acción de detención manual en WearG7 o su notificación. Mantener el indicador externo libre de glucosa e identificadores del sensor. Detener cancela esperas, búsquedas y conexiones del seguimiento, libera sus recursos e impide publicar resultados tardíos. Una sesión detenida requiere una acción explícita para volver a iniciarse.
- **FR-007** — Permitir la escucha BLE filtrada entre ventanas para iniciar la adquisición en reposo al recibir el anuncio del sensor. Evitar encendidos de pantalla provocados por el seguimiento y cumplir el presupuesto de batería de SC-005.

### Entidades principales

- **Lectura validada** — Valor de glucosa, tendencia opcional y tiempo de medición del sensor seleccionado.
- **Seguimiento** — Sesión asociada al sensor seleccionado, con su última lectura, estado de adquisición o recuperación y motivo de detención cuando proceda.

## Criterios de éxito

### Resultados medibles

- **SC-001** — En reloj y sensor reales, recibir una medición válida nueva en cada una de tres ventanas consecutivas sin intervención. Hacer una prueba con otra pantalla visible y otra con la pantalla apagada. Al volver, la última medición está disponible sin iniciar otra conexión.
- **SC-002** — En una prueba de corte breve, recuperar una lectura válida del mismo sensor dentro de los límites y recibir otra en la ventana siguiente. En una prueba con el sensor ausente, detener al agotar tres intentos adicionales o diez minutos desde el fallo, lo que ocurra primero. Hacer coincidir el vencimiento con un intento en curso con la pantalla apagada. Registrar por separado el vencimiento, el cese efectivo del escaneo y el cierre de la conexión, cuando exista. Si el reposo retrasa la liberación más allá del plazo o impide verificarla, SC-002 queda pendiente de aceptación.
- **SC-003** — Al desactivar Bluetooth durante la espera y durante la recuperación, observar cero adquisiciones nuevas y cero resultados tardíos durante las dos ventanas siguientes, incluso tras reabrir la app.
- **SC-004** — Al cumplirse diez minutos desde la última medición sin una válida posterior, mostrarla como desactualizada. El usuario puede identificar si sigue activo o está detenido. Con las notificaciones denegadas, comprobar que la adquisición continúa.
- **SC-005** — Comparar dos sesiones de ocho horas con el mismo reloj, versión y ajustes, pantalla apagada y condiciones comparables de carga, señal y uso. Con el seguimiento activo y el sensor disponible, el descenso de batería debe superar en como máximo diez puntos porcentuales al de la sesión con seguimiento detenido. La sesión activa debe completar al menos el 95 % de las ventanas previstas con una medición válida nueva. Fijar el inicio y el fin antes de la prueba, mantener el sensor al alcance y contar como perdida cada ventana sin lectura nueva, incluidas las omitidas durante el reposo. Para 96 ventanas previstas se requieren al menos 92 completadas. Registrar ventanas previstas, completadas y perdidas, batería inicial y final de ambas sesiones y condiciones de prueba.

## Supuestos

- El inicio del seguimiento requiere la app visible, un sensor disponible y permisos vigentes. El reinicio automático tras la terminación del proceso o del reloj queda fuera de alcance.
- Los cinco minutos expresan la cadencia esperada. Las pruebas de continuidad se realizan en ventanas en que el sensor emite mediciones válidas.
- Para el seguimiento periódico se recuperan los límites anteriores de 013 de tres intentos adicionales y diez minutos. El umbral de consumo de SC-005 se adopta como objetivo inicial, pendiente de medición física.
- Las lecturas se mantienen en memoria durante la ejecución para mostrar la última disponible. El historial persistente, la exportación, las alertas clínicas y las decisiones terapéuticas quedan fuera de alcance.
