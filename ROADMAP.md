# Roadmap: renovación visual y de UX

Inicio: 2026-11-28. Alcance: Forge 1.20.1 y NeoForge 1.21.1, todos los apartados. Orden: base → Studio → Recetas → el resto según uso.

## Reglas para todas las fases

- **Las dos versiones en el mismo cambio.** Ninguna fase se da por cerrada si falta una.
- **El color sale del tema.** El jugador elige el tema en Ajustes, así que ninguna pantalla escribe un color a mano: usa los tokens de `KveGuiStyle`. Cada cambio se prueba en Bronze, Dark y White.
- **Textos en `Lang`**, en `en_us`, `es_es` y `es_mx`.
- **DESIGN.md manda**: botones con texto, Guardar · Más ▾ · Eliminar, una ventana con un solo título y nada repetido.
- Una fase está terminada cuando: compila y pasa los tests en las dos versiones, tiene su lista de pruebas en el juego y está anotada en el CHANGELOG.

---

## Fase 0: preparar el terreno

1. Cerrar el cambio pendiente (comentarios en inglés, AE2 y Ender IO): build verde en las dos versiones y commit tuyo.
2. **Ordenar la GUI de 1.20.1 en los mismos subpaquetes que 1.21.1** (`recipe/`, `mob/`, `loot/`, `tag/`, `properties/`…). Hoy 1.20.1 tiene ~150 archivos en una sola carpeta, y eso obliga a portar cada cambio a mano.
3. Script `tools/compare-versions` que lista, archivo por archivo, qué difiere entre 1.20.1 y 1.21.1, para portar sin perder nada.
4. Línea base: cantidad de tests, cantidad de colores escritos a mano (hoy 684) y textos fijos (hoy 31).

## Fase 1: sistema de diseño (KveGuiStyle v2)

**Tokens semánticos** que se derivan del tema activo: superficie, superficie elevada, borde, texto, texto secundario, acento, selección, hover, y estados OK / aviso / error / info.
- Reemplazar los 684 colores escritos a mano por tokens.
- Un test de arquitectura que falla si aparece un color nuevo en `gui/` fuera de `KveGuiStyle`.

**Componentes nuevos**, todos con texto y adaptados a la escala:
| Componente | Reemplaza |
|---|---|
| Interruptor y casilla con etiqueta | botones "Algo: SÍ/NO" |
| Selector segmentado | filas de botones de tipo/modo ("Shaped / Shapeless", "Modo: …") |
| Fila de campo: etiqueta · campo · "antes: X" · restablecer | las filas armadas a mano en Items, Mobs y Bloques |
| Encabezado de sección | títulos con línea dibujados en cada pantalla |
| Estado vacío: texto + acción | paneles vacíos ("Selecciona una entrada…") |
| Chip / etiqueta de tipo o mod | textos sueltos de colores |
| Mensaje de validación en línea | avisos al pie que no dicen dónde está el problema |

**Etiquetas que no se cortan**: el ancho de la columna de etiquetas se mide, y si algo no entra se parte en dos líneas o muestra un tooltip.

**Espaciado**: múltiplos de 4 en constantes de `Layout`, no números sueltos.

## Fase 2: Studio (la ventana principal)

- **Pestañas agrupadas** con separación visible: Contenido (Recetas, Tags, Loot) · Items y seres (Propiedades, Mobs, Comercios) · Mundo (Estructuras, Generación) · Lógica (Eventos, Archivos).
- **Contador de pendientes en cada pestaña** (usa `PendingDomain`).
- **Buscador global (Ctrl+K)** basado en el hub de Herramientas: abre una pestaña, una herramienta, un item o una receta.
- La barra inferior muestra cuántos cambios hay por área, y Aplicar lleva su cuenta.
- Al volver, el Studio recuerda la última pestaña y la selección de cada editor.

## Fase 3: Recetas (prioridad)

**Orden y UX**
- **Lista de la izquierda**: nombre visible del resultado (no el id cortado), ícono, chip del mod y del tipo, y los filtros del navegador (Todas / Vanilla / Mods / Shovel JS / Quitadas).
- **Tipo de receta** como selector segmentado, con nombres legibles (`VANILLA_SHAPED` → "Con forma"). "Otros mods" abre el selector con el ícono de cada estación.
- **La grilla crece con el espacio disponible**: slots grandes y la estación a la derecha como vista principal.
- **El id deja de contradecirse**: si está vacío, se muestra el id que se va a generar, y desaparece el error "id vacío".
- **Errores en su lugar**: el slot o campo con problema se marca, y la lista de problemas permite saltar a cada uno.
- Deshacer y Rehacer con texto. La fila de pincel con su etiqueta y una explicación.
- Atajos: Ctrl+S guardar, Ctrl+Z / Ctrl+Y, Ctrl+D duplicar, Supr vaciar el slot.

