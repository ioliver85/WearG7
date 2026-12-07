# Validación de 013

Referencia inicial: 7e7a5c73b2919b75a353e921e27ef6fc70b480ef en main. Estado previo: únicamente specs/013-periodic-glucose-update/ sin seguimiento Git. Hashes en protected-hashes.json. No hay hooks. Checklist 16/16 PASS. Ignorados de Android/Gradle existentes adecuados; sin cambios de dependencias.

Implementación en curso; validaciones físicas NO EJECUTADAS.

Base JVM: PASS usando JAVA_HOME temporal de Android Studio; configuración del proyecto intacta. Frontera: 6 pruebas nuevas, 3 fallaron antes de implementar comportamiento; después PASS junto a regresiones iniciales. Cadencia/runner: 6 pruebas nuevas fallaron antes de completar comportamiento, después PASS. Suite completa intermedia PASS (1m17s). Hashes protegidos pendientes de comparación final. Se añaden pruebas de recuperación/lifecycle y revisión de publicación incierta.

## Resultado final de implementación — 2026-11-03

- 30/32 tareas completadas. T030 y T031 permanecen pendientes: prueba física de conexión/primera lectura, tres ventanas posteriores y revisión visual/táctil de reloj redondo.
- Suite final: `:app:testDebugUnitTest` PASS, 345 pruebas, 0 fallos, 0 errores y 0 omitidas; 26 pruebas nuevas en 8 archivos. No se modificaron las pruebas existentes.
- Compilación final: `:app:assembleDebug` PASS. Ejecución conjunta final BUILD SUCCESSFUL en 1m15s. APK: `app/build/outputs/apk/debug/app-debug.apk`.
- Diez archivos protegidos conservan exactamente los hashes de protected-hashes.json. Git no muestra cambios en criptografía, transporte, autenticación, almacenamiento, receptor inicial, parser, manifiesto ni Gradle.
- Los únicos archivos de producción existentes modificados son MainViewModel, MainActivity, G7App y GlucoseScreen. Se añade captura pasiva de selección, confirmación posterior al dibujo y ruta de seguimiento. Los estados y acciones iniciales y sus pruebas se conservan.
- Nuevos archivos: modelos/arbitraje, tracker, runner dirigido, política entre sesiones, coordinador, presentación y pantalla periódicas. No hay nuevas dependencias, permisos, servicios, exportación ni persistencia de glucosa.
- La presentación posterior se mide desde validación/admisión tras las confirmaciones del receptor. El receptor no se adelanta ni se cambia para cumplir el objetivo de cinco segundos. Se prueba que una confirmación retrasada no publica antes de completarse.
- La semilla solo se consume tras cleanup inicial y señal de dibujo. Se prueban ambas órdenes, confirmación repetida, oculta, cancelada o de identidad distinta. Se prueba con ViewModel real: A finaliza, se acepta B y llega el ack de A; no inicia seguimiento de A ni cambia B. Un inicio rechazado no invalida la generación vigente.
- Tres ventanas consecutivas y continuidad sin deriva comprobadas con reloj virtual; misma glucosa en otra medición admitida, duplicados/retrocesos/vigencia inválida rechazados. Tendencia ausente no hereda la anterior. Umbral 599999/600000 ms y vigencia desconocida comprobados.
- Recuperación: intento regular y hasta tres adicionales, pausas 5/15/30 s, timeout por intento, deadline exacto, éxito recuperado y error no recuperable probados. La incertidumbre de almacenamiento prevalece también cuando vence el timeout exterior.
- Cancelación: espera, adquisición bloqueada, conexión/recepción, publicación incierta, respuesta no cooperativa tardía y cleanup comprobados. Un endpoint distinto se rechaza antes de conectar. Se prueba liberación/cierre una vez y no liberar una reserva no adquirida.
- Ciclo de vida: ocultación cancela, volver no reanuda; Detener conserva lectura y antigüedad. Finalizar/limpiar descarta presentación y no permite que el finally anterior la republique. Permisos revocados detienen sin una nueva adquisición.

## Revisión constitucional y límites

I: composición externa y archivos protegidos intactos. II: identidad temporal, unidades, antigüedad y estados explícitos. III: solo memoria y diagnósticos sin código/endpoint/lecturas personales. IV: suite/build y resultados reproducibles separados de interoperabilidad. V: lógica fuera de UI, español, detención y limpieza; revisión visual/táctil física pendiente.

ADB detecta un Pixel Watch 3 conectado. No se ha instalado esta APK ni iniciado una nueva conexión al sensor durante esta implementación. Tener ADB disponible no acredita mediciones periódicas: T030 requiere intervención del propietario para la conexión manual y observar tres ventanas reales; T031 requiere comprobar la pantalla en el reloj. Ambas constan NO EJECUTADAS y no se sustituyen por JVM.

No se ha cambiado la política de segundo plano: el seguimiento es con app visible y se detiene al ocultarla. No se promete funcionamiento con pantalla apagada, reinicio automático ni interpretación de rollover de secuencia.

Hooks previos/posteriores: no existe `.specify/extensions.yml`. Sin remoto, publicación ni commit nuevos. Checklist de requisitos conservado sin cambios. `git diff --check` PASS.

## T033 — Instrumentación de latencia (2026-11-11)

- La APK debug registra `duration_ms` con la etiqueta `WearG7PeriodicLatency` al dibujar por primera vez el texto de una lectura posterior admitida. Se correlacionan los hitos en memoria por identidad de la lectura. La salida no contiene valores de glucosa, credenciales ni identificadores.
- `gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug`: PASS. 366 pruebas, incluidos dos casos sintéticos de correlación y limpieza, sin fallos, errores ni omitidas. APK: `app/build/outputs/apk/debug/app-debug.apk`.
- T030 (cadencia), T031 (interfaz y recuperación) y T034 (latencia) siguen NO EJECUTADAS. ADB no detectó el reloj y el propietario conectará la depuración inalámbrica más adelante. No hay duraciones físicas registradas.

## Evidencia física parcial y ajuste de recuperación (2026-11-11)

- El registro aportado confirma una actualización posterior dibujada en 50 ms. La actividad se ocultó antes de completar tres ventanas consecutivas. T030 y T034 siguen pendientes de aceptación.
- En otra sesión, el seguimiento conectó, descartó un dato inválido y perdió la conexión. Las tres búsquedas dirigidas terminaron sin coincidencia antes de que una búsqueda manual volviera a detectar un candidato. La búsqueda manual conectó y falló después en la comprobación local del token. La secuencia es compatible con búsquedas automáticas fuera de la ventana de anuncio, cuya hora exacta no consta.
- T035 conserva dos reintentos rápidos y reserva el tercero para la siguiente ventana estimada, con búsqueda desde cinco segundos antes cuando la pausa mínima lo permite. Una prueba con tiempo virtual reproduce tres fallos, confirma que el último reintento se difiere y verifica que una lectura nueva restablece la agenda.
- `gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug`: PASS, 367 pruebas sin fallos, errores ni omitidas. Queda pendiente comprobar la recuperación en el reloj con esta APK.

## T036 — Reconexión sin plazo

- La búsqueda de reconexión permanece abierta hasta encontrar el objetivo o cancelar. Las pruebas con reloj virtual cubren detección tras 12 minutos, candidatos ajenos, continuidad al ocultar y liberación al detener.
- `gradlew.bat --offline :app:testDebugUnitTest :app:assembleDebug`: PASS. La prueba física con la nueva APK sigue pendiente.
