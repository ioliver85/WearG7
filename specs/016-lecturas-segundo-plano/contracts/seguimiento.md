# Contrato de seguimiento en el reloj

## Entrada y reentrada

| Situación | Resultado observable |
| --- | --- |
| Conexión inicial en curso | WearG7 muestra el flujo inicial. El seguimiento arranca automáticamente después de la primera lectura válida mostrada y la limpieza de la conexión inicial. El indicador externo aparece cuando Android permite mostrar la notificación. |
| Activación impedida | La lectura disponible permanece visible. WearG7 explica el impedimento y presenta la acción aplicable, como abrir ajustes o iniciar manualmente cuando se resuelva. |
| Salir, apagar pantalla o volver | El seguimiento activo continúa. La pantalla al volver muestra la última lectura admitida, su tendencia disponible, su antigüedad y la fase actual. |
| Corte breve | Se muestra recuperación al volver, con la antigüedad original hasta recibir una nueva lectura válida. |
| Límite agotado | Se muestra seguimiento detenido, con motivo y opción de recuperación manual. |
| Terminación del proceso | Al volver se presenta el flujo de inicio. Una orden residual no crea una sesión. |

## Indicador y detención

- Indicador local y silencioso, con texto genérico en español. WearG7 y su notificación muestran el estado sin un control para detener el seguimiento.
- El contenido, sus extras y los diagnósticos excluyen glucosa, tendencia, código de emparejamiento e identificadores del sensor. El identificador opaco de sesión solo correlaciona una orden con su ejecución.
- Cuando termina el seguimiento, se retira el indicador tras la limpieza y se conserva la lectura disponible en la pantalla mientras viva el proceso.
- No se admite una nueva adquisición mientras la anterior esté limpiando sus recursos. Los impedimentos terminales muestran un motivo y el paso manual disponible.
