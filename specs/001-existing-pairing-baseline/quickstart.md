# Validación y continuación con Spec Kit

Ejecutar desde la raíz del repositorio. Esta guía valida la base; no instala la app
ni inicia emparejamiento automáticamente.

## Seleccionar la feature

La sesión actual tiene `.specify/feature.json` apuntando a esta feature. Ese selector
es local y no se versiona. En otro checkout o para seleccionarla explícitamente:

```powershell
$env:SPECIFY_FEATURE_DIRECTORY = 'specs/001-existing-pairing-baseline'
powershell -NoProfile -ExecutionPolicy Bypass -File .specify/scripts/powershell/check-prerequisites.ps1 -Json -RequireSpec -RequireTasks -IncludeTasks
```

Resultado esperado: FEATURE_DIR resuelve a esta carpeta y AVAILABLE_DOCS incluye research,
data-model, contracts, quickstart y tasks. Bypass se aplica solo al proceso que ejecuta
el script; no cambia la política persistente del equipo.

Después de cambiar de feature, retirar o actualizar SPECIFY_FEATURE_DIRECTORY para no
sobrescribir la selección local con la feature anterior:

```powershell
Remove-Item Env:SPECIFY_FEATURE_DIRECTORY -ErrorAction SilentlyContinue
```

## Compilación y pruebas locales

Requisitos: JDK compatible con la configuración Gradle/AGP, Android SDK de plataforma 37
y herramientas necesarias, local.properties o configuración de SDK válida. No versionar
local.properties. Se verificó con el JBR de Android Studio, OpenJDK 25.0.3; el proyecto
compila con nivel de lenguaje Java 17. No cambiar las versiones para reproducir esta base.

Si Java no está en PATH, establecer JAVA_HOME solo para la sesión (ajustar ruta):

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain
```

Resultado esperado: BUILD SUCCESSFUL; 23 pruebas, cero fallos/errores/omitidas en
`app/build/test-results/testDebugUnitTest/TEST-*.xml`; APK en
`app/build/outputs/apk/debug/app-debug.apk`. Los avisos observados están en validation.md.
Una compilación correcta no demuestra el funcionamiento del enlace real.

## Validación manual pendiente — US1

En un entorno de prueba acordado por el propietario, registrar modelo y versión del
reloj, versión de app y referencia de sensor/firmware sin identificadores personales.

1. Abrir la app, conceder permisos y comprobar que es posible enfocar e introducir el código.
2. Comprobar que el inicio solo se habilita con cuatro cifras y permisos.
3. Observar las fases visibles durante un intento y registrar el resultado o bloqueo.
4. Si aparece «Emparejado», registrarlo como resultado local, sin inferir aceptación
   remota. La confirmación real requiere trabajo específico de GAP-01 y GAP-02.
5. Comprobar guardado cifrado sin extraer ni registrar claves. Si no puede comprobarse,
   dejarlo pendiente; la inspección de save no es evidencia de persistencia real.

Esperado para esta base: evidencia observacional honesta, incluso si se reproduce un gap.
No se exige completar autenticación remota ni añadir recepción de glucosa en esta feature.

## Validación manual pendiente — US2

Comprobar por separado permisos rechazados, Bluetooth apagado, ausencia de candidato,
fallo de servicios y reintento. Registrar mensajes, acciones disponibles y si el intento
termina. No asumir recuperación de callbacks bloqueados. Si se reproduce una carencia,
referirla a research.md; no marcar que el recorrido funcional pasó.

No incluir PIN, direcciones, claves ni lecturas personales en el resultado versionado.

## Continuar el desarrollo

- `$speckit-analyze`: revisar coherencia entre especificación, plan y tareas de esta base.
- `$speckit-converge`: contrastar código con los contratos retrospectivos y mantener
  límites de evidencia; no transformar capacidades excluidas en tareas automáticas.
- `$speckit-implement`: solo quedan tareas de registro de validación física; requieren
  hardware y participación del propietario, no recrear la implementación existente.
- `$speckit-specify`: crear una nueva feature para endurecer/validar emparejamiento,
  recibir y mostrar glucosa, o cualquier cambio acordado. Después clarify si procede,
  plan, tasks, analyze e implement. La numeración siguiente disponible es 002.

Esta feature permanece útil como referencia aunque la validación física quede pendiente.
