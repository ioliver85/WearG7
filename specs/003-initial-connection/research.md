# Investigación y decisiones — NEXT-01

Fecha: 2026-10-29. Base: inspección local de código, Gradle, manifiesto y pruebas; documentación oficial. La investigación delegada de sesión GATT fue de solo lectura. No se ha validado hardware ni se ha incorporado código externo.

## R-01 — Entrada del código

**Decisión**: BasicTextField visible, accesible y editable, con área táctil mínima 48 dp y contenedor desplazable; validar ASCII y conservar String.

**Motivo**: PairingScreen contiene cuatro celdas decorativas y un editor transparente de 1 dp. El ViewModel admite Char.isDigit, más amplio que las cifras 0 a 9 acordadas. Corregir ambos niveles y verificar interacción real.

**Alternativas**: Conservar editor invisible con foco programático requiere sincronizar foco/cursor/celdas y mantiene dificultad de acceso; un teclado propio introduce complejidad innecesaria. No añadir dependencias de interfaz.

## R-02 — Permisos y disponibilidad

**Decisión**: Activity mantiene contratos de permisos/ajustes y comprueba permisos reales en inicio/retorno; petición contextual, denegación tipada con historial de solicitud y rationale. Mantener API30 ubicación y API31+ SCAN/CONNECT, más comprobación de ubicación del sistema en API30 cuando impide búsqueda. Observer Bluetooth durante pantalla activa; excepciones de permisos se traducen en el borde Android.

**Motivo**: El booleano actual pierde la causa y la solicitud inicial no completa recuperación. shouldShowRequestPermissionRationale=false por sí solo no distingue primera petición de denegación permanente. La documentación oficial separa permisos por versión y recomienda solicitud contextual y salida de la explicación.

**Alternativas**: Repetir solicitud en cada recomposición provoca bucles; CompanionDeviceManager cambia el recorrido y la arquitectura de emparejamiento sin necesidad para este alcance. Volver de ajustes no conecta automáticamente.

