# WearG7 Constitution

## Core Principles

### I. Evolución desde el código existente

Cada cambio DEBE partir de la inspección del código, la configuración y las pruebas
relacionadas. Las especificaciones DEBEN distinguir comportamiento observado, requisitos
nuevos y aspectos pendientes de validación. La presencia de una clase o una prueba NO
DEBE presentarse como evidencia de una funcionalidad completa en el reloj.
Los cambios DEBEN preservar el comportamiento ajeno a su alcance. Una reescritura,
una dependencia nueva o un cambio de arquitectura DEBE justificar su necesidad e impacto
en el plan correspondiente. Adoptar Spec Kit no implica rehacer la aplicación.

### II. Integridad de datos y estados explícitos

Los cambios en el protocolo y las lecturas DEBEN definir entradas válidas, unidades,
marcas temporales y tratamiento de paquetes incompletos o inválidos. La interfaz DEBE
distinguir ausencia de datos, errores de conexión y estados de emparejamiento.
Si una funcionalidad presenta lecturas, DEBE permitir identificar su antigüedad y definir
cuándo se consideran desactualizadas en su especificación. No se DEBEN inventar lecturas
ni presentar valores de ejemplo como datos recibidos. El descubrimiento de servicios o
la obtención de una clave NO DEBEN anunciarse como recepción validada de glucosa.
Estas reglas evitan confundir estados técnicos distintos.

### III. Privacidad y protección de credenciales

Las claves y códigos reales de emparejamiento NO DEBEN incorporarse a código,
especificaciones, fixtures o registros. Los ejemplos y pruebas DEBEN usar datos
sintéticos o anonimizados. Las credenciales persistidas DEBEN permanecer protegidas
mediante almacenamiento cifrado apoyado en mecanismos de seguridad de Android.
Los diagnósticos DEBEN limitarse a la información necesaria y evitar identificadores
del sensor y lecturas personales sin una necesidad explícita y documentada.
Cualquier nueva transmisión, exportación o persistencia de datos personales DEBE definir
finalidad, destino y ciclo de vida en la especificación antes de implementarse.

Excepción específica autorizada por el propietario el 2026-11-03: se permite incluir
el scalar de firma compartido publicado por Juggluco en recursos de WearG7,
aceptando que será extraíble de la APK. Alcance y procedencia:
`specs/009-certificate-pairing/exception.md`. No se extiende a claves ni datos
particulares de usuarios/sensores ni permite volcarlos en diagnósticos.

### IV. Verificación proporcional y evidencia reproducible

Los cambios de comportamiento DEBEN incluir pruebas pertinentes o justificar por qué
no es posible automatizarlas. Las correcciones DEBEN incluir una prueba de regresión
cuando el fallo pueda reproducirse en el entorno de pruebas. Los cambios en parsers,
criptografía y ensamblado de paquetes DEBEN comprobar casos válidos e inválidos relevantes;
los de conexión DEBEN verificar errores, desconexión y liberación de recursos según el
alcance afectado. Cada entrega DEBE indicar comprobaciones, resultados y límites.
Las pruebas unitarias NO DEBEN presentarse como validación de interoperabilidad:
esta requiere evidencia en el reloj y sensor correspondientes, con sus versiones y
condiciones de prueba. Las comprobaciones no ejecutadas DEBEN declararse.

### V. Experiencia de reloj sencilla y mantenibilidad

La interfaz y la documentación del proyecto DEBEN redactarse en español, salvo
identificadores técnicos o nombres propios. Las acciones principales DEBEN poder
identificarse en una pantalla de reloj. Los errores DEBEN indicar una acción de
recuperación cuando exista. Los cambios visuales DEBEN comprobar legibilidad,
interacción táctil y estados de carga y error en los tamaños afectados.
La lógica de Bluetooth, protocolo, criptografía y almacenamiento DEBE permanecer
separada de los componentes visuales. El trabajo en segundo plano y los reintentos
DEBEN definir su terminación y limpieza de recursos para evitar actividad indefinida.

## Restricciones del proyecto

La base actual es una aplicación Android/Wear OS en Kotlin y Jetpack Compose,
con código en `app/src/main` y pruebas en `app/src/test`. Gradle y su wrapper son
la referencia para dependencias, niveles de SDK y compilación. Los cambios de estas
versiones DEBEN justificar compatibilidad y verificarse en el plan del cambio.

El alcance implementado y su nivel de validación DEBEN documentarse por separado.
Las pantallas o servicios incompletos NO DEBEN contarse como capacidades operativas.
La constitución no incorpora requisitos de nuevas funcionalidades ni autoriza su
implementación. Cualquier función que proponga decisiones terapéuticas o actúe sobre
tratamiento DEBE someterse a una especificación y revisión de alcance explícitas.

## Flujo de desarrollo y revisión

1. Revisar la implementación y las pruebas relevantes antes de especificar el cambio.
2. Definir el qué en una especificación; resolver las ambigüedades que afecten al alcance
   o a los criterios de aceptación antes de planificar.
3. Definir el cómo y con qué en el plan, incluyendo impacto sobre el código existente,
   datos, privacidad, compatibilidad y estrategia de verificación.
4. Descomponer el plan en tareas verificables y comprobar su coherencia antes de
   implementar. Las funcionalidades existentes solo generan tareas por sus diferencias
   respecto a requisitos acordados o por carencias de validación identificadas.
5. Ejecutar verificaciones pertinentes. Para pruebas unitarias Android, usar
   `.\gradlew.bat :app:testDebugUnitTest`; para cambios que afecten a compilación o
   empaquetado, comprobar también `:app:assembleDebug`. Documentar bloqueos del entorno
   y validación física pendiente sin afirmar que han pasado.
6. Revisar alcance, cumplimiento de esta constitución y evidencia antes de cerrar
   el trabajo. Los cambios documentales requieren validación documental, sin imponer
   compilación de la aplicación cuando no existe impacto en ella.

## Governance

Esta constitución rige especificaciones, planes, tareas y revisiones de WearG7.
Las instrucciones explícitas del propietario prevalecen; si cambian una regla
permanente, la modificación DEBE reflejarse mediante una enmienda explícita.
Las indicaciones operativas de `AGENTS.md` DEBEN interpretarse según la constitución
vigente. Su nota inicial sobre una constitución pendiente queda superada por esta adopción.

Cada enmienda DEBE registrar motivo, reglas afectadas, impacto sobre el trabajo
existente y medidas de transición cuando procedan. La versión sigue SemVer:
MAJOR para eliminar o redefinir obligaciones incompatibles; MINOR para añadir
principios o ampliar obligaciones; PATCH para aclaraciones sin cambio de obligación.
La fecha de ratificación inicial se conserva y la de última enmienda se actualiza
cuando cambia el documento.

Cada plan y revisión DEBE comprobar los cinco principios e identificar incumplimientos.
Las desviaciones DEBEN justificarse con alcance y resolución prevista; un cambio
permanente de reglas exige enmienda. La adopción no certifica retroactivamente el código
existente: las carencias detectadas se documentan y priorizan en trabajo posterior,
sin introducir correcciones fuera de alcance. El informe temporal de sincronización
se retira antes de registrar la enmienda en Git.

**Version**: 1.0.0 | **Ratified**: 2026-10-28 | **Last Amended**: 2026-10-28
