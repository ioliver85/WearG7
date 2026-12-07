# Evidencia de validación

Fecha: 2026-10-28 (Europe/Madrid). Código de referencia: `25f44f6`.
Rama documental: `001-existing-pairing-baseline`. No se modificó código de aplicación.

## Ejecución local

Primer intento: el wrapper no pudo arrancar porque JAVA_HOME no estaba definido y java
no estaba en PATH. Se localizó el JBR ya instalado de Android Studio y se estableció
JAVA_HOME solo en el proceso de ejecución, sin modificar configuración del sistema.

Entorno efectivo: Windows, OpenJDK 25.0.3 de Android Studio; Gradle wrapper 9.3.1.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain
```

Resultado: **BUILD SUCCESSFUL**, 2 min 14 s, 44 tareas ejecutadas.

- 13 suites XML; 23 tests; 0 failures; 0 errors; 0 skipped.
- Verificado sumando los atributos de `app/build/test-results/testDebugUnitTest/TEST-*.xml`.
- Informe HTML local: `app/build/reports/tests/testDebugUnitTest/index.html`.
- APK debug generado: `app/build/outputs/apk/debug/app-debug.apk` (34.407.755 bytes).
- Los informes y APK son artefactos locales ignorados por Git; no se versionan.

Avisos: uso de APIs obsoletas en callbacks/escrituras GATT y EncryptedSharedPreferences /
MasterKey. El empaquetado no pudo eliminar símbolos de libandroidx.graphics.path.so y
la incluyó tal cual. No hubo error de compilación. No se ensayó release ni lint.

## Qué acredita y qué no

Los tests acreditan los escenarios sintéticos enumerados en inventory.md, no el conjunto
de requisitos ni la interoperabilidad con un sensor. El test del motor no compara claves
entre extremos ni comprueba aceptación remota. Las pruebas de J-PAKE genérico no validan
por sí mismas la variante R3 usada por el recorrido real.

No se realizaron instalación, prueba de foco/teclado, escaneo real, emparejamiento físico,
lectura de glucosa ni verificación del almacenamiento cifrado en dispositivo.

## Comprobación documental

Especificación, plan, inventario, modelos, contratos, guía y tareas revisados para separar
código presente, ejecución sintética y hardware pendiente. Requisitos FR-001 a FR-010
trazados en inventory.md. Todos los archivos de app/src/main clasificados.
Los scripts de prerrequisitos de Spec Kit se verifican con -RequireSpec -RequireTasks
-IncludeTasks. No hay hooks registrados: `.specify/extensions.yml` no existe.

## Registro físico pendiente

| ID | Historia | Resultado actual | Evidencia requerida |
| --- | --- | --- | --- |
| MAN-01 | US1 | Pendiente; no se usó hardware | Modelo/versiones, foco/entrada, fases, resultado local, guardado sin exponer secretos |
| MAN-02 | US2 | Pendiente; no se usó hardware | Matriz de permisos/Bluetooth/ausencia de candidato/fallos/reintento |

T010 y T014 permanecen abiertas hasta registrar estos resultados. Se admite un resultado
fallido o bloqueado si se documenta con exactitud; cerrar el registro no equivale a resolver
GAP-01 a GAP-08. La corrección del código exige una feature posterior.
