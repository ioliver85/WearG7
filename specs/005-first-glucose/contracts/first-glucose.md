# Contrato de primera glucosa — Perfil local NEXT-03/1

Este contrato define el subconjunto admitido por WearG7. No es especificación oficial Dexcom ni prueba de interoperabilidad. Fuentes P1..P4 y razones en [research.md](../research.md).

## Canal y ventana

- Servicio principal y ControlData existentes en G7GattUuids; ControlData=F8083534-849E-531C-C594-30F1F86A4EA5.
- Control requiere WRITE(0x08)|NOTIFY(0x10), CCCD2902 y suscripción0100 confirmada. No usar INDICATE como sustituto automático.
- Tras guardado confirmado: iniciar deadline, habilitar consumidor lógico antes de operaciones y preparar CCCD. Datos durante preparación no son respuesta acreditada y no pueden producir éxito.
- Antes de invocar escritura de solicitud4E abrir ventana de respuesta y fijar ordinal local de inicio. Admitir respuesta síncrona durante write de un adaptador real, pero no declarar Received hasta confirmar callback exitoso de escritura; conservar como máximo un candidato pendiente y comprobar deadline/cancelación al resolverlo. Un callback fallido invalida candidato. Si vence antes de confirmar, no hay éxito.
- Presentar resultado en<=1s desde max(tRecepciónCompleta,tConfirmaciónExitosa), con timestamps monotónicos de callback. Ambos hitos y la decisión de admisión deben preceder al deadline. Antes de confirmar no hay éxito visible; fallo o confirmación tardía descarta candidato. La edad incluye todo el tiempo transcurrido desde la recepción original.
- Escribir una sola solicitud byte4E con respuesta GATT. No renovar plazo, no enviar backfill ni comandos adicionales sin contrato.
- Los 120s incluyen preparación/solicitud. Se mide recepción y edad en callback, y también se exige intento activo al decidir éxito. Un mensaje tras terminal o de otra sesión queda excluido.

## Formato de19 bytes del perfil

Enteros little endian; valores con signo según tabla. Longitudes distintas de19 no se truncan ni ensamblan; se identifican como no admitidas y no producen glucosa. Esto restringe fuentes que admiten >=19; no se deduce CRC ni framing nuevo.

| Offset | Tamaño | Interpretación |
| --- | --- | --- |
| 0 | 1 | Opcode4E |
| 1 | 1 | statusRaw, opaco salvo restricción local0 |
| 2 | 4 | sensorSeconds int32 no negativo, segundos desde inicio |
| 6 | 2 | sequence uint16 para orden/dedupe en sesión |
| 8 | 2 | Campo no interpretado, no usar como edad/flags |
| 10 | 2 | ageSeconds uint16, segundos |
| 12 | 2 | glucoseMgDl=word &0x0FFF; displayOnlyBits=word ushr12 |
| 14 | 1 | state int8; estado06 admitido para valor |
| 15 | 1 | trend int8/10 mg/dL/min;0x7F no disponible |
| 16 | 2 | Predicción10bits, no se expone ni usa para reemplazar glucosa |
| 18 | 1 | info opaco; no es displayOnly |

## Tabla de admisión

Evaluación ordenada: procedencia/ventana -> estructura -> status/state -> flags/valor/tiempo -> edad/orden -> terminal.

| Condición | Resultado |
| --- | --- |
| Sesión ajena, generación vieja, ventana cerrada o terminal | Ignorar sin actualizar dato ni plazo |
| Overflow o pérdida de capacidad para continuar | Error terminal tipado |
| Canal distinto de control en fase lectura | No interpretar como EGV; descartar de forma acotada, conservando políticas auth de su propia fase |
| Longitud!=19 u opcode!=4E | Mensaje no admitido; seguir esperando sin reiniciar plazo |
| status!=0 | Estado no interpretable, sin número nuevo; seguir esperando |
| status0/state02 | Aviso «Sensor en calentamiento», sin número nuevo; no éxito |
| status0/state distinto06/02, incluido07 | Estado no admitido por este perfil; sin glucosa nueva |
| status0/state06 con displayOnlyBits!=0 | No apta para primera lectura de este perfil; sin éxito |
| Glucosa fuera39..501 | Rechazo de valor del perfil, no sustituir por límite ni dato previo |
| sensorSeconds<0 o ageSeconds>sensorSeconds | Tiempo no admitido; no actual |
| Mismo identificador de medición/duplicado o medición anterior | No sustituir ni rejuvenecer |
| Edad válida>=600s | Candidato antiguo con advertencia, continuar espera |
| Edad válida<600s, escritura confirmada e intento activo | Received atómico; detener recepción y cerrar GATT |

status0 no demuestra por sí solo validez, y39..501 es un filtro observado de referencia, no rango terapéutico. Estado06 procede de la interpretación xDrip; el perfil añade restricciones locales explícitas. info y campo8 no reciben significados inventados. No usar un campo opaco para afirmar integridad.

El orden sigue la tabla siguiente dentro de una sesión; m=sensorSeconds-ageSeconds y s=sequence, comparados con el último candidato admitido. La primera lectura estructural y semánticamente admitida fija la referencia, aunque sea antigua. Solo un candidato posterior admitido la sustituye; descartes y avisos no cambian referencia ni edad.

| Comparación con la referencia | Clasificación y acción |
| --- | --- |
| m igual y s igual | Duplicado; ignorar sin refrescar edad |
| m mayor y s mayor | Posterior; puede sustituir al candidato si supera las restantes validaciones |
| m menor o igual y s menor o igual, con alguno menor | Antiguo; ignorar |
| m mayor y s menor o igual | Contradicción, incluido wrap/reset ambiguo; no interpretable, ignorar |
| m menor o igual y s mayor | Contradicción; no interpretable, ignorar |

Las comparaciones de s son enteras ordinarias uint16, nunca modulares. Así un salto65535->0 no se acepta automáticamente ni se usa para recalcular la referencia. Requiere otro intento/sesión; en esta espera continúa hasta el límite sin renovar plazo. Al recibir un aviso de estado sin lectura puede conservarse candidato previo únicamente identificado como dato anterior, nunca atribuir su valor al aviso nuevo.

## Casos de prueba del contrato

- Longitudes0..18,19,20,38; opcode ajeno;19 válido sintético con todos los campos fijados por un constructor independiente.
- age2 implica2 segundos; age599/600/601; alta cola no reduce edad. Edad superior a sensorSeconds se rechaza.
- Nibble alto!=0 con info0 rechaza; nibble0 con info1 no cambia displayOnly. Predicción con bits altos no altera glucosa/validez.
- status0 y no0; states02/06/07/desconocido; glucosa38/39/501/502; trend127 y valores con signo.
- Duplicados, cambio de secuencia sin nueva medición, anterior fuera de orden, reset/wrap ambiguo y sesión anterior.
- Respuesta durante escritura, antes de ventana, callback fallido, llegada al deadline, cancelación simultánea y overflow.
- Fixture sintético positivo con state06 y status0; los tests antiguos con state05 no pueden contar como prueba de admisión.
