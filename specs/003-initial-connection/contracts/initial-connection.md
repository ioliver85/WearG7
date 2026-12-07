# Contrato de conexión inicial — NEXT-01

Contrato previsto de interfaz y fronteras internas; no cambia UUID ni tramas. Referencias: [especificación](../spec.md), [modelo](../data-model.md), [plan](../plan.md).

## Interacción del usuario

- Área visible del código editable y accesible, teclado numérico, acción para terminar edición; control táctil de al menos 48 dp y contenido desplazable si no cabe.
- «Conectar sensor» inicia validación, solicita prerrequisito o lanza un único intento con cuatro cifras ASCII. Las pulsaciones durante actividad no se encolan.
- Durante actividad: etapa real y «Cancelar». Durante espera humana: explicación y acción, sin indicador indefinido de conexión.
- Tras error: causa y recuperación tipada, más «Editar código». Tras cancelación: entrada editable y opción de conectar. Las acciones de ajustes se abren solo por decisión del usuario; si el destino no existe se explica y se conserva salida.
- Copia mínima: «Buscando sensor», «Conectando», «Validando servicios», «Preparando autenticación», «Autenticando». «Clave local guardada» añade que la autenticación remota no está confirmada; no usar «Emparejado» como éxito local.

## Límites observables

| Etapa | Límite de producción | Resultado si falta respuesta |
| --- | --- | --- |
| Búsqueda | 12 s | No encontrado o único al finalizar ventana; ambiguo al detectar dos |
| Enlace | 15 s | Error de conexión y cierre |
| Descubrimiento | 10 s | Error de validación y cierre |
| Cada suscripción/escritura | 5 s | Error de preparación/comunicación y cierre |
| Respuesta del motor | 20 s | Error de autenticación y cierre |
| Total anterior a autenticación | 60 s activos | Error de plazo inicial y cierre |
| Cancelación/desconexión detectada | 2 s para recuperación | Sin estado ocupado ni recursos del intento |

El plazo global domina los individuales y usa tiempo monotónico. Prerrequisitos se resuelven antes de adquirir recursos o arrancar el presupuesto. No hay selección interactiva en esta versión. El supervisor global permanece activo hasta aceptar StartingJPake desde el motor preparado, incluido el intervalo posterior a las suscripciones. Comprobar el plazo y aceptar el hito comparten exclusión con el vencimiento; si el plazo ya venció, prevalece InitialDeadline y se cancela/cierra el intento. Aceptar el hito desarma solo el temporizador inicial, sin cancelar el motor; continúan escrituras/CCCD de 5 s y recepción de 20 s.

## Fronteras internas previstas

- Búsqueda: recibe política temporal y devuelve NotFound/Unique/Ambiguous o fallo tipado; detiene scan en toda salida, incluso startScan fallido o excepción de permisos. Candidatos no exponen direcciones a UI/logs.
- Conexión: recibe candidato y publica progreso real de enlace/servicios. Devuelve sesión con propietario definido o error tipado; una cancelación durante entrega libera el recurso.
- Sesión: prepara las dos suscripciones actuales; conserva G7Transport.write/notifications y payloadSize existente. Una sola operación de escritura/descriptor activa; valida objetivo y GATT en callbacks. Devuelve fallo inmediato si Android rechaza inicio.
- Desconexión: señal terminal independiente de notificaciones, observable por máquina y motor; resuelve pendientes y cancela receptor. No se espera 20 s para enterarse de un cierre ya observado.
- Cierre: idempotente, sin esperar confirmación remota; retira temporizadores, referencias y pendientes; intenta disconnect y garantiza intento de close aunque falle el primero. Un error de limpieza no oculta la causa inicial.
- Resultado/publicación: un id por intento y una transición terminal por sesión; guardia de id al publicar. AuthenticationStarted es un hito único, distinto del cierre final del Job.

## Compatibilidad y datos

Conservar filtro AdvertisingService y conjunto RequiredCharacteristics de G7GattUuids; validar propiedades y CCCD del canal de autenticación sin redefinir las tramas. Mantener escrituras actuales con respuesta y preferencia de indicación/notificación ya implementada; no adoptar variantes de fuentes externas.

No asociar código a identidad publicitaria. No exponer nombres/direcciones completos en mensajes ni registros; solo etapa, categoría y estado técnico no identificativo. No guardar PIN ni candidatos. El almacenamiento cifrado existente solo se usa al completar el cálculo local vigente.

## Matriz de aceptación automatizable

| Grupo | Casos obligatorios |
| --- | --- |
| Entrada/prerrequisitos | Vacío, 3/4/5 cifras, cero inicial, no ASCII; concesión parcial, primera petición, denegación permanente, retorno sin cambios, API30/API31+ |
| Candidatos | 0, 1, duplicados, 2 distintos, anuncios ajenos, lote, excepción de inicio, cancelación durante scan |
| Etapas/límites | Ausencia de cada callback, rechazo inmediato, servicios/CCCD/propiedades ausentes, presupuesto global menor que etapa, frontera de autenticación |
| Carreras/recursos | Cancelar antes/después de adquirir GATT y durante entrega, desconectar antes/después de discovery, timeout simultáneo, doble cierre, callbacks tardíos/objetivo distinto, diez ciclos |
| Autenticación existente | Escritura o recepción pendiente al desconectar; cancelar rondas; clave local no etiquetada como emparejamiento; conservar regresiones del motor |

Pruebas de sesión deben usar un adaptador simulado que cuente start/stop/disconnect/close y pendientes; no basta simular un resultado final de GattConnector. La correlación Android no incluye id de escritura: serializar y cerrar tras timeout es obligatorio; duplicados arbitrarios para igual UUID durante otra escritura requieren evaluación física, no una afirmación de resolución completa por ids internos.

