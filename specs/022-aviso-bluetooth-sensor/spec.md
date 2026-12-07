# Especificación del aviso de Bluetooth al buscar un sensor

**Fecha** 2026-11-15  
**Estado** Borrador  
**Solicitud** Explicar en el reloj qué hacer si el sensor ya se usa en otro dispositivo.

## Escenarios de usuario y pruebas

### Historia 1 — Preparar el otro dispositivo antes de buscar (P1)

Como persona que quiere conectar el sensor al reloj, quiero saber qué hacer si ya lo uso con un móvil u otro dispositivo, para que el reloj pueda conectarse.

**Prioridad** El aviso permite actuar antes del intento de conexión.

**Prueba independiente** Con el sensor en uso en otro móvil, iniciar una búsqueda manual y comprobar que el aviso aparece antes de buscar.

**Escenarios de aceptación**

1. **Dado** que uso el sensor en otro móvil, **cuando** inicio una búsqueda manual, **entonces** veo qué Bluetooth apagar y puedo pulsar **Buscar sensor** cuando esté listo.
2. **Dado** que ningún otro dispositivo usa el sensor, **cuando** veo el aviso, **entonces** puedo pulsar **Buscar sensor** directamente.
3. **Dado** que veo el aviso, **cuando** pulso **Cancelar** o vuelvo atrás, **entonces** regreso a la pantalla anterior sin iniciar la búsqueda.

### Casos límite

- Si desconozco si otro dispositivo usa el sensor, puedo continuar sin confirmar su estado.
- Si continúo con el otro dispositivo todavía conectado, la búsqueda sigue el flujo habitual y muestra el resultado que corresponda.
- La reconexión automática transcurre sin mostrar el aviso.

## Requisitos

### Requisitos funcionales

- **FR-001** La app DEBE mostrar el aviso antes de cada búsqueda manual de emparejamiento, incluidos los reintentos que inician una nueva búsqueda.
- **FR-002** El aviso DEBE explicar en español y en lenguaje cotidiano cuándo apagar el Bluetooth, en qué dispositivo y para qué. Texto de referencia:

  > Si usas este sensor en un móvil u otro dispositivo, apaga el Bluetooth de ese dispositivo para que el reloj pueda conectarse. Deja encendido el Bluetooth del reloj.

- **FR-003** La app DEBE ofrecer **Buscar sensor** para continuar. **Cancelar** o volver atrás DEBEN cerrar el aviso sin iniciar la búsqueda.
- **FR-004** La app DEBE reservar el aviso para búsquedas manuales de emparejamiento.

## Criterios de éxito

### Resultados medibles

- **SC-001** En los tres escenarios de aceptación, el aviso se muestra antes de buscar y la búsqueda empieza únicamente al pulsar **Buscar sensor**.
- **SC-002** Al menos 4 de 5 personas sin conocimientos técnicos identifican, leyendo el aviso sin ayuda, qué Bluetooth deben apagar y cuál debe seguir encendido.
- **SC-003** En una prueba de reconexión automática aparecen cero avisos de este tipo.

## Supuestos

- Actualmente el flujo de emparejamiento inicia la búsqueda, ofrece reintentos y muestra «Buscando sensor...». El aviso previo es el comportamiento nuevo.
- Se adopta un aviso preventivo y condicional. La persona decide si necesita seguir la indicación según dónde use el sensor.
- Quedan pendientes la comprobación de legibilidad y navegación en el reloj y la prueba con un sensor y otro dispositivo.
