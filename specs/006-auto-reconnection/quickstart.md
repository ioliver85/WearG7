# Guía de validación

Estado 2026-11-02: implementación local y pruebas automatizadas disponibles; resultados y límites en [validation.md](validation.md). MAN-01..03 siguen pendientes; los escenarios siguientes son guía de ejecución, no aprobación física.

## Preparación

Desde raíz WearG7 con JDK compatible y SDK Android existentes. No actualizar herramientas. Disponer de reloj/sensor para ensayos físicos y superficies Wear redondas 192/227 dp para revisión visual. Usar fixtures sintéticos, nunca códigos/identificadores reales en archivos o logs.

Consultar [modelo](data-model.md), [sesiones](contracts/recovery-session.md) e [interfaz](contracts/recovery-ui.md). Conservar cambios locales previos; no hacer reset ni registrar/publicar sin instrucción.

## Verificación automatizada tras implementar

    .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain
    git diff --check

Revisar XML en app/build/test-results/testDebugUnitTest y registrar totales/fallos, comandos, entorno y límites en validation.md de esta funcionalidad. No asumir el total histórico como ejecución actual.

| Grupo | Escenario y resultado requerido | Cobertura |
| --- | --- | --- |
| AUTO-01 | Corte elegible tras Unique; búsquedas solo objetivo, otro sensor nunca conecta; dirección distinta no se infiere | FR-001/002, SC-004/005 |
| AUTO-02 | 4999/5000, 14999/15000 y 29999/30000 ms; no anticipación, tres intentos, ninguno cuarto | FR-003, SC-002 |
| AUTO-03 | 599999/600000 ms en pausa y cada fase; mensajes/cortes no renuevan; reloj civil no afecta | FR-004, SC-002 |
| AUTO-04 | Todas las categorías/fases de tabla; rechazo/timeout auth/servicios/guardado/desconocido detienen | FR-005/006, SC-003 |
| AUTO-05 | Nueva auth y publicación por sesión; histórico no abre glucosa; pendiente antes/después del corte bloquea, confirmación tardía no reanuda | FR-007/012, SC-003/004 |
| AUTO-06 | Cancelar/stop/onCleared en pausa y fases; padre cancelado no reintenta; cierre único y cero scan/router/GATT propios activos | FR-009/013, SC-003/004 |
| AUTO-07 | Datos/confirmaciones tardíos del hijo previo, corte simultáneo con lectura, terminal único, edad no rejuvenecida | FR-010/011, SC-005 |
| AUTO-08 | Diez ciclos con éxito, agotamiento, cancelación; una reserva total, sin propietario ajeno entre pausas | FR-012, SC-004 |
| AUTO-09 | Mapeos de progreso, contador, cuenta atrás y acciones; storage Active propio no oculta Cancelar | FR-008/015, preparación SC-006 |
| AUTO-10 | Sin nueva persistencia/exportación/logs personales, toString redactado, código no serializado | FR-014 |

Ejecutar también regresiones existentes de autenticación/publicación/primera lectura en la suite completa. Una prueba de sesión aislada puede mantener reintento manual como unidad interna; la integración de producción debe verificar el ciclo automático. No cambiar expectativas de seguridad para aceptar una sesión anterior.

## MAN-01 — Ensayo físico de recuperación (SC-001 y parte física SC-002/003)

1. Registrar versión de app, reloj/OS y versión/perfil de sensor si está disponible, sin identificadores personales. Confirmar requisitos y material válido introducido por el usuario fuera de registros.
2. Autenticar y llegar a espera de lectura. Provocar un corte temporal controlado manteniendo la app activa; no usar onStop ni apagar Bluetooth, pues son causas de parada.
3. Restituir disponibilidad dentro del primer minuto. Verificar objetivo por comparación efímera de dirección dentro de la herramienta de prueba, sin guardar la dirección. Verificar nueva aceptación remota, nuevo guardado y lectura actual antes de 600 s desde corte, sin acción del usuario.
4. Contrastar valor/unidad/edad mediante el mecanismo independiente de evidencia de 005, sin guardar lecturas/tramas personales. Registrar solo cumplimiento, duraciones y discrepancias, no valores personales.
5. Repetir tres veces consecutivas. Medir pausas desde los hitos definidos y terminación visible <=1 s; un ensayo fallido no cuenta como aprobado. Si el sensor cambia dirección o rechaza J-PAKE repetido, documentar incompatibilidad y detener aceptación de ese perfil; no añadir fallback.

Si no se puede provocar/observar el corte de forma controlada o no existe referencia independiente, marcar ensayo pendiente; una inyección sintética no cuenta como físico.

## MAN-02 — Agotamiento e intervención

Con app activa mantener sensor fuera de alcance: observar máximo tres intentos, pausas prescritas y fin <=600 s; recuperar disponibilidad después no inicia nada. En ensayos separados cancelar en pausa, apagar Bluetooth y perder permisos: actividad cesa y acción manual aplicable aparece. Resolver requisito o volver de ajustes no reinicia. Confirmar lectura exitosa seguida de cierre normal con cero recuperación.

## MAN-03 — Revisión visual/táctil (SC-006)

En 192 y 227 dp redondos recorrer pausa, intento, espera de lectura, cancelación, agotamiento, permisos y guardado pendiente. Comprobar legibilidad, scroll, objetivos >=48 dp y acciones sin bloqueo. Puede usarse preview debug con datos sintéticos; no es evidencia física del protocolo.

## Cierre

Crear validation.md al ejecutar, separando AUTO, visual y físico. Sin hardware, SC-001 y medidas físicas quedan pendientes; sin superficies Wear, SC-006 queda pendiente. No emitir aprobación global por solo compilar. Investigación y diseño documental no ejecutan estas comprobaciones.
