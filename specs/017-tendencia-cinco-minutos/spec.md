# Tendencia entre lecturas de glucosa

Al consultar el seguimiento, la persona quiere saber cuánto ha cambiado su
glucosa desde la lectura anterior admitida de la misma sesión.

La implementación previa escalaba la tasa del sensor a cinco minutos. La
pantalla debe mostrar la lectura actual menos la anterior, incluso si se perdió
un ciclo. La diferencia se calcula en mg/dL. Con valores sintéticos, 100 tras
95 muestra «+5», 95 tras 100 muestra «-5» y dos valores iguales muestran «0».

La primera lectura y los pares que incluyan «BAJO» omiten la tendencia.
Un intento fallido o una lectura descartada conservan la última
lectura admitida y su tendencia. Las reglas de antigüedad y vigencia siguen
aplicándose.

## Lectura compacta

La primera lectura y las siguientes muestran el valor en grande, el cambio firmado
a su lado cuando se puede calcular y la antigüedad debajo, como «Hace 2 minutos».
Se conserva «BAJO» y se omite la antigüedad si es desconocida. Desde los diez
minutos la lectura sigue considerándose desactualizada. La espera inicial y la
intervención por un error se muestran en sus estados correspondientes.
