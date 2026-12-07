# Plan de respaldo durante Doze

El respaldo periódico de `PeriodicGlucoseCoordinator.kt` usa una espera separada del arranque sin referencia. En API 37, `FollowupWakeScheduler.kt` usa `ELAPSED_REALTIME_WAKEUP` y `setExactAndAllowWhileIdle` con el listener del servicio. Si Android o su configuración rechazan la variante, se arma la alarma exacta anterior con el mismo listener. Se conserva el arbitraje y la cancelación existentes.

`FollowupAdvertisement.kt` resume por escucha las entregas recibidas y los anuncios descartados por llegada tardía, falta de capacidad de conexión u otro filtro. El resumen se escribe al detener la escucha en compilaciones de depuración. El diagnóstico del intento identifica si se abrió por anuncio, respaldo o arranque sin referencia.

## Constitución

I. Se reutilizan el coordinador, el servicio y la escucha actuales. II. Se conservan la autenticación y la admisión. III. Los diagnósticos solo incluyen contadores, estados y tiempos. IV. Se verifican el arbitraje, compatibilidad y diagnósticos. V. Se conserva la interfaz y se cancela el respaldo con su propietario.
