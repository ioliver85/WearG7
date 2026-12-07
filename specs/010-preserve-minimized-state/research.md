# Investigación
Decisión: distinguir ocultación de descarte explícito. Motivo: stop llama discardReading, que pasa Received a Idle incluso con conexión ya finalizada.
Alternativas: retener GATT en segundo plano exigiría servicio y otro alcance; persistir códigos/lecturas exigiría ciclo de vida cifrado y restauración independiente. No son necesarios para el fallo reproducible de retorno a misma instancia.
Sin incógnitas técnicas para esta corrección localizada.
