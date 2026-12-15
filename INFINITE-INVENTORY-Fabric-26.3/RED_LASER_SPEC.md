# Rayo rojo — especificación de diseño

Estado: **diseño documentado; todavía no implementado en el mod**.

## Controles y selección

- Tecla: **Impr Pant / PetSis (Print Screen)**.
- Primera pulsación: activa el modo de selección y muestra una caja visual tipo hitbox alrededor de los jugadores seleccionables.
- La selección no requiere línea de visión: se puede apuntar a un jugador aunque haya una pared entre ambos.
- Segunda pulsación, apuntando al jugador seleccionado: confirma el objetivo y dispara el rayo.
- El servidor debe validar la identidad del objetivo y los permisos antes de aplicar cualquier efecto. La selección del cliente nunca debe bastar para modificar el inventario de otra persona.

## Animación en tres frames

1. **Preparación:** el personaje adopta la posición inicial para disparar.
2. **Retroceso:** el personaje se desplaza hacia atrás para cargar el impulso.
3. **Lanzamiento:** el personaje se impulsa hacia delante con fuerza.

El tercer frame es **solamente animación**. No aplica un efecto adicional por sí mismo.

## Apariencia del rayo

- Color rojo y sección circular.
- Cuerpo cilíndrico, algo ancho, con punta cónica.
- Unión entre cuerpo y cono continua, sin anillo, costura ni línea visible.
- Punta ligeramente menos brillante que el resto.
- Sombreado en la parte inferior para conservar el volumen.
- Si hay una pared entre el origen y el objetivo, la animación representa visualmente que el rayo atraviesa/desgarra la pared. **No se modifican ni destruyen bloques reales.**

## Efecto de inventario solicitado

- El rayo no causa daño a la salud del jugador y no aplica Levitación al jugador.
- La regla propuesta selecciona hasta 10 objetos entre el inventario normal y el almacenamiento de INFINITE INVENTORY, pudiendo combinar ambos orígenes.
- Si hay menos de 10 objetos elegibles, se seleccionan solamente los disponibles.
- Los objetos seleccionados caen al suelo y reciben Levitación durante 200 segundos.
- Los objetos caídos deben persistir tras guardar y volver a cargar el mundo.
- Enfriamiento solicitado: 2000 segundos (33 minutos y 20 segundos).

## Protección de multijugador obligatoria

Antes de implementar el efecto de inventario, debe existir una autorización del servidor (por ejemplo, permiso de operador o modo de prueba consentido por todos los participantes). No se debe permitir que un cliente manipule directamente el inventario de otro jugador ni que un usuario sin autorización active el efecto contra otros jugadores.

## Pendiente de implementación y pruebas

- Registrar el keybind en el cliente.
- Implementar el estado de selección y las cajas visuales.
- Enviar la solicitud de disparo al servidor y validar objetivo, permisos y enfriamiento.
- Implementar la animación de los tres frames y el efecto visual de pared sin alterar bloques.
- Implementar el efecto de objetos con persistencia y temporizador.
- Probar en mundo individual y LAN/servidor, incluyendo guardado y recarga.

Este documento registra el comportamiento acordado; **no significa que el rayo ya funcione dentro del juego**.
