# OMORI en Minecraft

Un mod para **NeoForge 1.21.1** que lleva OMORI a Minecraft: sus lugares, su sistema de combate y sus personajes,
hechos con los dibujos, sonidos y textos del propio juego (leídos de [OmoriSource](https://github.com/Escartem/OmoriSource)).
Es una obra de fans sin ánimo de lucro: OMORI y todo su material son de [OMOCAT](https://www.omori-game.com/); este
mod no está afiliado a ella ni respaldado por ella.

## Qué hay dentro

- **WHITE SPACE**, la habitación de los vecinos (**NEIGHBOR'S ROOM**) y la salida al **Vast Forest**: los mapas de
  HEADSPACE como lugares que se recorren (el claro del tocón, la casa y el montículo de BASIL, el bosque de las
  PYREFLY, el muelle...), con sus escenas, su música y sus objetos; algunos reconstruidos en 3D a partir de las
  texturas 2D del juego (la **CHURCH OF SOMETHING**, la casa de BASIL, la cueva del OLD SHOE).
- **BLACK SPACE** con sus secuencias, **RED SPACE**, **THE ABYSS**, el **DEEP WELL** y las arenas del miedo.
- La clase **omori** (`/class`): HEART y JUICE en vez de vida y hambre, niveles y estadísticas de OMORI, las
  **emociones** (HAPPY, SAD, ANGRY, AFRAID y sus grados) con sus efectos reales en el combate, las **habilidades**
  del juego con su rueda, los **follow-ups** de cada emoción, los **charms**, los juguetes y los snacks.
- Los cuchillos (SHINY KNIFE y los demás, con su desgaste), el HANGMAN y sus llaves, la RECYCLING MACHINE, la tienda
  del buzón, TV GIRL y su REMOTE EXECUTOR, DADDY LONGLEGS, ABBI, MARI, KITE KID, HECTOR, las sandías...
- La caja de mensajes de OMORI, sus menús, sus caras, sus retratos y su tipografía.

Cada decisión tomada al construirlo, con las palabras del autor que la pidió, está en [`docs/REVISION.md`](docs/REVISION.md);
y toda la gente cuyo trabajo lleva dentro, en [`docs/CREDITOS.md`](docs/CREDITOS.md).

## Instalar

1. Minecraft 1.21.1 con [NeoForge](https://neoforged.net/) 21.1.x.
2. Descarga el jar de la última compilación: [**releases/latest**](https://github.com/rodmlgkiller/omori/releases/tag/latest)
   (lo construye GitHub Actions en cada cambio; su SHA-256 está en las notas de la release).
3. Cópialo a la carpeta `mods` de tu instalación.

En el juego, `/whitespace <jugador>` lleva a WHITE SPACE; `/class <jugador> omori` da la clase. El resto de órdenes
están en `src/main/java/com/omori/omorimod/commands`.

Un OMORI es, a propósito, mucho más fuerte que un jugador. Para ajustarlo a otra partida: Mods → OMORI → Config →
«Fuerza de OMORI (armas y armaduras)» (o el menú de OMORI → OPTIONS, o `config/omori-balance.toml`, o `/omoribalance`): se elige el equipo de un jugador,
con armas y armaduras de cualquier mod, y el mod calcula las estadísticas con las que OMORI, a nivel máximo, queda igualado con él. Los jefes y los
enemigos del mod cuestan lo mismo se elija lo que se elija. Las cuentas, en [`docs/BALANCE.md`](docs/BALANCE.md).

Lo que cuestan los enemigos y los jefes se elige aparte: Config → «Enemigos y jefes (dificultad)» (o el menú de OMORI → OPTIONS, o
`config/omori-foes.toml`, o `/omorifoes`): cinco dificultades para todos a la vez y, de cada uno, su nivel según dónde aparezca, sus
estadísticas, cada cosa que hace con su fuerza y sus tiempos, cómo es con quien no es OMORI y lo que da, con la cuenta al lado de cómo
iría una pelea con él. Cómo va, en [`docs/FOES.md`](docs/FOES.md).

Entre jugadores, las cuatro «ultis» de OMORI (FINAL STRIKE, FRENZY, TERMINATE, MEMENTO MORI) valen lo mismo bien jugadas, y ninguna mata de una a
quien tenía más del 70 % de su vida (salvo a otro OMORI, que tiene su PLOT ARMOR): lo deja en un 10 %, una vez cada 10 minutos, y un corazón con alas se
rompe encima de él y en su pantalla. Las dos cosas se cambian en Config → «Ultis (contra jugadores)» (`config/omori-ultis-server.toml`).

## Compilar y probar

Hace falta un JDK 21.

```
./gradlew jar                      # build/libs/omori-1.21.1-0.1.0.jar
./gradlew runClient                # el juego con el mod, desde run/
./gradlew runTestClient -Psections=basil_house,void_fog
```

`runTestClient` arranca un cliente con el mod de pruebas (`src/testmod`): recorre el juego de verdad, saca capturas en
`run-test/screenshots` y escribe `[OMORITEST] PASS` o `FAIL` por cada comprobación. `-Psections` elige qué partes del
guion correr (sin él, todas).

## Cómo está organizado

| Carpeta | Qué es |
|---|---|
| `src/main` | el mod |
| `src/testmod` | el mod de pruebas (solo en desarrollo) |
| `tools/` | los generadores: arte de OMORI recortado y montado, mapas 2D leídos a datos del mod y a modelos 3D (`tools/church`, `tools/headspace`), previsualizadores sin juego |
| `docs/` | las decisiones (`REVISION.md`), los créditos (`CREDITOS.md`), hojas de capturas de cada ronda de revisión, tablas (daño de los follow-ups, balance) |
| `graphify-out/` | el grafo del código ([graphify](https://github.com/safishamsi/graphify)); `graph.json` va en el repositorio y el gancho `.githooks/pre-commit` lo mantiene al día |
| `.github/workflows` | la compilación del jar en cada push |

Al clonar, una vez: `sh scripts/graphify-setup.sh` (pone graphify, el gancho y el controlador de fusión del grafo).

## Material de OMORI

Las texturas, sonidos y textos de OMORI que lleva el mod pertenecen a OMOCAT y se usan aquí solo para que el mod se
parezca al juego. No hay licencia sobre ellos: si quieres reutilizar algo de este repositorio, el código es nuestro,
el material de OMORI no.
