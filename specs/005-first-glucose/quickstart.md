# Guía de validación — NEXT-03

Esta guía define comprobaciones futuras. Los documentos no significan que exista implementación ni que hayan pasado los ensayos.

## Requisitos previos

- JDK/SDK y Gradle existentes del proyecto; no actualizar versiones para este incremento.
- Implementación posterior de los contratos [datos](contracts/first-glucose.md) y [sesión/UI](contracts/session-and-ui.md), con fixtures exclusivamente sintéticos.
- Para revisión visual: reloj/emulador Wear OS redondo192/227dp. Para interoperabilidad: reloj real y sensor G7 disponible, sin introducir sus identificadores/código en documentos o comandos.
- NEXT-02 debe alcanzar aceptación remota y guardado confirmado. Si no ocurre, registrar bloqueo de dependencia; no simularlo para aprobar primera lectura real.

## Comprobación automática tras implementar

Desde la raíz del repositorio:

```powershell
Set-Location D:\src\WearG7
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain
git diff --check
```

Esperado: build y suite pasan, sin regresiones de NEXT-01/02. Registrar número real de pruebas/resultados y artefacto, sin asumir el recuento178 documentado previamente. Si no se puede ejecutar, indicar la causa concreta.

| Grupo | Ejecución | Resultado esperado |
| --- | --- | --- |
| AUTO-P | Matriz del contrato de datos, constructor sintético independiente | Correcciones segundos/nibble y rechazos exactos; SC-002 |
| AUTO-T | Reloj virtual en599/600s y119999/120000ms, salto de reloj civil | Envejecimiento y terminal correctos; sin renovación |
| AUTO-G | Plataforma GATT simulada: CCCD/control, write síncrono/fallido, desconexión/overflow | Una solicitud, etapas correctas y cierre único |
| AUTO-H | Autenticación confirmada -> publicación -> handoff | Misma sesión/reserva, presupuesto nuevo y cero huecos de ingreso |
| AUTO-S | StoragePending/fallo/cancelación/resolución histórica tardía | Cero preparación/comandos control, garantías previas intactas |
| AUTO-L | stop/onCleared/recreación/dos ViewModels/diez ciclos | Exclusión antes de búsqueda, sin recepción residual ni datos cruzados |
| AUTO-U | Estados de presentación y tick con reloj inyectado | Español, unidad, edad, tendencia ausente y avisos; sin fingir conexión continua |
| AUTO-D | Revisión de diff y logs/modelos | Sin persistencia/exportación de glucosa ni payload personal en toString/registros |

Las pruebas virtuales verifican lógica; no prueban latencia real<=1s, tamaño táctil ni BLE físico.

## Ensayo visual MAN-01

En ambas superficies192/227dp redondas comprobar espera, calentamiento, estado desconocido, dato actual, tendencia ausente, candidato antiguo, timeout, cancelación y error. Para estados controlados usar solo presentación sintética aislada, inequívocamente identificada, sin dato falso en producción. Confirmar controles>=48dp, desplazamiento y legibilidad con fuente predeterminada y aumentada. Registrar tamaño/versiones/resultados sin datos reales. Sin entorno redondo, SC-005 permanece pendiente.

## Ensayo real MAN-02 — SC-001

1. Registrar versiones de app/APK, reloj/OS y condiciones no identificativas. No incluir códigos, MAC, seriales, lecturas ni tramas personales en evidencias guardadas.
2. Iniciar manualmente recorrido existente; completar aceptación/guardado y verificar transición a espera, sin teléfono ni nube.
3. Contrastar en memoria, durante el ensayo, el valor/unidad/edad de la pantalla con el mensaje recibido usando el observador independiente definido en contracts/evidence.md, que no persiste ni registra datos y cuya detección de errores se demuestra antes con mutaciones sintéticas. Registrar solo coincidencia PASS/FAIL y tiempos, nunca el payload o el valor. Si falta un medio de contraste, ese subcriterio no se aprueba.
4. Verificar admisión antes del deadline120s desde preparación de control, presentación<=1s desde max(callback completo de lectura, callback exitoso de solicitud), con ambos hitos y admisión anteriores al deadline y cierre tras lectura actual. La recepción antigua no acredita éxito.
5. Mantener pantalla visible hasta cruzar600s de antigüedad; comprobar aviso dentro de1s sin conexión activa. Abandonar y comprobar descarte del dato.
6. Si sensor envía variante excluida por el perfil, registrar «variante no admitida», sin ampliar parser durante el ensayo ni declarar interoperabilidad. Revisar contrato con nueva evidencia por separado.

No usar coincidencia con otra app como sustituto del mensaje de origen: puede representar otra medición. No provocar cambios en sensor ni forzar estados para completar el ensayo.

## Ensayo real MAN-03 — recuperación y limpieza

Durante una espera alcanzable, cancelar y reintentar manualmente; comprobar salida<=1s, sin éxito tardío. Comprobar onStop y pérdida de conexión/permisos solo cuando pueda hacerse de manera controlada sin alterar el sensor. Para rutas no alcanzables usar cobertura sintética identificada y dejar el resultado físico pendiente. No exigir diez autenticaciones físicas si no son viables: SC-006 es una comprobación de integración sintética, distinta de SC-001.

## Registro de resultados

Crear validation.md durante implementación, separando fecha/comando/resultados JVM, revisión visual y ensayos reales. Marcar no ejecutado, bloqueado, fallido o aprobado por caso. No guardar capturas reales con glucosa ni usar logcat sin filtrar datos personales. Este plan no ejecuta pruebas Android, no acredita la autenticación física y no cierra criterios manuales.

## Estado de ejecución 2026-11-02

Suite completa y APK debug verificados; ver validation.md para recuento y comandos. No hay dispositivos ADB conectados y el único AVD instalado es Medium_Phone_API_37.0. No se ejecutaron MAN-01/02/03 ni se acredita SC-001/005. No instalar nuevos AVD ni alterar sensor para cerrar estas tareas automáticamente.

La pantalla sintética debug está en FirstGlucosePreviewActivity; iniciar con el componente com.example.wearg7/.FirstGlucosePreviewActivity en un entorno redondo disponible. «SINTÉTICO» permite recorrer estados sin Bluetooth; no es recepción real. La actividad y FirstGlucoseDebugApplication/EvidenceObserver están excluidos de release.

Para MAN-02 el observador se instala solo mediante la Application debug. En sesión de depuración inspeccionar únicamente result (Pending/Pass/Fail), nunca capturar campos ni payload personales. El punto de contraste de presentación es drawWithContent del texto de GlucoseScreen: compara lo que se dibuja con el oráculo independiente y sus timestamps. No se hizo ese contraste con sensor en esta ejecución. Las comparaciones independientes de campos y sus mutaciones se verificaron con pruebas JVM. La ruta de autenticación sigue requiriendo aceptación física NEXT-02.
