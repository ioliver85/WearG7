# Plan de implementación — Envío de glucosa a Nightscout

**Rama Git** — `main` · **Fecha** — 2026-11-12 · **Especificación** — [spec.md](spec.md)

## Resumen

Añadir los ajustes de Nightscout al reloj y publicar cada lectura nueva que WearG7 admita, incluida la recepción con pantalla apagada. Usar la API v3 con el token de acceso de la instancia. La prueba consultará permisos sin escribir una entrada. Los envíos tienen un límite de 15 segundos y se ejecutan fuera de la adquisición BLE.

## Contexto técnico

- **Lenguaje y plataforma** — Kotlin, JVM 17, Android/Wear OS. El módulo `app` conserva minSdk 30 y compileSdk/targetSdk 37.
- **Dependencias** — Compose Wear, coroutines, AndroidX Security Crypto y JUnit existentes. Añadir OkHttp como cliente HTTPS con cancelación y plazo por llamada. [Investigación](research.md).
- **Almacenamiento** — Un archivo de preferencias cifradas para los ajustes de Nightscout. JWT, resultados, datos de envío y control de duplicados en memoria.
- **Alcance** — Un destino por reloj. Una operación por lectura nueva, con intercambio de token cuando haga falta. Sin sincronización histórica. Añadir el permiso normal `INTERNET`.
- **Verificación** — Unitarias del flujo y del contrato HTTP, ensamblado debug y comprobación con reloj y Nightscout de pruebas.

## Revisión de la constitución

| Principio | Antes de diseñar | Resultado del diseño |
| --- | --- | --- |
| I. Evolución | Reutilizar admisión, seguimiento y navegación. | Se añaden dos puntos de entrega y se preservan presentación y BLE. Se justifica el cliente HTTP en la investigación. |
| II. Integridad | Usar lecturas admitidas y su hora estimada. | El contrato conserva mg/dL, incluido «BAJO», y diferencia resultado remoto indeterminado y envío confirmado. |
| III. Privacidad | Cifrar el token y limitar destino y campos. | TLS, sin redirecciones, datos temporales, almacenamiento independiente y resultados sin secretos. |
| IV. Verificación | Cubrir admisión, fallos y liberación de recursos. | Guía reproducible y casos de prueba definidos. La interoperabilidad queda pendiente de ejecución. |
| V. Sencillez | Ajustes en español y trabajo acotado. | Sección dedicada, estados accionables y ventana de ejecución limitada. |

El diseño cumple las cinco comprobaciones y permite generar tareas.

## Estructura del proyecto

- `app/src/main/java/com/example/wearg7/glucose/` — Conservar el valor original en la lectura validada sin alterar el valor de presentación.
- `app/src/main/java/com/example/wearg7/protocol/` — Emitir una entrega desde la rama de lectura inicial admitida de `G7StateMachine` y después de la aceptación de la lectura periódica en `PeriodicGlucoseCoordinator`.
- `app/src/main/java/com/example/wearg7/service/` — Inyectar la entrega periódica desde `G7ConnectionService`, usando el mismo publicador de proceso que el flujo inicial.
- `app/src/main/java/com/example/wearg7/nightscout/` — Configuración, cliente, prueba y coordinación de envíos.
- `app/src/main/java/com/example/wearg7/ui/` — Ajustes en español, accesibles desde el flujo principal de `G7App`.
- `app/src/test/` — Pruebas de configuración, contrato, disparadores y aislamiento de fallos.
- `specs/018-envio-nightscout/` — Investigación, modelo, contrato y guía de validación.

## Diseño

1. Añadir una salida de evento en cada punto de admisión. Capturar los ajustes efectivos y registrar la identidad de la lectura en una operación breve. La entrega es asíncrona y sus fallos quedan aislados del flujo G7.
2. Mantener un publicador de proceso con trabajo cancelable. Al admitir una lectura en segundo plano, adquirir una protección breve de CPU para el envío y soltarla al completar, cancelar o agotar el plazo. La protección de CPU no habilita la red en Doze. El plazo se cuenta desde la admisión e incluye espera, autenticación y escritura.
3. Serializar cambios de ajustes con la autorización de nuevos intentos. Invalidar JWT y trabajo de la revisión anterior al cambiar destino, token, activación o al borrar. Cancelar llamadas activas. Una escritura que el servidor ya procesó puede permanecer allí.
4. Mantener el flujo principal y el acuse de presentación inicial activos al abrir los ajustes. Guardar el formulario de forma explícita. La prueba toma una copia del formulario y descarta resultados obsoletos cuando el formulario cambia.
5. Aplicar los criterios de la [guía de validación](quickstart.md) antes de dar por operativa la integración en un reloj.

**Decisión de estructura** — Mantener un solo módulo Android. La lógica Nightscout se conecta por eventos de admisión y la interfaz consume estados de ajustes y prueba.
