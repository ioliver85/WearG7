# Contrato interno de desemparejamiento

- La interfaz solicita confirmación antes de invocar el comando. Cerrar la confirmación no envía comandos.
- El almacén admite una operación simultánea. Bloquea la entrada de lecturas y el arranque antes de cerrar la sesión. Solo declara éxito tras persistir la intención inactiva y confirmar el borrado de credenciales.
- El propietario de credenciales serializa el borrado tras la publicación previa. Un resultado positivo impide recuperar la referencia actual y la anterior. Un fallo impide reutilizar la caché y admite otro intento de borrado.
- El acceso a Bluetooth lanza los ajustes del sistema. El usuario decide allí qué vínculo retirar.