**Features nuevas**
- Panel plegable con el **JS / JSON que se va a escribir**, en vivo.
- **Patrones rápidos**: bloque 3×3 / 2×2, herramientas, armadura, losa, escaleras y vallas a partir de un material.
- **Receta inversa** (bloque → 9 items) en un clic.
- **Conflictos en línea**: si otra receta usa los mismos ingredientes, se avisa en el editor con un enlace a ella.

**Máquinas**
- Partir `MachineRecipeEditScreen` (2.6k líneas) por familia de estación, con la misma estructura que el crafteo.

**Verificación**
- Tests golden de exportación para cada tipo de receta con plantilla.
- Prueba en el juego: crear, editar, quitar y aplicar una receta de cada tipo de vanilla y de Create, Mekanism, AE2 y Ender IO.

## Fase 4: Items, bloques y creadores

- Filas de campo con "antes: X" y restablecer, e interruptores en vez de SÍ/NO.
- "Modificados" pasa a ser un filtro de la grilla principal, no una segunda lista.
- La grilla de items muestra el nombre al pasar el mouse y tiene filtros por mod y categoría.
- **Nuevo**: vista previa del tooltip final del item, y editar varios items seleccionados a la vez.
- Creadores de item, bloque y fluido: los mismos componentes y una vista previa más grande.

## Fase 5: Mobs

- Se quita la lista de modificados repetida: pasa a ser un filtro.
- Vista previa más grande, que se gira con el mouse, y textos de ayuda sin cortar.
- **Nuevo**: presets (élite, jefe, más rápido, más débil) y comparación lado a lado con los valores de vanilla.

## Fase 6: Loot

- El panel derecho siempre muestra algo útil: la entrada elegida o, si no hay ninguna, el resumen de la tabla con la probabilidad de cada item.
- **Nuevo**: el simulador dentro del editor (probabilidad y cantidad esperada por item) y arrastrar entradas entre pools.

## Fase 7: Tags

- Agregar y quitar en dos columnas, con un resultado "antes → después" de los miembros.
- Tipo y modo como selectores segmentados.
- **Nuevo**: ver dónde se usa el tag (recetas, loot) sin salir del editor.

## Fase 8: Comercios, Estructuras, Generación de mundo, Eventos y Archivos

- Cada uno pasa a los componentes nuevos.
- Se revisan los paneles vacíos y los textos cortados.
- Se anotan las mejoras propias de cada uno al llegar, con el mismo formato que las fases anteriores.

## Fase 9: Ajustes y primeros pasos

- Ajustes por secciones (Apariencia, Flujo de trabajo, Rendimiento, Atajos), con interruptores y un buscador.
- **Vista previa del tema en vivo** y selector de color con muestras rápidas, además del campo #RRGGBB con su etiqueta.
- Repasar el recorrido de bienvenida (`StudioOnboardingScreen`) con el Studio nuevo.

## Fase 10: verificación final

- Build y tests en las dos versiones, y revisión de código del diff completo.
- Lista de pruebas en el juego por apartado, en `docs/pruebas-en-juego.md`.
- Actualizar DESIGN.md, CHANGELOG, la wiki de `Brain/Brain2` y las capturas de CurseForge.

---

## Estado

| Fase | Estado |
|---|---|
| 0. Preparar el terreno | hecho (2026-11-28); falta el commit del cambio previo, que hace el usuario |
| 1. Sistema de diseño | hecho (2026-11-28); los componentes se adoptan pantalla por pantalla desde la fase 3 |
| 2. Studio | hecho (2026-11-28); falta la prueba en el juego (ver abajo) |
| 3. Recetas | hecho en parte (2026-11-28): editor de crafteo listo; quedan el editor de máquinas y los errores marcados en el slot |
| 4. Items y bloques | hecho en parte (2026-11-28): etiquetas, interruptores, filtro de modificados; quedan la vista previa del tooltip y quitar la lista repetida |
| 5. Mobs | hecho en parte (2026-11-28): presets, filtro, etiquetas; queda la vista previa más grande |
| 6. Loot | hecho en parte (2026-11-28): resumen de probabilidades; queda arrastrar entradas entre pools |
| 7. Tags | hecho (2026-11-28): selectores de tipo y modo, Activo como interruptor, "¿Dónde se usa?" |
| 8. Resto de editores | hecho en parte (2026-11-28): Comercios y Eventos; quedan Estructuras, Generación de mundo y Archivos |
| 9. Ajustes | hecho en parte (2026-11-28): interruptores, selectores y muestras de tema; queda el buscador |
| 10. Verificación final | pendiente |

### Pruebas en el juego de las fases 0 a 2

Hacer en las dos versiones (`runClient`), con los temas Bronze, Dark y White:

