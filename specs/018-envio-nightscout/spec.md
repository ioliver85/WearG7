# Especificación de funcionalidad — Envío de glucosa a Nightscout

**Rama de trabajo** — `main`  
**Creada** — 2026-11-12  
**Estado** — Borrador  
**Solicitud** — Enviar las nuevas mediciones del sensor desde WearG7 a Nightscout y ofrecer ajustes y una prueba de conexión en el reloj.

## Escenarios de usuario y pruebas

### Historia 1 — Recibir las mediciones en Nightscout (P1)

Como usuario de WearG7, quiero que mi instancia de Nightscout reciba automáticamente cada nueva medición válida para consultarla allí.

**Prueba independiente** — Con la integración habilitada, comprobar en Nightscout el valor y la hora de una lectura inicial y dos periódicas, incluida una recibida con la pantalla apagada.

1. Con red disponible, cada nueva lectura admitida aparece en Nightscout en mg/dL y con la hora estimada de medición.
2. Para una lectura admitida que se muestra como «BAJO», Nightscout recibe el valor original y el reloj sigue mostrando «BAJO».
3. WearG7 excluye las lecturas rechazadas y los eventos de presentación. Suprime las lecturas repetidas mientras el proceso conserva el marcador y puede reconocer la continuidad del mismo sensor.
4. Si Nightscout no responde o rechaza el envío, la lectura sigue disponible localmente. Al recuperar la conexión, se envía la siguiente lectura nueva.

### Historia 2 — Configurar Nightscout desde el reloj (P1)

Como usuario, quiero elegir el destino y guardar la credencial, así como detener el envío desde WearG7.

**Prueba independiente** — Guardar los ajustes, volver a abrir la app, desactivar y borrar la configuración.

1. La integración empieza desactivada. El apartado «Nightscout» permite guardar una URL y un token de acceso y habilitar el envío con los dos campos completos.
2. Al reabrir WearG7, el destino y el estado de activación persisten y el token queda oculto.
3. Al cambiar el destino, los nuevos intentos usan los ajustes guardados vigentes. Desactivar detiene los envíos nuevos. Borrar elimina el destino y el token guardados y desactiva el envío.

### Historia 3 — Probar la conexión (P1)

Como usuario, quiero saber si los datos que acabo de introducir permiten a WearG7 enviar glucosa a Nightscout.

**Prueba independiente** — Probar una instancia con lectura pública y usar un token de escritura, uno de solo lectura y uno inválido. Comparar el historial antes y después.

1. «Probar conexión» comprueba los datos introducidos incluso antes de guardarlos y con la integración desactivada. Muestra progreso y resultado.
2. Se confirma el éxito al comprobar el destino, la autenticación y el permiso para guardar mediciones. El historial de glucosa queda intacto.
3. Con datos incorrectos, problemas de red o permisos insuficientes, se indica qué revisar. Una respuesta que no permita comprobar el permiso produce un resultado sin confirmar.

### Casos límite

- Una URL mal formada, sin HTTPS o con credenciales incrustadas se rechaza antes de conectar.
- Activar el envío con una lectura visible hace que la primera lectura enviada sea la siguiente que se admita.
- Un corte durante el envío puede dejar el resultado remoto indeterminado. El intento termina dentro del plazo y WearG7 continúa con la siguiente medición.

## Requisitos

### Requisitos funcionales

- **FR-001** — Ofrecer un apartado «Nightscout» con URL base HTTPS, token, controles para guardar, activar, desactivar y borrar, y un botón «Probar conexión». Validar los campos antes de activar.
- **FR-002** — Conservar los ajustes guardados al reiniciar. Mantener el token oculto en pantalla y cifrado en el reloj. Borrar los ajustes debe eliminar el token y desactivar el envío.
- **FR-003** — Con la integración activa, intentar enviar una vez cada nueva lectura admitida, tanto inicial como periódica, incluida la recibida en segundo plano. Conservar su valor original en mg/dL y hora estimada de medición. WearG7 excluye las lecturas rechazadas y los eventos de presentación. Suprime las lecturas repetidas mientras el proceso conserva el marcador y puede reconocer la continuidad del mismo sensor.
- **FR-004** — Enviar exclusivamente a la instancia configurada el valor, la hora y los metadatos imprescindibles para registrar la medición. El flujo es unidireccional y excluye la importación, los tratamientos y el envío de identificadores o credenciales del sensor.
- **FR-005** — Probar los datos introducidos y comprobar autenticación y permiso para guardar mediciones sin escribir en el historial, guardar ajustes ni activar el envío. Mostrar el progreso y distinguir URL inválida, destino inaccesible, destino incompatible, token rechazado, permiso insuficiente y éxito confirmado.
- **FR-006** — Terminar cada intento de envío o prueba en un máximo de 15 segundos. La adquisición y la presentación local deben continuar durante el envío y si este falla. Limitar los diagnósticos a categorías de resultado y excluir valores de glucosa, credenciales, URL completa y respuestas del servidor.
- **FR-007** — Liberar la copia usada para transmitir la medición al acabar el intento. La integración opera sin cola persistente, reintentos ni recuperación de ventanas anteriores. Las copias recibidas se rigen por la retención de Nightscout.

### Entidades principales

- **Configuración de Nightscout** — Destino, token y estado de activación.
- **Medición exportada** — Nueva lectura admitida del sensor con su valor original y hora estimada.
- **Resultado de la prueba** — Estado de la comprobación de acceso y permiso para guardar mediciones.

## Criterios de éxito

### Resultados medibles

- **SC-001** — Con red disponible y servidor operativo, tres lecturas admitidas consecutivas aparecen una vez cada una en Nightscout en un máximo de 15 segundos desde su admisión, con su valor y hora correctos. La serie incluye una recepción con la pantalla apagada.
- **SC-002** — Las pruebas con token de escritura, inválido y de solo lectura informan respectivamente de acceso confirmado, token rechazado y permiso insuficiente en un máximo de 15 segundos, con cero entradas de prueba.
- **SC-003** — Al reabrir WearG7 se conserva el estado elegido. Después de desactivar o borrar, las siguientes dos lecturas se muestran en el reloj y generan cero intentos de envío.
- **SC-004** — Durante dos lecturas con Nightscout inaccesible, ambas siguen el flujo habitual en el reloj. Al restablecer el acceso se envía la siguiente lectura, sin recuperar las dos anteriores.

## Supuestos

- La primera versión usa un token de Nightscout con permiso para guardar mediciones y una instancia accesible desde el reloj mediante HTTPS. El plan concretará las versiones compatibles con la comprobación de permisos sin escritura. [Documentación oficial de Nightscout](https://nightscout.github.io/nightscout/security/)
- Se adopta un solo intento por lectura para mantener sencillo el envío.
- El código actual admite lecturas iniciales y periódicas. El modelo de lectura admitida conserva «BAJO» como categoría. El valor numérico original está disponible antes de esa conversión. Exportar ese valor es un requisito nuevo.
- Queda pendiente validar la recepción con la pantalla apagada y el envío a una instancia compatible desde un reloj físico.