Fuentes: [Permisos Bluetooth](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions), [Solicitar permisos](https://developer.android.com/training/permissions/requesting). Se conservan declaraciones del manifiesto; no inferir interoperabilidad del permiso neverForLocation, cuya compatibilidad con los anuncios deberá observarse físicamente.

## R-03 — Candidato y ambigüedad

**Decisión**: Recoger ventana completa de 12 s, deduplicar por dirección solo en memoria y considerar únicamente anuncios compatibles con filtro actual. Cero: no encontrado; uno: candidato; dos: error recuperable, sin selector interactivo en NEXT-01.

**Motivo**: `.first()` selecciona por llegada y no detecta candidatos múltiples. La spec admite error recuperable y no aporta un vínculo verificable entre PIN y anuncio.

**Alternativas**: RSSI, nombre o PIN no prueban identidad; importar lógica multisensor excede alcance. El error de ambigüedad es la opción más pequeña. No promete descubrir dispositivos que no anuncien durante la ventana.

## R-04 — Propiedad y tiempos

**Decisión**: Job único por intento, sesión por adquisición y generación para publicación; 12 s búsqueda, 15 s conexión, 10 s servicios, 5 s por escritura/CCCD, 20 s por recepción y 60 s global antes de autenticar. Inyectar política para tiempo virtual.

**Motivo**: Conservar límites existentes donde ya hay cobertura; 15/5 s acotan los huecos y permiten una preparación ordinaria en 47 s máximos nominales (12+15+10+5+5), con margen dentro de 60. Son límites de diseño sujetos a validación física, no tiempos medidos ni prescripciones del protocolo.

**Alternativas**: La investigación consideró enlace 20 s y operaciones 10 s, válidos individualmente bajo spec, pero consumirían hasta 62 s nominales de preparación; el global los recortaría. Se prefieren 15/5 s para dejar margen. Mantener solo timeout de servicios deja conexión y escrituras infinitas. Un timeout de 60 s sobre todo pair confunde inicio y fin de autenticación.

El presupuesto no corre en prerrequisitos, resueltos antes del Job BLE. Autenticación iniciada se fija al entrar al motor tras preparar canal; luego sigue motor y límites existentes, con cancelación vigente. No quitar ni ampliar el plazo de recepción existente.

## R-05 — Carrera de callbacks y limpieza

**Decisión**: Sesión con transición terminal atómica; un registro de operación serializado, extracción única del pendiente, validación de GATT/tipo/UUID y cierre completo si vence una operación. Proteger entrega del recurso con limpieza al cancelar, no solo invokeOnCancellation durante adquisición. Desconexión observable cancela también receptor del motor.

**Motivo**: La implementación actual puede dejar pendientes, no cerrar al timeout de servicios y reanudar después de cancelación. isActive seguido de resume no constituye exclusión mutua. El SharedFlow actual no termina al desconectar. La cancelación rápida puede ganar después de resume antes de que el consumidor tome posesión del recurso.

**Alternativas**: Generación local de escritura sin cerrar tras timeout no correlaciona callback Android, que no incluye id de operación. Un solo timeout exterior oculta etapa y no asegura liberar conexión. No esperar callback para close.

Conservar wrapper G7GattConnection/G7Transport y extraer solo un núcleo comprobable para estado terminal/pendientes. Los callbacks duplicados sin pendiente se descartan; no afirmar que id interno detecte cualquier duplicado arbitrario al mismo UUID cuando ya existe otra escritura en curso.

Fuentes: [BluetoothGatt](https://developer.android.com/reference/android/bluetooth/BluetoothGatt), [Cancelación de continuaciones](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/suspend-cancellable-coroutine.html), [Fuente de CancellableContinuation 1.10.2](https://github.com/Kotlin/kotlinx.coroutines/blob/1.10.2/kotlinx-coroutines-core/common/src/CancellableContinuation.kt). La referencia web puede mostrar una versión posterior; contrastar firmas con la dependencia 1.10.2 existente al implementar y no actualizarla por copiar un ejemplo.

## R-06 — Ciclo de vida, errores y privacidad

**Decisión**: Cancelar sesión activa al salir a segundo plano y en destrucción de propietario, no iniciar servicio. Capturar cancelación separada de fallos; presentar errores/acciones tipados. Eliminar direcciones/nombres y excepciones crudas de mensajes/logs afectados; mantener persistencia cifrada actual tras cálculo local.

**Motivo**: No se ha especificado operación autónoma; Mutex actual permite cola y catch(Throwable) absorbe cancelación. G7UiState decide ajustes por texto y muestra «Emparejado» para una clave local. Scanner y GATT registran direcciones. Los cambios de copia y diagnóstico son necesarios para FR-014/015 sin rediseñar autenticación.

**Alternativas**: Inferir recuperación del texto es frágil; mantener sesión indefinidamente en background excede alcance; eliminar almacenamiento previo o implementar aceptación remota altera NEXT-02.

## R-07 — Verificación sin reescritura

**Decisión**: Interfaces internas pequeñas para scanner, conexión/sesión y escritura de credenciales; políticas y estado de sesión probados con JUnit/coroutines-test existentes. Adaptador Android simulado permite contar recursos y emitir callbacks sin depender de mocks vacíos del SDK. Prueba táctil y BLE física separadas.

**Motivo**: Las dependencias concretas y finales actuales y unitTests.isReturnDefaultValues no acreditan cierre real ni comportamiento de callbacks. Un fake del resultado de conexión solo prueba orquestación, no la limpieza dentro de GATT.

**Alternativas**: Añadir framework de mocks, Robolectric o sistema de inyección sin necesidad aumenta mantenimiento; intentar validar tacto y sensor solo con JVM produce evidencia insuficiente.

## Estado de investigación

Decisiones necesarias resueltas, sin aclaraciones de alcance bloqueantes. Interoperabilidad, fiabilidad de ventanas/límites y comportamiento físico de permisos/teclado siguen como comprobaciones de implementación; no son resultados demostrados. No se requiere adoptar fuentes de protocolo externas ni resolver certificados para diseñar NEXT-01.
