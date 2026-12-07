# Investigación de diseño del estudio

Fecha: 2026-10-29. Estas decisiones resuelven cómo ejecutar la feature documental; no equivalen al estudio completo del protocolo ni a una evaluación final de licencias.

## D-01: fuente inmutable y localizadores por símbolo

**Decisión**: Usar el repositorio público j-kaltes/Juggluco y comprobar, al iniciar el estudio, el commit candidato `d8233ce3fe18ae57031a670c0c23677426733830` observado en la conversación. Fijar revisión, fecha, ruta, símbolo y líneas; si se elige otra revisión, justificarlo antes de comparar. Enlaces definitivos a commit, no a primary.
**Motivo**: Permite reproducir observaciones sin depender del estado futuro de una rama. No se ha vuelto a consultar el repositorio remoto en esta planificación.
**Alternativas**: Seguir siempre la última rama impide reproducibilidad; copiar el repositorio dentro de app introduce código ajeno fuera de alcance. Puede emplearse una copia temporal de lectura fuera de app, sin versionar fuentes externas.

## D-02: base local y preservación

**Decisión**: Registrar HEAD, estado y hashes antes/después; preservar diferencias preexistentes. Usar revisión y símbolo para fuentes locales, complementados por hash si hay cambios sin commit.
**Motivo**: HEAD actual es `25f44f6c78ad9d96ee52191f6cf7e937634ea39f`; la documentación 001 está sin registrar. El motor guarda una clave y la orquestación cierra GATT; la prueba sintética comprueba tamaño y comandos, no aceptación del sensor.
**Alternativas**: Resetear o hacer commit automático alteraría trabajo ajeno; dar por vigente un inventario sin inspeccionar perdería diferencias actuales.

## D-03: evidencia y conclusiones separadas

**Decisión**: Asignar IDs estables a fuentes, elementos, hallazgos, candidatos, incertidumbres y siguientes alcances. Cada afirmación tiene nivel de evidencia; clasificación comparativa y recomendación son campos distintos.
**Motivo**: La coincidencia de código no demuestra funcionamiento ni autoriza reutilización. Dos implementaciones con pruebas internas coincidentes pueden compartir un error.
**Alternativas**: Un relato sin matriz dificulta cobertura; una base de datos o herramienta nueva añade complejidad innecesaria.

## D-04: condiciones de reutilización por candidato

**Decisión**: Examinar licencia raíz, cabeceras, avisos, procedencia y dependencias relevantes con fuentes primarias durante el estudio. Separar uso privado, incorporación/adaptación y distribución en el análisis; no elegir ahora licencia para WearG7.
**Motivo**: El encargo solicita documentar condiciones, no adoptar una licencia ni publicar. Los conflictos se registran con decisiones bloqueadas, sin afirmaciones legales no sustentadas.
**Alternativas**: Asumir permiso por ser público o imponer licencia automáticamente no satisface FR-008/009. Si la fuente no permite concluir, se deja investigación adicional concreta.

## D-05: incertidumbres permitidas y cierre riguroso

**Decisión**: Resolver aquí las decisiones de diseño; dejar las incógnitas de protocolo para el estudio con evidencia, consecuencia y vía de resolución. Un resultado puede estar completo documentalmente y seguir sin validación física, pero no estar completo si falta inspeccionar cobertura por fuentes inaccesibles.
**Motivo**: Respeta FR-007/010 y la constitución sin exigir hardware ni simular certeza.
**Alternativas**: Bloquear toda planificación por no tener sensor o dar por concluido el protocolo con hipótesis impide una entrega honesta y útil.

## D-06: validación proporcional

**Decisión**: Revisar fuentes, coherencia, enlaces, IDs, cobertura, privacidad y preservación. No ejecutar Gradle ni añadir pruebas Android. Las comprobaciones sintéticas futuras que aporten valor se describen; no se generan fixtures ni código en esta feature.
**Motivo**: Solo cambia documentación. Una compilación no validaría ni licencias ni el protocolo externo.
**Alternativas**: Repetir pruebas Android sin cambios no acredita los objetivos; declarar interoperabilidad por tests sintéticos contradice la constitución.

No quedan incógnitas de diseño que requieran una decisión del usuario antes de generar tareas. Investigación del protocolo, condiciones por archivo y conclusiones comparativas siguen siendo el trabajo a ejecutar.
