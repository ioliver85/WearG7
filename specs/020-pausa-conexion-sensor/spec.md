# Especificación de la funcionalidad Pausar y reanudar la conexión

**Creada** el 15 de noviembre de 2026  
**Estado** · Borrador  
**Solicitud** · Liberar temporalmente la conexión del reloj con el sensor para usarlo con la aplicación del móvil y recuperarla cuando el usuario decida.

## Escenarios de usuario y pruebas

### Historia 1 · Pasar del reloj al móvil (P1)

Como usuario de WearG7, quiero pausar el seguimiento desde la pantalla de glucosa para usar el sensor con el móvil.

**Prueba independiente** · Abrir la confirmación durante el seguimiento, cancelar y comprobar que siguen llegando lecturas. Volver a abrirla y confirmar. Repetir durante una reconexión.

1. **Dado** un seguimiento activo o en reconexión, **cuando** pulso «Pausar conexión» y confirmo con «Pausar conexión» en el diálogo, **entonces** WearG7 cancela las búsquedas y los intentos en curso y programados, cierra la conexión si existe y muestra «Conexión pausada» con «Reanudar conexión».
2. **Dada** una conexión pausada, **cuando** pasan varias ventanas, cierro y reabro la app o reinicio el reloj, **entonces** la pausa continúa hasta que elija reanudar.
3. **Dada** una pausa confirmada, **cuando** conecto el sensor con la app móvil en una configuración compatible, **entonces** verifico que el móvil recibe una lectura.

4. **Dado** el diálogo «¿Pausar la conexión con el sensor?», **mientras** está abierto, **entonces** WearG7 sigue recibiendo lecturas y realizando los intentos previstos. Si pulso «Cancelar» o cierro el diálogo, el seguimiento continúa.

### Historia 2 · Volver del móvil al reloj (P1)

Como usuario, quiero reanudar el seguimiento del mismo sensor conservando su emparejamiento.

**Prueba independiente** · Partir de la pausa, liberar el sensor desde el móvil y pulsar «Reanudar conexión».

1. **Dado** un sensor guardado, **cuando** pulso «Reanudar conexión», **entonces** WearG7 busca ese mismo sensor e indica «Reconectando». Al recibir una lectura nueva válida, la muestra y continúa el seguimiento periódico.
2. **Dado** que el sensor sigue ocupado o fuera de alcance, **cuando** reanudo, **entonces** puedo volver a pausar durante la reconexión. Si aparece un impedimento que requiere intervención, el reloj ofrece la acción de recuperación correspondiente.

3. **Dada** una conexión pausada, **cuando** el servicio de seguimiento no puede arrancar al pulsar «Reanudar conexión», **entonces** el reloj vuelve a «Conexión pausada», indica el fallo y permite reintentar con el mismo botón. La pausa sigue activa si se reabre la app.

### Casos límite

- WearG7 descarta las respuestas tardías de un intento cancelado. Las pulsaciones repetidas durante una transición producen una sola acción efectiva.
- Durante la pausa y la reconexión, la lectura anterior conserva su hora original y se identifica como desactualizada al alcanzar diez minutos. Si falta una lectura o una tendencia, el estado de conexión y el botón siguen visibles.

## Requisitos

### Requisitos funcionales

- **FR-001**. La pantalla de glucosa debe mostrar «Pausar conexión» durante el seguimiento y la reconexión. Al pulsarlo, debe preguntar «¿Pausar la conexión con el sensor?» y ofrecer «Cancelar» y «Pausar conexión». Mientras el diálogo esté abierto y al cancelarlo o cerrarlo, el seguimiento debe continuar. Solo la confirmación debe iniciar la pausa. El control pasa a «Reanudar conexión» cuando la pausa se ha completado.
- **FR-002**. Al pausar, WearG7 debe cancelar las búsquedas y los intentos activos y pendientes en primer y segundo plano, cerrar la conexión y descartar resultados tardíos de intentos cancelados. Debe confirmar «Conexión pausada» una vez liberada la conexión.
- **FR-003**. WearG7 debe mantener la pausa al apagar la pantalla, cerrar y reabrir la app o reiniciar el reloj. Solo una acción explícita de reanudación debe restaurar el seguimiento.
- **FR-004**. WearG7 debe conservar el emparejamiento y buscar el mismo sensor al reanudar. Mientras el emparejamiento siga siendo válido, WearG7 debe reutilizarlo sin que el usuario vuelva a introducir el código.
- **FR-005**. El reloj debe distinguir pausa voluntaria, reconexión e impedimentos que requieren intervención. Debe volver al seguimiento normal al recibir una lectura nueva válida. Si falla el arranque del servicio al reanudar, debe restaurar la pausa persistida, mostrar el motivo y permitir reintentar con «Reanudar conexión».
- **FR-006**. Durante la pausa y la reconexión, la pantalla debe conservar la última lectura disponible con su antigüedad y tendencia cuando existan. A partir de diez minutos, debe marcarla como desactualizada.
- **FR-007**. Las pulsaciones repetidas deben producir una sola transición efectiva por acción, con un máximo de un seguimiento activo.

### Entidades principales

- **Estado de pausa** · Preferencia local del reloj asociada al seguimiento del sensor guardado. Persiste hasta que el usuario reanuda.
- **Última lectura disponible** · Lectura válida que el reloj puede mostrar con su antigüedad y la tendencia disponible.

## Criterios de éxito

### Resultados medibles

- **SC-001**. Una pulsación abre la confirmación de pausa y la segunda, en «Pausar conexión», inicia la pausa. Abrir y cancelar el diálogo produce cero interrupciones del seguimiento. Reanudar requiere una pulsación desde el estado pausado.
- **SC-002**. Se observan cero búsquedas o conexiones de WearG7 en tres ventanas consecutivas del sensor durante la pausa. La comprobación se realiza con la pantalla apagada y se repite después de reabrir la app y de reiniciar el reloj.
- **SC-003**. Con reloj, móvil y sensor compatibles, el móvil recibe al menos una lectura durante la pausa. Tras liberar el sensor desde el móvil y reanudar, el reloj recibe dos lecturas nuevas consecutivas sin volver a introducir el código.
- **SC-004**. En la prueba de pausa durante una reconexión y de pulsaciones repetidas se observan cero lecturas admitidas desde intentos cancelados y como máximo un seguimiento activo.

## Supuestos

- El usuario gestiona la conexión y la liberación del sensor desde su aplicación móvil. WearG7 controla el seguimiento del reloj. El momento de la primera lectura tras reanudar depende de cuándo esté disponible el sensor.
- La pausa es manual y dura hasta que el usuario reanuda. La última lectura se muestra cuando sigue disponible con el almacenamiento actual.
- El código actual mantiene el seguimiento con la pantalla cerrada y muestra «Reconectando» durante la recuperación. Las pruebas cubren la cancelación de intentos en espera y en curso. La pantalla ofrece acciones de recuperación y esta especificación añade el control de pausa y reanudación.
- La alternancia entre reloj y móvil queda pendiente de comprobar con dispositivos físicos.
