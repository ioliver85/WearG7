# Especificación: actualización periódica de glucosa

**Creación**: 2026-11-03 · **Rama**: main · **Estado**: especificado

**Entrada**: tras conectar y mostrar glucosa, no se actualizan la medición ni los otros datos a los cinco minutos. El usuario confirma recepción también con pantalla apagada y fuera de la app.

## Contexto observado

FirstGlucoseReceiver termina tras una lectura válida; SessionAttempt cierra GATT y G7StateMachine termina. GlucoseScreen solo actualiza antigüedad. MainViewModel cancela al ocultarse. G7ConnectionService es un esqueleto. Hay cambios locales previos que deben conservarse. El reporte del usuario acredita una primera lectura en su experiencia; no acredita esta corrección.

## Escenarios de usuario y pruebas

### US1 — Nuevas mediciones (P1)

Quiero ver la siguiente glucosa junto a tendencia y antigüedad sin volver a conectar.
Prueba independiente: dos respuestas sintéticas separadas por cinco minutos.

1. Dada una lectura, al llegar otra posterior los tres datos corresponden a la nueva lectura.
2. Una respuesta duplicada, antigua o inválida no renueva la antigüedad de la última válida.

### US2 — Continuidad fuera de la pantalla (P1)

Quiero que apagar pantalla o salir de la app conserve la recepción.
Prueba independiente: iniciar desde app visible, apagar pantalla durante dos intervalos y regresar.

1. Ocultar o recrear Activity no cancela recepción ni inicia una segunda conexión.
2. Detener desde notificación cancela esperas y GATT; volver a abrir no reinicia automáticamente.

### US3 — Recuperación y datos antiguos (P2)

Quiero distinguir la última medición de una reconexión o falta de datos.
Prueba independiente: corte de enlace y recuperación dirigida.

1. Durante espera/reconexión se conserva lectura con tiempo original y estado explicativo.
2. Agotar tres intentos o diez minutos deja recepción detenida con acción de recuperación.

### Casos límite

Bluetooth desactivado, permisos revocados, guardado pendiente, sensor ausente, respuestas repetidas entre conexiones, detención durante espera/publicación, doble inicio, muerte del proceso. No se promete reinicio tras cierre forzado, muerte del proceso o reinicio del reloj.

## Requisitos

- **FR-001**: Tras cada éxito, solicitar automáticamente la siguiente lectura alrededor de los cinco minutos desde la medición, exclusivamente al sensor seleccionado.
- **FR-002**: Actualizar glucosa, tendencia y antigüedad conjuntamente solo con medición válida posterior. No renovar tiempos por duplicados, errores o reconexiones.
- **FR-003**: Continuar con pantalla apagada/fuera de la app con único propietario y notificación genérica con acción detener, sin datos personales.
- **FR-004**: Conservar última lectura durante espera, reconexión y error; considerarla desactualizada desde diez minutos, como actualmente.
- **FR-005**: Recuperación dirigida acotada a tres intentos/diez minutos; detener ante error no recuperable o almacenamiento incierto.
- **FR-006**: Detener libera GATT y reserva, cancela futuras solicitudes y no reinicia solo. No persistir nuevas lecturas ni transmitirlas fuera del reloj.

### Entidades

- Lectura validada: glucosa mg/dL, tendencia mg/dL/min opcional, tiempo de medición, recepción y secuencia del sensor.
- Recepción periódica: sensor, última lectura, próxima solicitud, recuperación y estado activo/detenido; solo en memoria.

## Criterios de éxito

- **SC-001**: Dos ciclos consecutivos de cinco minutos actualizan los tres datos sin intervención, visible y con pantalla apagada.
- **SC-002**: Ningún paquete repetido/inválido ni corte rejuvenece última lectura en pruebas de regresión.
- **SC-003**: Detener durante espera/conexión impide solicitudes durante diez minutos simulados.

## Supuestos y alcance

Se reutilizan autenticación y recepción existentes. Cinco minutos es la cadencia solicitada, no garantía del momento de emisión. No incluye históricos, alarmas, decisiones terapéuticas ni arranque automático. JVM y validación física son evidencias separadas. La terminación del servicio detiene recepción conservando la última lectura en memoria del proceso.

## Corrección de regresión de conexión — 2026-11-03

Reporte: la primera conexión dejó de funcionar al instalar 012. El registro aportado llega a VERIFYING y termina REMOTE_REJECTED; no llega a lectura ni siguiente intervalo. Ese código también corresponde a verificación local fallida, por lo que no demuestra rechazo explícito ni causa raíz. No copiar datos del registro.

- **FR-007**: El seguimiento no debe introducir servicio ni diálogo de notificaciones durante J-PAKE/verificación inicial. Activar servicio después de autenticación/guardado correctos, antes del seguimiento, sin cambiar ni omitir validación criptográfica.
- **FR-008**: Un servicio o una acción detener de una ejecución anterior no debe cancelar un nuevo intento. Cada ejecución debe tener identidad local y cleanup correspondiente.

Aceptación: retrasar autenticación sintética no inicia FGS; tras primera preparación/lectura se inicia exactamente una vez y dos intervalos continúan ocultos. Un fallo del arranque termina con estado explícito y conserva lectura disponible. La destrucción/acción de un servicio anterior no afecta al nuevo intento. Validar regreso a conexión en reloj; pendiente hasta observarlo.

## Temporización de rondas sin respuesta

Comparación física: la APK previa a 012 también falla; no basta revertir feature. Confirmado por propietario mismo sensor, código revisado y sin otro G7 próximo. La búsqueda sí recibe anuncio/servicios/paquetes antes de avanzar. Comparación de instrucciones normalizadas de crypto y motor/inbox entre las dos compilaciones no muestra diferencias funcionales en ese recorrido.

FR-009: respetar separación de transmisión/consumo de rondas: pausas de 40 ms antes de cada fragmento y después del último, antes de próxima orden de ronda o petición de autenticación. No tratar callback WRITE_NO_RESPONSE como confirmación de procesamiento remoto.

Referencia observada de temporización: sendcertthread en https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/dex/java/tk/glucodata/DexGattCallback.java . Hipótesis causal de la discrepancia de clave pendiente de prueba en reloj; no modificar matemáticas ni admitir hashes incorrectos.
