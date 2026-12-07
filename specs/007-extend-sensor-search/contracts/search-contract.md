# Contrato de búsqueda inicial

## Interfaz de usuario

| Situación | Resultado visible | Acción |
| --- | --- | --- |
| Buscando, sin candidato, antes de 600 s | Buscando sensor... | Cancelar |
| Candidato aceptado antes del límite | Conectando... y validación posterior | Cancelar |
| Sin hallazgo al llegar a 600 s | No se encuentra el sensor; indicación de acercar y reintentar | Reintentar |
| Cancelación | Estado de reposo vigente | Conectar sensor |
| Error o requisito perdido | Causa y recuperación correspondiente | Acción vigente para esa causa |

Con pantalla activa, transiciones visibles en un máximo de un segundo. No contador nuevo. Hallazgo no equivale a autenticación ni recepción de glucosa.

## Puertos internos afectados

- CandidateScanner.findInitialSensor(budget: ManualSearchBudget): búsqueda manual explícita con primer candidato admisible y máximo manualScanMs. Operación nueva obligatoria; adaptar implementadores y dobles. No delegación silenciosa al selector antiguo.
- CandidateScanner.findSensor(): comportamiento de ventana vigente para consumidores de recuperación.
- CandidateScanner.findSensor(target): conserva selección dirigida y rechazo de conflictos; jamás sustituir por búsqueda libre.
- G7StateMachine dirige la llamada según modo explícito y mantiene continuidad del target.
- SessionAttempt aplica cota manual sin watchdog inicial de 60 s durante búsqueda; después del hallazgo arma ese watchdog. En recuperación mantiene su presupuesto previo a búsqueda.

El origen monotónico se establece una vez por búsqueda manual. Si hay cotas en puerto y sesión, se propaga el origen/presupuesto restante, no se conceden 600 s adicionales por capa. A tiempo igual al vencimiento se rechaza un candidato aún no aceptado. La aceptación anterior al límite cierra el plazo y desarma su timeout antes de limpiar la fuente; una limpieza que cruce el segundo 600 no invalida el hallazgo. Antes de conectar se comprueban cancelación y vigencia del recorrido, sin volver a aplicar ese plazo. Una aceptación/cancelación/vencimiento ya resuelta no puede ser sobrescrita.

## Limpieza y compatibilidad

Cancelar la fuente ejecuta stopScan en finally. Cancelación comprobada antes de abrir GATT. Reintentar solo tras liberar el recorrido anterior. Preservar bloqueo de guardado incierto y protección de credenciales.

Se conservan ventana de recuperación de 12 s, límite inicial de 60 s por intento automático, plazo global de diez minutos desde desconexión, tres intentos y pausas 5/15/30 s. Sin cambios de protocolo, UUID, unidades ni reglas de glucosa.

## Correspondencia con requisitos

FR-001/002/004/006: plazo, agotamiento y exclusión; FR-003/007: aceptación y presupuesto posterior; FR-005/008: terminación y UI; FR-009: aislamiento de recuperación; FR-010: privacidad del modelo efímero.