- [ ] Abrir cada pestaña del Studio: nada se ve roto después del cambio de paquetes de 1.20.1.
- [ ] Recorrer Recetas, Items, Mobs, Loot, Tags y el hub en el tema **White**: ningún texto blanco sobre fondo blanco, y el hover se ve.
- [ ] Hacer un cambio en Recetas y otro en Mobs: cada pestaña muestra su propio chip ("1"), Propiedades no cuenta el del mob, Aplicar muestra "2" y la barra dice "Recetas 1 · Items 1".
- [ ] Clic en el texto de la barra inferior: abre el diff.
- [ ] Ctrl+K: aparece el buscador. "loot" muestra "Ir a Loot". "diamond" muestra "Recetas de…" y "Propiedades de…" con su ícono, y los dos abren lo correcto.
- [ ] El atajo Ctrl+K aparece en Ajustes → Atajos, se puede cambiar y sobrevive al reinicio.
- [ ] Elegir un mob en Mobs, cerrar el Studio (Esc) y abrirlo con la tecla: sigue en Mobs con el mismo mob. Salir del mundo y entrar a otro: el Studio empieza de cero.
- [ ] Botón de aviso (Conflictos, en Recetas): se ve en ámbar en los tres temas.

### Fases 3 y 4: qué se hizo y qué queda

Hallazgo: varias features que el plan daba por nuevas ya existían, escondidas en "Más ▾ → Herramientas…": plantillas por material (3×3, 2×2, herramientas, armadura, escaleras, losa, puerta…), receta inversa, variantes de horno y copiar como KubeJS. La edición de varios items a la vez también existe ("Edición masiva" en el hub). El trabajo fue hacerlas visibles, no rehacerlas.

Hecho en Recetas (crafteo):
- Modo (Crafteo / Máquina) y tipo (Con forma / Sin forma / Otros mods…) como selectores segmentados.
- Nombre legible del tipo ("Mesa de crafteo · Con forma") en vez de `VANILLA_SHAPED`.
- La grilla 3×3 crece con el espacio, hasta 30 px por slot. Las grillas grandes (Extended Crafting) quedan como estaban.
- El id ya no se contradice: el campo vacío muestra "automático: shovel_js:…" y desaparece el aviso "id vacío".
- Deshacer y Rehacer con texto.
- La lista muestra el nombre del resultado y, en gris, el id.
- Al pasar el mouse por el aviso de problemas se ven todos.
- Panel "Código en vivo" con el script que escribe Guardar, con su interruptor.
- Plantillas, Receta inversa y Copiar como KubeJS directamente en "Más ▾".

Hecho en Propiedades (items, bloques y creadores):
- Las etiquetas usan el ancho real y se parten en dos líneas en vez de cortarse. El "=" / "+" de cada atributo va en una columna fija junto al campo.
- Rareza e Ignífugo ya no repiten su etiqueta: la rareza muestra solo el valor traducido ("Épico") y lo de sí/no son interruptores.
- Todos los "Nombre: SÍ/NO" de Bloques y de los creadores de item, bloque y fluido son interruptores.
- Filtro "Modificados" junto al buscador de la grilla de items.

Queda para una próxima vuelta:
- Partir `MachineRecipeEditScreen` (2.6k líneas) por familia de estación. Es un refactor grande sin cambio visible; conviene hacerlo con calma y su propia prueba en el juego.
- Marcar en el slot el ingrediente que causa cada error (hoy la validación devuelve texto, no posiciones).
- Conflictos mientras se edita: hoy se avisa al guardar.
- Vista previa del tooltip final del item.
- Quitar la lista de modificados de la derecha, ahora que existe el filtro. La dejé para no romper el flujo hasta que lo pruebes.

### Pruebas en el juego de las fases 3 y 4

- [ ] Recetas: cambiar entre Con forma, Sin forma y Otros mods. Volver a hacer clic en "Otros mods" con un tipo ya elegido reabre el selector.
- [ ] Recetas: Crafteo ↔ Máquina sigue funcionando desde el selector de modo.
- [ ] Recetas: la grilla 3×3 se ve grande y se puede hacer clic, clic derecho, pintar con el pincel y arrastrar en todos sus slots. Una grilla de Extended Crafting (5×5 o más) se ve como antes.
- [ ] Recetas: con el id vacío y un resultado elegido, el campo dice "automático: shovel_js:…"; al guardar se usa ese id.
- [ ] Recetas: el panel "Código en vivo" se actualiza al poner ingredientes; el interruptor lo oculta; en ventanas angostas el panel no aparece y nada se superpone.
- [ ] Recetas: "Más ▾ → Plantillas…" abre directo en plantillas; "Receta inversa" con 9 lingotes → 1 bloque crea la inversa, y sin ingrediente único avisa.
- [ ] Items: "Dureza de armadura" y las otras etiquetas largas se leen completas; el "=" queda alineado en todas las filas.
- [ ] Items: Rareza muestra "Épico", etc.; Ignífugo como interruptor guarda bien.
- [ ] Items: "Modificados" filtra la grilla y vuelve a mostrar todo al apagarlo.
- [ ] Bloques y creadores: cada interruptor cambia lo que dice su etiqueta y se guarda.

