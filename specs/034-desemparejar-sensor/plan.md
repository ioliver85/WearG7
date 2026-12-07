# Plan: Desemparejar sensor

## Contexto y estructura

Wear OS, Kotlin, Jetpack Compose y Gradle existentes. Se reutilizan las pantallas desplazables, el almacén de sesiones, la publicación cifrada y el acceso a ajustes Bluetooth. El ajuste requiere cambios en `app/src/main` y pruebas de regresión en `app/src/test`.

## Constitución

1. Evolución. La pausa y la reanudación conservan su flujo. El nuevo comando pertenece al almacén de sesiones.
2. Integridad. Separar progreso, fallo y éxito. Una confirmación bloquea admisiones antes del cierre.
3. Privacidad. Invalidar la caché y el selector cifrado, retirar el formato legado y recuperar candidatos huérfanos con la limpieza existente. El PIN, la lectura, el destino y la credencial siguen fuera de los registros.
4. Verificación. Probar almacenamiento, escrituras concurrentes y flujos activo y pausado. Compilar y diferenciar la validación física.
5. Reloj. Usar confirmación con acciones táctiles de al menos 48 dp y acceso público a ajustes Bluetooth.

## Diseño

- El almacén de sesiones bloquea la restauración y la entrada de lecturas antes de cancelar el servicio, el trabajo en primer plano, el envío pendiente y el aviso. Espera su cierre y persiste la intención inactiva antes de olvidar las credenciales.
- El propietario del almacenamiento espera a que acabe una publicación ya iniciada. El borrado confirmado elimina el selector y el formato legado, y descarta la caché. Los candidatos quedan fuera de la recuperación y se limpian con el catálogo existente.
- El resultado correcto muestra el formulario de alta vacío y la opción de abrir ajustes Bluetooth. Un fallo ofrece un reintento y mantiene bloqueada la entrada durante el proceso.
