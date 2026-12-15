# INFINITE INVENTORY | Fabric 26.3

Mod para Minecraft Java con almacenamiento persistente de objetos por jugador.

## Funciones incluidas en esta versión de desarrollo

- Proyecto Fabric para Minecraft 26.3.
- Botón visible para abrir la pantalla del inventario infinito desde el inventario del jugador.
- Pantalla de almacenamiento con paginación.
- Acciones de guardar y retirar objetos del inventario propio.
- Datos persistentes por jugador y una primera implementación de recuperación de objetos tras morir.
- Flujo de GitHub Actions para generar el JAR de prueba.

## En desarrollo y pendiente de verificación dentro del juego

- Ajustar con precisión la posición del botón ∞: encima del escudo en supervivencia y encima del botón rojo de borrar en la pestaña del cofre del creativo.
- Sustituir los botones de texto por ranuras visuales nativas de Minecraft.
- Añadir una barra de desplazamiento visual y funcional.
- Incorporar el icono definitivo del mod.
- Probar almacenamiento, guardado al salir del mundo y recuperación tras morir en un mundo de prueba.

## Crear el JAR de prueba desde GitHub

1. Abre la pestaña **Actions**.
2. Espera a que termine el flujo **Build INFINITE INVENTORY**.
3. Entra en la ejecución correcta y descarga el artefacto `INFINITE-INVENTORY-Fabric-26.3`.
4. Dentro del ZIP encontrarás el JAR de prueba. No uses el archivo que termina en `-sources.jar`.

**Importante:** que el flujo termine correctamente confirma que el proyecto se pudo construir, no que todas las funciones estén verificadas dentro de Minecraft. Esta versión sigue en desarrollo.
