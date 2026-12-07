# Validación — 2026-11-03

## Resultado implementado

Recepción periódica dirigida al mismo sensor, con filtro de duplicados entre sesiones y actualización conjunta de glucosa/tendencia/antigüedad. Última lectura conservada en espera, recuperación y terminales. Propietario de proceso compartido por Activity/servicio; salir u ocultar Activity no detiene recepción. Servicio connectedDevice con notificación genérica, acción detener y START_NOT_STICKY. Alarma monótona de proceso para siguiente solicitud, wake lock solo durante sesiones y liberación en finally; sin CPU retenida durante espera.

## Evidencia automática

- Base previa: testDebugUnitTest sin cambios, resultado existente UP-TO-DATE.
- Regresión inicial: ContinuousGlucoseTest no compilaba sin continuousGlucose; tras implementación pasaron dos intervalos, duplicados, recuperación posterior al éxito y agotamiento sin rejuvenecer lectura.
- Suite completa: `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`, BUILD SUCCESSFUL. 327 pruebas, cero fallos/errores. Se actualizó expectativa de texto «Recepción detenida» en prueba de interfaz.
- Tras ajuste final de callback de cancelación antes del dispatch: `.\gradlew.bat :app:testDebugUnitTest --tests '*ContinuousGlucose*' :app:assembleDebug`, BUILD SUCCESSFUL. Ocho pruebas nuevas: seis de protocolo y dos de lifecycle.
- Pruebas nuevas incluyen liberación de reserva de CPU mediante callbacks inyectados, cancelación de espera de alarma, detención durante siguiente conexión, tiempo monótono desde medición, ocultación/retorno y fallo de inicio del servicio.
- `git diff --check`: sin errores de espacios; avisos normales de conversión LF/CRLF del repositorio.
- JDK usado en la sesión: Android Studio jbr, sin cambiar configuración Gradle ni variables permanentes.
- APK: `app/build/outputs/apk/debug/app-debug.apk`. No instalada ni publicada.

## Análisis documental

Seis requisitos funcionales con tareas (100 %). Doce tareas; once realizadas y T011 pendiente. Cero conflictos críticos encontrados entre especificación, plan y tareas. Checklist de calidad: ocho criterios satisfechos. No hay extensions.yml ni hooks que ejecutar. La investigación de lifecycle se delegó por instrucción de speckit-plan; implementación realizada en el recorrido existente, preservando cambios locales previos.

## Límites y validación pendiente — T011

No ejecutadas pruebas físicas ni QA visual en reloj/sensor: dos intervalos con pantalla apagada, salir con Atrás, recrear Activity, notificación/permisos, detener, recuperación real y legibilidad. Las pruebas JVM de callbacks no validan entrega real de AlarmManager ni comportamiento de PowerManager. Doze/ahorro de energía pueden diferir alarmas: no se garantiza cadencia exacta ni interoperabilidad a partir del build. No se promete reinicio tras muerte del proceso, cierre forzado o boot. No se han recogido datos personales ni modificado el tratamiento.

## Revisión de regresión de conexión — 2026-11-03

Reporte posterior a instalar 012: falla primera autenticación en VERIFYING/REMOTE_REJECTED. La verificación local AES emite ese mismo código; no permite concluir rechazo explícito del sensor ni que el PIN sea erróneo. Comparación de fuente: AES y derivación de clave no se modificaron en 012. No se ha reproducido ese fallo criptográfico con sensor físico; la causa concreta sigue sin confirmar.

