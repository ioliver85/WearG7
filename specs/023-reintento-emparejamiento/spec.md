# Reintento de emparejamiento con el mismo sensor

Cuando falla la primera conexión con un sensor identificado, WearG7 vuelve a intentarlo con ese sensor sin borrar sus datos.

- Los fallos transitorios de conexión, autenticación o vínculo activan un reintento dirigido con los plazos existentes por intento. Si se agota el plazo completo de autenticación durante la recuperación, se pide intervención.
- Si Android está vinculando, la sesión espera a que termine. Aprovecha un vínculo establecido o solicita uno nuevo si Android vuelve al estado sin vínculo.
- Al cerrar, la sesión libera el observador e intenta cancelar su solicitud propia cuando Android lo permite.
