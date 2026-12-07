# Contrato de usuario — Seguimiento tras reinicio

| Situación | Estado y acción |
|---|---|
| Seguimiento activo y recuperación pendiente | «Reconectando». Mostrar que se espera lectura si falta y permitir «Pausar conexión». |
| Lectura nueva válida del sensor asociado | Seguimiento normal con valor y antigüedad. |
| Pausa confirmada tras arranque o reapertura | «Conexión pausada» con «Reanudar conexión». Cero búsquedas y conexiones de WearG7. |
| Fallo al iniciar una reanudación | «Conexión pausada» con el motivo y acción para reintentar o restaurar el requisito. |
| Bluetooth apagado con seguimiento activo y permisos concedidos | Mostrar el motivo y la acción para activarlo. Activarlo desde ajustes recupera el seguimiento con WearG7 cerrada. «Pausar conexión» cancela esa espera. |
| Permisos o almacenamiento impiden recuperar | Mostrar la causa y la acción pertinente al abrir WearG7. Reevaluar en primer plano al restaurar requisitos. Usar «Reintentar» con el emparejamiento vigente o «Editar código» cuando requiera emparejamiento. |
| Estado ausente, ilegible o asociación retirada | Ofrecer el inicio explícito. Si hay pausa heredada confirmada, conservar su acción de reanudación. |

Abrir o recrear WearG7 durante una recuperación muestra la misma sesión. La pantalla conserva la hora de cualquier lectura anterior que siga disponible y la marca como desactualizada a partir de diez minutos. Véase [modelo](../data-model.md).