Correcciones aplicadas T013–T015:
- Servicio foreground arranca al observar preparación/recepción de glucosa, después de autenticar y publicar credenciales. No entra durante J-PAKE/verificación inicial.
- Permiso de notificaciones se solicita después de activar seguimiento y con Activity RESUMED; ya no interrumpe botón conectar.
- Antes del seguimiento se conserva la gestión del diálogo de vínculo original. Después, ocultar Activity mantiene recepción.
- Servicio, notificación detener, fallo y destrucción se ligan a contador local de ejecución. Un servicio anterior no cancela un intento nuevo; una notificación obsoleta no deja un servicio vacío activo.
- Se mantienen selección dirigida, ciclo de cinco minutos, alarma monótona y reserva de CPU solo durante sesión. No se desactiva ni modifica validación criptográfica.

Evidencia:
- Suite completa testDebugUnitTest/assembleDebug: BUILD SUCCESSFUL, 330 pruebas, cero fallos/errores.
- Tras último ajuste nativo de salida por notificación obsoleta: once pruebas específicas (seis de seguimiento, cuatro lifecycle y una integración) y assembleDebug, BUILD SUCCESSFUL.
- Integración usa G7PairingEngine/G7JPake/AES reales, respuestas sintéticas independientes y SessionAttempt/router/publicación. Comprueba token antes de iniciar servicio y llegada de primera glucosa. No acredita interoperabilidad.
- git diff --check de archivos afectados: correcto, solo avisos LF/CRLF.
- APK identificada: app/build/outputs/apk/debug/WearG7-012-reconexion.apk, copia exacta de app-debug.apk final.

Pendiente T011: reloj ADB figura offline; no instalada ni probada esta APK en sensor. Confirmar si el error VERIFYING desaparece y completar dos intervalos con pantalla apagada. Estas correcciones eliminan interferencias y una cancelación entre ejecuciones, pero no se atribuye sin evidencia el hash no coincidente a esos mecanismos ni se declara resuelto en hardware.

## Comparación física y temporización — 2026-11-03

- Pixel Watch 3 accesible por ADB. Lectura filtrada de diagnósticos WearG7 confirma VERIFYING/REMOTE_REJECTED con la APK corregida de arranque. No llegó al servicio ni a glucosa.
- Se encontró artefacto release compilado a las 17:37, anterior a 012; se firmó una copia con firma de desarrollo y se instaló temporalmente mediante actualización, sin borrar datos. El propietario confirmó mismo fallo de autenticación. Después se restauró la APK con recepción periódica. Esto descarta que revertir 012 baste para recuperar el sensor; no identifica todavía la causa raíz.
- Propietario confirma mismo sensor que antes sí mostró glucosa, código revisado y ausencia de otro G7 cerca.
- Escaneo recibe anuncio en aproximadamente 350 ms y después conexión/servicios/respuestas de rondas. No hay evidencia de que se avance sin recibir paquetes. La selección inicial termina al primer anuncio, comportamiento previo a 012.
- Comparación javap normalizada (sin índices de constant pool): instrucciones de AES, JPAKE, PIN, derivación, motor e inbox coinciden entre binarios anteriores a la nueva corrección de temporización. Diferencias de hash de clase no bastan para inferir cambios funcionales.
- Revisión de referencia Juggluco sendcertthread revela separación de 40 ms antes de cada fragmento y después del último, antes de siguiente orden. Se añadió esa separación en writePacket. G7RoundPacingTest falló antes por orden demasiado temprana y pasa después en las tres transiciones. No se omiten verificaciones criptográficas.
- TestDebugUnitTest/assembleDebug completos: BUILD SUCCESSFUL, 331 pruebas, cero fallos/errores. APK identificada: app/build/outputs/apk/debug/WearG7-012-temporizacion.apk.
- Esta APK se instaló en reloj sin borrar datos. Primer intento físico sigue fallando en VERIFYING; la temporización tampoco resuelve por sí sola el problema observado. No marcar T011 resuelto ni anunciar conexión recuperada.
- Se reinició únicamente Bluetooth del reloj con disable/enable y se verificó STATE_ON; sin factoryReset ni retirada de vínculos. Pendiente respuesta a intento posterior del propietario.

