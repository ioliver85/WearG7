# Escaneo periódico por ventana

El escaneo activo puede empezar 30 segundos después de la hora prevista y el seguimiento actual puede abrir búsquedas adicionales tras un fallo.

Con una lectura de referencia, el reloj debe empezar el escaneo antes de la hora prevista. Si termina sin una lectura nueva, debe conservar la última muestra y esperar la siguiente ventana de la cadencia de cinco minutos. Un despertar tardío solo usa el tiempo restante de la ventana vigente. Sin referencia, la restauración busca el sensor para establecer la cadencia.