### Fases 5, 6 y 7: qué se hizo y qué queda

- **Mobs**: presets Élite, Jefe, Rápido y Débil en "Más ▾", calculados sobre los valores vanilla (no se acumulan). Filtro "Modificados" en la lista. Etiquetas de stats que se parten en dos líneas. La ayuda de colores a todo el ancho. Dentro del Studio ya no se repite "Sin cambios pendientes".
- **Loot**: sin una entrada elegida, el panel derecho muestra "Qué suelta" con cada item, su probabilidad de caer al menos una vez y la cantidad. Las condiciones de jugador se marcan con *. El cálculo vive en `LootOdds` (común, con 4 tests).
- **Tags**: tipo (Item / Bloque / Entidad / Fluido) y modo (Agregar / quitar · Reemplazar) como selectores segmentados. Activo como interruptor. "¿Dónde se usa?" en "Más ▾".
- Queda: la vista previa del mob más grande (el layout tiene un ancho fijo, `RENDER_W`), arrastrar entradas entre pools de loot y quitar la lista de mobs modificados de la derecha.

### Pruebas en el juego de las fases 5 a 7

- [ ] Mobs: "Más ▾ → Preset: Jefe" sobre un zombi pone 100 de vida y doble daño. Aplicarlo dos veces da lo mismo. Desde otra pestaña de stats, salta a Stats.
- [ ] Mobs: "Modificados" filtra la lista; las etiquetas largas se leen enteras; la ayuda "usa & para colores" se ve completa.
- [ ] Loot: sin entrada elegida, el panel derecho lista los items con su %. Con un pool "Azar 50%" el item muestra 50%; con "Matado por jugador" aparece el *.
- [ ] Tags: cambiar el tipo con el selector limpia el tag y avisa; cambiar el modo a Reemplazar oculta la columna de quitar; "¿Dónde se usa?" abre la búsqueda con el #tag.

### Fases 8 y 9: qué se hizo y qué queda

- **Comercios**: "Oferta activa" es un interruptor.
- **Eventos**: "Una vez por jugador" y "Fijar saturación" son interruptores. "Curar al máximo / una cantidad" es un selector segmentado.
- **Ajustes**:
  - Las diez opciones de sí/no son interruptores.
  - Tamaño de letra (50 %–125 %) y Tamaño de la interfaz (Auto · Juego · 1×–4×) son selectores con todas las opciones a la vista.
  - El tema se elige con muestras de color, una por tema más los colores propios guardados. Un clic lo aplica y la pantalla se repinta en vivo.
  - En la ventana angosta (Ajustes abierto fuera del Studio) vuelven los botones anteriores.
- Queda:
  - **Estructuras, Generación de mundo y Archivos**: no tienen botones de sí/no; necesitan una revisión visual con capturas.
  - **Buscador de Ajustes**: la pantalla calcula su alto con una lista fija de filas, así que filtrar exige rehacer ese cálculo.
  - **Recorrido de bienvenida** (`StudioOnboardingScreen`).

### Pruebas en el juego de las fases 8 y 9

- [ ] Ajustes dentro del Studio: las muestras de tema cambian todo en vivo, la activa tiene marco dorado y los colores propios guardados aparecen después de los temas.
- [ ] Ajustes: el selector de letra y el de tamaño de interfaz aplican el valor y se guardan al reiniciar.
- [ ] Ajustes: cada interruptor cambia su opción (por ejemplo "Ocultar botón del inventario" oculta el botón).
- [ ] Ajustes abierto desde el menú principal (ventana angosta): se ven los botones de antes, sin superposiciones.
- [ ] Comercios: "Oferta activa" se apaga y prende; editar una oferta de vanilla la activa sola.
- [ ] Eventos: acción Curar, cambiar entre "al máximo" y "una cantidad" muestra u oculta el campo; "Fijar saturación" y "Una vez por jugador" se guardan.

### Métricas

| | Antes (2026-11-28) | Después de la fase 1 |
|---|---|---|
| Colores escritos a mano en `client/gui` (sin `th()`) | ~400 | 0 fuera de datos, sombras y máscaras (test) |
| `th(0x…)` | 200 | 200 (tope en el test) |
| Archivos de 1.20.1 en `gui/` sin subpaquete | ~150 | 32, igual que 1.21.1 |
| Tests 1.20.1 / 1.21.1 | 695 / 707 | 696 / 708 |
