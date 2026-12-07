# Plan

Calcular la diferencia en el coordinador al admitir una lectura y publicarla
junto a esa lectura. Conservar ambos datos al cambiar la fase del seguimiento.
Compartir el formato entre pantallas y adaptar el observador de primera lectura.
El protocolo y las reglas de admisión se conservan. El cambio funciona en memoria
y no requiere permisos ni dependencias. Verificar con valores sintéticos la
admisión, los signos, la ausencia de tendencia, la recuperación y la antigüedad.
Ejecutar las pruebas unitarias y compilar el APK. Revisar la pantalla en el reloj.

# Presentación compacta

Compartir una vista Compose entre la primera lectura y el seguimiento. Reutilizar
el cálculo de antigüedad, el cambio admitido y los observadores de dibujo.
Verificar los formatos con las pruebas unitarias y compilar la APK.
