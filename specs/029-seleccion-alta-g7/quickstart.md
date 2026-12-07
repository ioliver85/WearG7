# Verificación

Ejecutar `.gradlew.bat :app:testDebugUnitTest :app:assembleDebug`.

En el reloj, iniciar el alta con dos sensores cercanos, comprobar que un fallo local antes del vínculo puede llevar a otro candidato y que solo el sensor aceptado queda en seguimiento. Probar también la cancelación y el caso con un único candidato.

## Resultado del 20 de noviembre de 2026

- Pruebas unitarias y ensamblado debug completados. 431 pruebas, cero fallos y cero omitidas.
- Se verificaron la prioridad del anuncio alternativo, el cierre de la sesión anterior, el reintento del candidato original, el vencimiento, la cancelación y la preservación del objetivo después de confirmar el alta.
- Pendiente de probar el alta con dos sensores físicos en el Pixel Watch 3.