Referencia consultada directamente: https://github.com/j-kaltes/Juggluco/blob/d8233ce3fe18ae57031a670c0c23677426733830/Common/src/dex/java/tk/glucodata/DexGattCallback.java . La pausa es un requisito observado del código de referencia, no prueba de la causa del hash discrepante.

## Reversión solicitada por el propietario — 2026-11-03

Se han deshecho los cambios de código realizados en esta conversación: recepción periódica, propietarios/servicio/alarma, propagación de lectura previa, interfaz de seguimiento, nuevas pruebas y ajuste de temporización J-PAKE. Se preservan todos los cambios locales anteriores a la conversación (diagnóstico, certificados, estado minimizado y eliminación de Volver tras lectura). Esta documentación queda como historial; las descripciones previas de implementación no representan el código tras la reversión. El selector de feature local vuelve a 010-preserve-minimized-state. Copia del código anterior a revertir en out/session-rollback-20261103. La reversión de fuente no reinstala una APK en el reloj.

## Temporización J-PAKE — 2026-11-19

- T016 restablece la pausa de 40 ms antes de cada fragmento y después del último de cada ronda.
- La regresión midió 0 ms tras la primera ronda con el código anterior. Con el ajuste pasan las tres transiciones, hacia la segunda ronda, la tercera y la petición de autenticación.
- Gradle completó 419 pruebas unitarias sin fallos y ensambló la APK de depuración. La verificación con reloj y sensor queda pendiente en T017.

### Preparación de T017 — Pixel Watch 3

- APK de diagnóstico 0.1.0, SHA-256 `DD6426EF6DC16796A632F8FA80C82310DFD827A91954EF59C36F01319C373983`. Ensamblado debug, regresión de temporización y comprobación de fases de diagnóstico completados.
- Se instaló con `adb install -r`. El paquete no estaba instalado al inicio. La actualización a la APK diagnóstica conservó la fecha de primera instalación. No se desinstaló ni se borraron datos.
- Correlacionar por proceso e intento el `elapsedMs` de `JPAKE_LAST_FRAGMENT_COMPLETED` con el siguiente `JPAKE_ROUND_REQUEST_STARTED` o `AUTH_REQUEST_STARTED`. Registrar los tres intervalos y el resultado de autenticación por separado. Son hitos de escritura local medidos durante el intercambio con el sensor real.

T017, 2026-11-19. Un intento manual en Pixel Watch 3 con un G7 real completó las tres transiciones. Intervalos medidos desde el fin local de la última escritura hasta el inicio de la orden siguiente:

| Transición | Intervalo |
| --- | ---: |
| Ronda 1 a ronda 2 | 60 ms |
| Ronda 2 a ronda 3 | 51 ms |
| Ronda 3 a petición de autenticación | 60 ms |

Resultado de temporización: PASS, los tres intervalos superaron los 40 ms. La comprobación local del desafío de autenticación pasó. Después hubo una desconexión durante certificados con estado GATT 257 y el intento no llegó a una lectura. La causa de la desconexión queda sin determinar.

### Diagnóstico posterior del corte Bluetooth

- El historial de `dumpsys bluetooth_manager` registra el cierre del enlace BLE de WearG7 con motivo HCI `0x13` (`REMOTE_USER_TERMINATED_CONNECTION`). El reloj atribuye la terminación al extremo remoto. Se correlacionaron la hora de cierre y el tiempo monotónico del intento.
- La solicitud inicial de certificado `0x0B` se inició 36 ms después de recibir el estado de autenticación. La escritura con respuesta se completó 62 ms después de iniciarse. El corte se notificó 214 ms después de completarse esa escritura, antes de que la aplicación consumiera datos de certificado. WearG7 inició la limpieza después del aviso de Android.
- Queda por determinar el motivo interno del G7 para cerrar el enlace en ese punto. El registro HCI identifica el origen del cierre, pero no indica si el sensor rechazó la solicitud ni por qué.
