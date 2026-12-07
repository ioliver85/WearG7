# Especificación: Desemparejar sensor

**Creada**: 2026-11-23

**Estado**: Lista para implementar

## Escenarios y pruebas

### US1. Olvidar un sensor desde el reloj (P1)

La persona puede sustituir un sensor o dejar de usarlo definitivamente. Prueba independiente: con un sensor guardado, abrir «Desemparejar sensor», cancelar, volver a abrir y confirmar.

1. Con seguimiento activo, pausado o detenido, se ofrece «Desemparejar sensor». Cancelar o cerrar la confirmación conserva el estado y la lectura.
2. Confirmar retira la lectura de la pantalla, detiene el seguimiento y al terminar devuelve al formulario con el código vacío. Volver a abrir o reiniciar el reloj mantiene el formulario sin restaurar el seguimiento.
3. Desde el formulario se puede iniciar el alta del mismo sensor o de otro. Si el vínculo Bluetooth sigue presente, se puede abrir Bluetooth desde el resultado y olvidarlo allí.

### Casos límite

- Bluetooth apagado o sin permiso permite borrar el emparejamiento de la app.
- Una lectura o aviso tardío se descarta. Una solicitud repetida durante el trabajo no inicia otro borrado.
- Si falla la persistencia se ofrece reintentar. Un guardado de autenticación ya iniciado se resuelve antes de descartar su resultado.

## Requisitos

- **FR-001** Mostrar la acción para el sensor guardado y pedir confirmación explícita con opción de cancelar.
- **FR-002** Al confirmar, cerrar la conexión y dejar de buscar, reintentar, presentar o publicar nuevas lecturas del sensor. Retirar el aviso de lectura perdida si existe.
- **FR-003** Desactivar de forma persistente la recuperación y la pausa, descartar las credenciales reutilizables y el código en memoria. Dejar el formulario listo para un alta manual.
- **FR-004** Mostrar progreso y ofrecer reintento ante un fallo de guardado. Conservar los ajustes de Nightscout y las lecturas ya registradas en el servidor.
- **FR-005** Al terminar, explicar cómo retirar un vínculo Bluetooth del sistema si sigue presente y ofrecer acceso a los ajustes del reloj.

### Entidades

- **Emparejamiento guardado**. Credencial local y estado de seguimiento asociado.
- **Vínculo Bluetooth del reloj**. Asociación gestionada por el sistema operativo que puede seguir presente tras el borrado local.

## Criterios de éxito

- **SC-001** Dos pulsaciones desde la acción visible. Cancelar produce cero cambios.
- **SC-002** Cero lecturas nuevas del sensor anterior tras confirmar y cero intentos automáticos al reabrir, reiniciar o reactivar Bluetooth después de completar el borrado.
- **SC-003** El formulario vacío permite un nuevo alta tras el éxito. Un fallo de escritura muestra un reintento.

## Estado observado y alcance

La pausa conserva la credencial y permite reanudar. El reloj gestiona el vínculo Bluetooth del sistema desde sus ajustes. El borrado local y la comprobación con el sensor físico se validan por separado.
