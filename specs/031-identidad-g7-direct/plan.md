# Plan de implementación

Enlazar la etiqueta de la aplicación con «G7 Direct» en `strings.xml`. Redibujar la vista previa elegida como vector de Android con la gota y la curva, sobre un fondo azul noche. Usar un icono adaptativo para las dos referencias de icono del manifiesto. El sistema aplica la máscara circular.

## Revisión de la constitución

- **I** Se reutilizan el manifiesto y los recursos de la app actual, con su identificador de paquete.
- **II y III** El cambio se limita a los recursos de presentación, sin impacto en datos, estados ni credenciales.
- **IV** Ejecutar las pruebas unitarias, construir la APK y comprobar su etiqueta, recursos de icono e identificador.
- **V** Comprobar el icono y el nombre en el menú de Wear OS. La silueta se centra dentro de la zona segura del icono adaptativo.