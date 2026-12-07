# Contrato de evidencia independiente — NEXT-03

## Referencia de contraste

Observador solo debug, con acceso efímero al mensaje original de control, hora monotónica de su callback, confirmación de solicitud, instante de admisión y estado realmente presentado en el primer frame y en los cambios de vigencia. No basta observar el modelo que alimenta UI: contrastar también valor/unidad/texto/estado que la pantalla presenta, mediante un punto debug de presentación o inspección del frame, identificado en el informe. Nada se registra ni persiste salvo PASS/FAIL, tiempos y condiciones no identificativas. Liberar buffers y referencias al terminar; no prolongar retención de glucosa de producción.

El oráculo interpreta directamente bytes por índices y aritmética propia, sin invocar G7EgvParser, GlucoseAdmissionPolicy, ReadingFreshness ni funciones de formateo/validación de producción. Su comportamiento esperado procede de la tabla del contrato de datos, no de valores retornados por producción. Puede compartir reloj y fixture de entrada, nunca resultados calculados. Copiar/renombrar helpers de producción no constituye independencia.

Para un resultado válido, comprobar la glucosa a partir de los 12 bits inferiores, la unidad mg/dL y el texto «Tendencia no disponible» de la primera lectura. Comprobar por separado el nibble alto, status/state y el dominio de tiempo conforme al perfil. Una mutación que invalide el mensaje no puede producir un resultado actual.

## Edad y tiempos

Sea r el instante monotónico del callback completo, w el del callback exitoso de escritura y f el frame presentado; a=uint16LE(bytes10..11)*1000.

- Edad esperada en instante t: a+(t-r). Ningún cambio civil ni demora de confirmación modifica r.
- La edad interna contrastada en el instante de su muestra debe coincidir exactamente con la fórmula. Para el texto visible «Hace N min» se admite exclusivamente el intervalo entero entre floor(edad(f-1000)/60000) y floor(edad(f)/60000), usando max(r,f-1000) como instante inicial si fuera anterior a recepción. Es la tolerancia por refresco<=1s, no una tolerancia genérica de un minuto.
- Clasificación actual si edad<600000ms. Desde alcanzar600000 se permite como máximo1000ms para el cambio visible; después debe ser desactualizada. Un dato ya antiguo al admitirlo nunca puede mostrarse como éxito actual.
- r, w e instante de admisión deben ser anteriores a deadline=start+120000. Fallo o ausencia de confirmación invalida el resultado, aunque exista payload. Primer frame de resultado no antes de max(r,w) ni después de max(r,w)+1000ms.
- Usar el instante de medición original para las comparaciones de edad; el frame puede llegar hasta1s después de terminar recepción. Esta latencia de render no extiende la ventana de admisión de120s.

## Validación del observador antes del ensayo físico

Con entradas sintéticas conocidas, exigir PASS para ruta correcta y FAIL por cada mutación independiente: glucosa presentada desplazada1mg/dL; unidad incorrecta; edad interpretada como minutos; displayOnly tomado de info; estado inválido presentado como éxito; tendencia desconocida presentada como cero; aviso de vigencia retrasado>1s; presentación>1s tras max(r,w); éxito antes de confirmación o tras deadline. Añadir casos correctos a ambos lados del límite de minuto/600s para verificar la tolerancia. Mutar la salida o interpretación de producción manteniendo originales inmutables en la entrada del oráculo.

En hardware registrar únicamente resultado de comparaciones y tiempos, sin payload/valor/identidad. Si no puede observarse el mensaje original, la confirmación o el frame presentado de forma independiente, el criterio correspondiente permanece pendiente. El contraste verifica coherencia con el perfil local y el mensaje recibido; no demuestra una semántica normativa completa ni exactitud clínica del sensor.
