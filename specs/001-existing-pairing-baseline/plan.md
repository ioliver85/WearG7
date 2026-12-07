# Implementation Plan: Base existente de WearG7

**Branch**: `001-existing-pairing-baseline` | **Date**: 2026-10-28 | **Spec**: [spec.md](spec.md)

**Input**: `specs/001-existing-pairing-baseline/spec.md`

## Summary

Plan retrospectivo del código `25f44f6`: conservar y describir la app existente, su
recorrido BLE de derivación de clave y sus utilidades aisladas. No es un plan para
reimplementar la app ni una garantía de compatibilidad con Dexcom. La ejecución de esta
feature produce documentación y evidencia, sin modificar archivos de aplicación.

La base permite iniciar búsqueda, validar presencia de UUID, intercambiar rondas,
derivar y persistir una clave. No confirma autenticación remota ni integra recepción
continua de glucosa. Ver [research.md](research.md) y [inventory.md](inventory.md).

## Technical Context

**Language/Version**: Kotlin; plugin Compose 2.3.21; nivel Java de compilación 17.
AGP 9.1.1 gestiona Kotlin integrado; no hay versión independiente del plugin Kotlin
Android declarada. Gradle wrapper 9.3.1.

**Primary Dependencies**: Activity Compose 1.11.0, Core KTX 1.17.0, Lifecycle 2.10.0,
Wear Compose 1.6.1, coroutines Android 1.10.2, security-crypto 1.1.0,
Bouncy Castle bcprov-jdk18on 1.85.2. Fuente: `app/build.gradle.kts`.

**Storage**: `EncryptedSharedPreferences`, MasterKey AES256_GCM, claves de preferencias
AES256_SIV y valores AES256_GCM. Guarda clave compartida codificada Base64 y nombre/dirección;
no hay almacenamiento implementado de lecturas. `allowBackup=false`.

**Testing**: JUnit 4.13.2, coroutines-test 1.10.2 y AndroidX test core 1.7.0;
13 clases y 23 métodos de prueba. Android devuelve valores por defecto en unit tests.
No hay `app/src/androidTest` ni prueba física acreditada.

**Target Platform**: Android/Wear OS standalone, BLE requerido; minSdk 30,
targetSdk/compileSdk 37; applicationId `com.example.wearg7`, versión 0.1.0.

**Project Type**: Aplicación de reloj, módulo único `:app`, sin backend ni permiso INTERNET.

**Performance Goals**: No hay objetivo de rendimiento de producto medido. Límites
observados: búsqueda 12 s, descubrimiento de servicios 10 s tras conectar, recepción
por ronda 20 s, fragmentos de salida 20 bytes; no equivalen a plazo total del recorrido.

**Constraints**: Sin selección por código en el escaneo; sin negociación MTU; sin
autenticación final confirmada; sin recepción continua. Los logs debug incluyen direcciones
y algunos errores técnicos pueden aparecer en inglés. No se corrigen en esta adopción.

**Scale/Scope**: Un intento protegido por Mutex; primer anuncio compatible; interfaz
inicial y de conexión. Esqueletos de glucosa, servicio, certificados y backfill aparte.

## Constitution Check

Evaluación previa y posterior a la documentación: la feature documental cumple su alcance;
la aplicación heredada no se declara conforme en todos los puntos.

| Principio | Resultado documental | Diferencia heredada / seguimiento |
| --- | --- | --- |
| I. Evolución existente | Conforme: referencia de commit e inventario completo | No se reescribe ni se crean tareas para rehacer código |
| II. Integridad/estados | Conforme: estados y parser descritos con límites | GAP-01/02/05/06; «Emparejado» no acredita autenticación |
| III. Privacidad | Conforme: documentación sin datos reales ni claves | GAP-04: logs debug con direcciones |
| IV. Verificación | Conforme: separar inspección, unit tests y hardware | GAP-03/07 y validación física pendiente |
| V. Reloj/mantenibilidad | Conforme: capas existentes documentadas | GAP-03/08: callbacks pendientes, foco/tamaño e inglés técnico |

La aprobación de la base no concede excepciones permanentes. Antes de ampliar o publicar
una capacidad, revisar los gaps que afecten a su alcance y especificar las correcciones.

## Project Structure

### Documentation (this feature)

```text
specs/001-existing-pairing-baseline/
├── spec.md
├── plan.md
├── research.md
├── inventory.md
├── data-model.md
├── contracts/
│   ├── pairing-and-ui.md
│   └── egv-parser.md
├── quickstart.md
├── validation.md
├── tasks.md
└── checklists/requirements.md
```

### Source Code (repository root)

```text
app/
├── build.gradle.kts
├── proguard-rules.pro
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   ├── java/com/example/wearg7/
    │   │   ├── MainActivity.kt
    │   │   ├── MainViewModel.kt
    │   │   ├── bluetooth/
    │   │   ├── crypto/
    │   │   ├── glucose/
    │   │   ├── logging/
    │   │   ├── protocol/
    │   │   ├── service/
    │   │   ├── storage/
    │   │   └── ui/
    │   └── res/values/
    └── test/java/com/example/wearg7/
        ├── bluetooth/
        ├── crypto/
        ├── glucose/
        ├── protocol/
        └── ui/
gradle/wrapper/
```

**Structure Decision**: Conservar módulo y capas actuales. Los contratos son documentos
de interfaces observadas, no una API pública nueva ni una especificación oficial del sensor.

## Phase 0: Research retrospectiva

Inspeccionar código y pruebas, reconstruir llamadas e identificar gaps. Registrar decisiones
como decisiones de documentación; las elecciones históricas sin justificación conocida
se describen como observaciones. Resultado: `research.md` e `inventory.md`.

## Phase 1: Contratos y validación

Documentar entidades y transiciones en `data-model.md`; protocolo local/interfaz y parser
en `contracts/`; ejecutar pruebas y build mediante wrapper y registrar resultados en
`validation.md`. Mantener escenarios físicos pendientes en `quickstart.md`.
No generar ni desplegar código.

## Phase 2: Seguimiento con Spec Kit

Usar `tasks.md` para distinguir implementación heredada inspeccionada, documentación
terminada y validación pendiente. Ejecutar `$speckit-analyze` para revisar coherencia;
`$speckit-converge` para contrastar esta base; `$speckit-specify` para una capacidad nueva.
Las mejoras candidatas de `research.md` no son tareas de implementación autorizadas.

## Complexity Tracking

No se introduce complejidad ni una excepción nueva. Los incumplimientos heredados se
registran en GAP-01 a GAP-08; esta feature solo los documenta y no los normaliza.
