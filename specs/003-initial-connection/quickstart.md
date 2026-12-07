# Guía de validación — NEXT-01

Implementación y verificaciones JVM/compilación ejecutadas el 2026-10-29: 62 pruebas sin fallos y APK generado. Evidencia y limitaciones en [validation.md](validation.md). Los escenarios físicos de esta guía siguen pendientes; no convertir pruebas sintéticas en interoperabilidad.

## Prerrequisitos

- Checkout local de WearG7, SDK Android compatible con compileSdk 37 y JDK apto para el Gradle del proyecto. La ruta JBR indicada abajo existe en este equipo; no asumir que existe en otro.
- Dobles y pruebas de sesión implementados conforme a [contrato](contracts/initial-connection.md); no basta el resultado simulado de un conector.
- Emulador/reloj API30 para la rama de ubicación y API31+ para permisos de dispositivos cercanos; reloj físico con Bluetooth LE para ensayo real y sensor disponible para recorrido positivo.
- Matriz visual mínima: reloj redondo de 192 dp y 227 dp de ancho; registrar tamaño real, fuente y versión. Un tamaño/modelo no disponible se marca pendiente, no superado.
- Usar códigos y anuncios sintéticos en fixtures. En prueba física introducir datos reales solo en el dispositivo, sin volcarlos al informe, capturas ni logs.

## Preparación y verificaciones locales

En PowerShell:

```powershell
Set-Location D:/src/WearG7
$env:JAVA_HOME = 'C:/Program Files/Android/Android Studio/jbr'
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain
```

Resultado esperado tras implementación: pruebas sin fallos y APK en `app/build/outputs/apk/debug/app-debug.apk`. Informes en `app/build/reports/tests/testDebugUnitTest/index.html`. Conservar resultado, duración y bloqueo de entorno si existe; no suponer un número histórico de pruebas.

Revisar diff contra alcance y UUID. Si hay dispositivo autorizado conectado y adb en PATH, instalar únicamente en el dispositivo elegido explícitamente:

```powershell
adb -s <SERIAL_LOCAL> install -r D:/src/WearG7/app/build/outputs/apk/debug/app-debug.apk
```

El serial es un marcador local; no guardarlo en evidencia compartida. Abrir la app en el reloj y ejecutar los casos siguientes.

## Matriz automatizada esperada

| Caso | Estímulo | Resultado esperado |
| --- | --- | --- |
| AUTO-01 | Código vacío, incompleto, sobredimensionado, carácter no ASCII; código válido con cero inicial | No buscar con inválido; conservar cuatro cifras y cero inicial |
| AUTO-02 | Permisos parciales, rationale/primera solicitud/denegación permanente, Bluetooth ausente/apagado, ubicación API30 | Categoría y recuperación correctas; ninguna llamada BLE sin permisos |
| AUTO-03 | Anuncios 0/1/duplicados/2 distintos/ajenos/lotes | NotFound/Unique/Ambiguous; stopScan en cada salida |
| AUTO-04 | Ausencia/rechazo de enlace, servicios, escritura o descriptor | Límite 15/10/5/5 s y cierre; error de etapa |
| AUTO-05 | Retrasos concatenados, retraso entre suscripciones y StartingJPake y vencimiento/cancelación simultáneos al hito | Total inicial nunca superior a 60 s; plazo vivo hasta aceptar el hito; si ya venció prevalece error y cierre; tras aceptar StartingJPake continúan rondas con escritura de 5 s y recepción de 20 s |
| AUTO-06 | Cancelar en cada etapa y entrega del GATT; desconectar con operaciones/recepción pendientes | Cierre único, cero pendientes/timers, no error genérico de cancelación, receptor termina sin esperar 20 s |
| AUTO-07 | Callbacks concurrentes, repetidos, tardíos, objetivo distinto; fallo de disconnect | Sin doble reanudación; close se intenta aunque falle disconnect; antiguo intento no publica |
| AUTO-08 | Pulsaciones repetidas y diez ciclos cancelar/fallar/reintentar | Un Job, sin cola, sin acumulación de actividad |
| AUTO-09 | Estados de preparación y clave local, fallos tipados | Acciones correctas, sin éxito remoto ni dirección/nombre; editabilidad tras error |
| AUTO-10 | Cancelación/desconexión durante rondas existentes y motor sintético válido | Límites/cierre; regresiones de protocolo existentes conservadas sin afirmar aceptación remota |

Usar runTest con tiempo virtual para límites, incluidos instantes inmediatamente anterior/posterior al vencimiento. Para limpieza, contar recursos en el adaptador simulado y afirmar cero activos; un mensaje de error por sí solo no acredita liberación.

## Escenarios en reloj

| Caso | Pasos | Evidencia/criterio |
| --- | --- | --- |
| MAN-01 · SC-001 | Tocar entrada, escribir código sintético con cero inicial, borrar/corregir, cerrar teclado, pulsar conectar en cada tamaño | Área y acciones alcanzables, edición fiel, sin recorte; registrar tamaño y fuente |
| MAN-02 · SC-003 | Revocar/denegar permisos, repetir sin permiso, resolver desde ajustes; apagar/encender Bluetooth; volver sin resolver | Causa y acción correctas, sin bucles; volver de ajustes no dispara conexión, nueva acción sí |
| MAN-03 · SC-006 | Buscar sin sensor y con sensor disponible; si es posible observar varios candidatos | Ausencia acotada o candidato validado; ambigüedad comprensible. No forzar conexión arbitraria |
| MAN-04 · SC-002/007 | Con código válido y prerrequisitos, conectar y cronometrar desde búsqueda; observar preparación/autenticación o error | Máximo 60 s activos hasta hito/error. Registrar por separado si realmente entra al motor o solo se demuestra error acotado |
| MAN-05 · FR-010/014/015 | Observar mensajes de error, servicios y posible clave local; revisar diagnósticos del recorrido sin exportar datos privados | Sin emparejamiento remoto falso; errores en español; sin PIN, claves ni identificadores completos |
| MAN-06 · SC-004/005 | Cancelar en búsqueda/enlace/autenticación, apagar Bluetooth durante espera, salir de app y volver; diez ciclos | Recuperación en 2 s desde cancelación/desconexión detectada, sin reinicio de app ni actividad acumulada |

API30: incluir ubicación del sistema desactivada si impide buscar. API31+: probar concesión parcial de SCAN/CONNECT cuando el sistema lo permita. Los casos imposibles de provocar físicamente se cubren sintéticamente y se marcan pendientes en hardware.

## Registro y decisión de cierre

Registrar por caso: fecha, versión/build de aplicación, modelo y versión Wear OS/API, tamaño de pantalla, condiciones de Bluetooth/permisos, estímulo, etapa, duración activa, resultado esperado/observado y estado PASS/FAIL/PENDIENTE/BLOQUEADO. No guardar dirección, PIN, paquetes, claves ni lecturas.

Un PASS sintético acredita la política simulada; un PASS físico acredita exclusivamente el recorrido observado. Si solo se obtiene error acotado, SC-002 puede validarse para ese caso, pero no debe afirmarse funcionamiento de autenticación con sensor. La aceptación remota, bonding y primera glucosa pertenecen a otras features.

Condición de entrega futura: verificaciones locales pertinentes superadas, sin espera infinita reproducible y evidencia física de SC-007 o bloqueo explícito informado. No marcar completada la validación física si falta reloj/sensor.



