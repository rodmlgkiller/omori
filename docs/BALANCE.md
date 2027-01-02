# Balance: la fuerza de OMORI, la dificultad de los enemigos y las ultis

Las tablas salen de `tools/BalanceTable.java` con lo que escriben en el registro las pruebas `balance` y `even` del mod de pruebas
(`src/testmod/java/com/omori/omoritest/BalanceTests.java` y `EvenTests.java`). Para repetirlas:
`./gradlew runTestClient -Psections=balance,even` y después `java tools/BalanceTable.java src/main/resources/assets/omori/lang/es_es.json <log>`.

## 1. Elegir la fuerza de OMORI

Por defecto OMORI es como es: extremadamente poderoso, a propósito. Si se quiere otra cosa, se elige **un jugador** (su arma, su
armadura, con o sin encantamientos) y el mod calcula con qué HEART, ATTACK, DEFENSE y golpe de cada cuchillo un OMORI de **nivel 50 con el
RED KNIFE** queda **igualado con él en un 1 contra 1** (gana la mitad de las veces). Los demás niveles suben hasta ahí con la misma
curva de siempre. Hay tres sitios para hacerlo, y los tres son lo mismo:

- **En el juego**: Mods → OMORI → Config → **«Fuerza de OMORI (armas y armaduras)»**, o el menú de OMORI (O) → **OPTIONS** → **FUERZA DE
  OMORI**. A la izquierda se elige el equipo, también de otros mods (abajo: cómo); a la derecha se ve lo que hay ahora junto a lo recomendado,
  y debajo **APLICAR RECOMENDADO**, **OMORI TAL COMO VIENE**, **COPIAR LO MÍO** y **LISTO**. También desde la pantalla de título: se escribe al
  abrir un mundo.
- **Fuera del juego**: el archivo `config/omori-balance.toml`. `use = "LOADOUT"` para usar lo recomendado, `"OMORI"` para el de siempre; el
  equipo, en `[loadout]` (sirve cualquier objeto por su id, también los de otros mods: `"create_ironworks:steel_sword"`), y en `[byHand]` lo que
  se quiera escribir a mano. Lo recomendado se escribe solo en `[recommended]` cada vez que cambia algo, aunque no se use. Con el mundo abierto
  se aplica al guardar el archivo.
- **Con comandos** (operadores): `/omoribalance` (cómo está), `/omoribalance copy [jugador]` (su equipo puesto), `/omoribalance apply`,
  `/omoribalance default`.

Lo aplicado se escribe en `omori-server.toml` (HEART, ATTACK, DEFENSE, cuchillos), donde se puede seguir retocando a mano: no se vuelve a
escribir hasta que se pida otra cosa.

Se puede decir además **cuánto vale OMORI frente a ese jugador** (100 %: igualados; 200 %: como dos jugadores; 50 %: medio) y **qué se
cuenta** en la pelea: sus SKILLS, la regeneración del jugador bien comido, el PLOT ARMOR y los críticos saltando.

![La lista de Config, la pantalla, lo recomendado ya aplicado y OMORI al 110 %](balance/1_pantalla.png)

![El menú de OMORI, OPTIONS, con FUERZA DE OMORI al final](balance/2_menu.png)

### Armas y armaduras de otros mods

Sirve cualquier objeto que haya en el juego, del mod que sea. Se mira **lo que da**, no cómo se llama ni de qué clase es: un arma es lo que pega
más que la mano; una pieza de armadura, lo que se lleva puesto y da armadura, dureza o vida; una armadura entera, las piezas de un mismo material
(aunque solo sean dos, como un traje de buzo).

- **Z o clic en la armadura, el arma o una pieza** abre la lista de todo lo que hay, con lo que da cada cosa: por mods (Minecraft primero) o las
  más fuertes primero (TAB). Lo que se escribe se busca por nombre o por mod, sin importar acentos ni orden. Con las flechas, a izquierda y derecha,
  se sigue pasando de una en una sin abrir la lista.
- Las **herramientas** que pegan (un pico, un martillo que en realidad es un pico) solo salen al buscarlas; y también **lo que no dice cuánto quita**:
  arcos, pistolas, bastones, espadas montadas por piezas. Salen con «?».
- **LO QUE DAN** enseña los siete números que cuentan: daño de cada golpe, lo que añaden los encantamientos, golpes por segundo, armadura, dureza,
  protección y vida. En una columna lo que dicen los objetos, en la otra lo que se cuenta, que se puede **escribir a mano**: para lo que un mod hace
  por su cuenta y el objeto no dice (una pistola, veneno, magia, lo que dé llevar el conjunto entero).
- **COPIAR LO MÍO** (y `/omoribalance copy`) lee los objetos **que se llevan**, no los de fábrica: una espada montada por piezas, las mejoras, los
  encantamientos de otros mods, los corazones que dé un amuleto. Lo que no diga el objeto de por sí queda escrito a mano en LO QUE DAN. Las pociones
  que se lleven encima no cuentan. (En un servidor ajeno, los encantamientos de otros mods solo los sabe él: ahí, mejor el comando.)
- Lo que no cambia un uno contra uno (velocidad, empuje, nadar más rápido…) no se cuenta; la lista lo dice de cada cosa.
- Comprobado objeto por objeto: puestas en un jugador las 172 armas, piezas y armaduras de seis mods reales (Immersive Armors, Create, Create:
  Ironworks, Farmer's Delight, Hybrid Aquatic y Upgrade Aquatic), el juego cuenta de todas lo mismo que dice la lista, y un golpe de verdad quita lo
  calculado con todas menos una: la espada de cartón de Create, que dice quitar 6 y, de broma, no quita nada. Para algo así está el número a mano.
- Si para aguantar a ese jugador hicieran falta más de 1024 de HEART, que es lo más que deja el juego, el resto se pone en DEFENSE.
- Un objeto de un mod que ya no está es como no llevar nada en ese sitio (se avisa en el registro).

![La lista de armaduras, la de armas, lo que dan y lo recomendado, con armas y armaduras de otros mods](balance/5_otros_mods.png)

### Lo que sale para cada equipo

| Jugador | HEART | DEFENSE | Un golpe (RED KNIFE) | Lo mínimo de un golpe | Dura | Gana OMORI |
|---|---|---|---|---|---|---|
| espada de netherita (Filo 5), armadura de netherita (Protección 4) | 102 | 21 | 5,71 | 0,39 | 20,9 s | 50,0 % |
| hacha de netherita (Filo 5), armadura de netherita (Protección 4) | 105 | 21 | 5,12 | 0,34 | 23,7 s | 50,1 % |
| espada de diamante (Filo 3), armadura de diamante (Protección 2) | 77 | 17 | 4,42 | 0,57 | 13,6 s | 50,0 % |
| espada de hierro, armadura de hierro | 44 | 10 | 2,63 | 0,93 | 7,3 s | 50,0 % |
| espada de piedra, armadura de cuero | 28 | 6 | 2,22 | 1,34 | 4,5 s | 50,0 % |
| sin arma, sin armadura | 26 | 6 | 0,60 | 0,48 | 19,6 s | 49,8 % |

(Dura: lo que tarda la pelea, de media. OMORI tal como viene tiene 360 de HEART, 77 de DEFENSE y 22 de golpe con el RED KNIFE a nivel 50, y
gana las cien peleas contra cualquiera de ellos.)

### Comprobado con peleas de verdad

Dieciséis parejas a la vez, veinte peleas cada una, dentro del juego y con las reglas del juego: un OMORI de nivel 50 con esas
estadísticas y un jugador con ese equipo, los dos atacando en cuanto pueden. En total, 1.616 peleas.

| Duelo | Peleas | Gana OMORI (de verdad / calculado) | Dura (de verdad / calculado) |
|---|---|---|---|
| netherita, solo golpes normales | 320 | 50,0 % / 50,0 % | 23,8 s / 23,8 s |
| netherita, Filo 5, Protección 4 | 320 | 47,5 % / 50,0 % | 23,6 s / 23,6 s |
| hierro | 320 | 54,4 % / 50,0 % | 10,5 s / 10,4 s |
| diamante, Filo 3, Protección 2 | 320 | 47,8 % / 50,0 % | 16,5 s / 16,3 s |
| hacha y armadura de netherita, Filo 5, Protección 4 | 320 | 51,6 % / 50,1 % | 26,3 s / 26,3 s |
| netherita, contra OMORI tal como viene | 16 | 100,0 % / 100,0 % | 2,2 s / 2,0 s |

(Con 320 peleas, lo que gana cada uno puede bailar unos cinco puntos y medio arriba o abajo por puro azar. La media de los cinco equipos es
el 50,3 %.)

Y con armas y armaduras de otros mods: dos equipos de mods reales y tres de uno inventado para las pruebas, leyendo lo que dan o con los números
escritos a mano. (Con 128 peleas, el azar mueve hasta nueve puntos. La media de los cinco es el 51,0 %.)

| Duelo | Peleas | Gana OMORI (de verdad / calculado) | Dura (de verdad / calculado) |
|---|---|---|---|
| espada de acero de Create: Ironworks y traje de buzo reforzado de Hybrid Aquatic, Filo 3, Protección 2 | 128 | 55,5 % / 49,8 % | 10,4 s / 10,3 s |
| cuchillo de netherita de Farmer's Delight y armadura pesada de Immersive Armors, Filo 5, Protección 4 | 128 | 50,0 % / 50,0 % | 21,9 s / 21,8 s |
| cuchillo y armadura de un mod inventado, Filo 4, Protección 3 | 128 | 47,7 % / 50,0 % | 25,2 s / 25,4 s |
| pistola que quita 14, dos veces por segundo, y 60 de vida, a mano | 128 | 53,9 % / 49,9 % | 10,5 s / 10,4 s |
| martillo que quita 40, armadura de 60 y 100 de vida, a mano | 128 | 47,7 % / 49,9 % | 50,7 s / 50,8 s |

### Los CHARMS y los cuchillos, igual de útiles

Un CHARM da puntos, y con otras estadísticas un punto no vale lo mismo: +100 de HEART sería casi el doble de vida para un OMORI que tiene 102.
Por eso cada punto de HEART, JUICE, ATTACK y DEFENSE que da un CHARM o un cuchillo vale lo que digan las estadísticas que haya: **el mismo CHARM da siempre la
misma parte** de lo que OMORI tiene. El menú dice lo que da de verdad. A nivel 50, con el RED KNIFE:

| CHARM | OMORI tal como viene | Igualado con un jugador de netherita | Lo que suma, en los dos |
|---|---|---|---|
| FLOWER CROWN | HEART +100, JUICE +25 | HEART +28, JUICE +25 | 28 % de su HEART, 10 % de su JUICE |
| PRETTY BOW | HEART +50, ATK +10, DEF +3 | HEART +14, ATK +2,6, DEF +0,8 | 14 % de su HEART, 4,5 % de su golpe, 4 % de su DEFENSE |
| OVEN MITTS | DEF +13, HEART +30 | DEF +3,5, HEART +8,5 | 16 % de su DEFENSE, 8 % de su HEART |
| FINGER | ATK +10, DEF -5 | ATK +2,6, DEF -1,4 | 4,5 % de su golpe, -6 % de su DEFENSE |

Lo demás ya es una parte de por sí y no cambia: SPEED, LUCK y HIT RATE, el 5 % de JUICE del CHEF'S HAT, el doble de las golosinas con las BREADPHONES,
la vida que deja el LUCKY TOKEN, los CLAMS, la EXP y las emociones con que se empieza. Comprobado con los 78 CHARMS, a cinco niveles, con 0 y con 10 de
ENERGY y con cuatro juegos de estadísticas (prueba `charm_shares`, `src/testmod/java/com/omori/omoritest/CharmShareTests.java`).

## 2. Los jefes y los enemigos, igual de difíciles con cualquier OMORI

Cada enemigo del mod sigue pensado para **el nivel de OMORI que tenía**, y ese nivel no cambia aunque las estadísticas de OMORI se hagan más
fuertes o más débiles. Ir a un jefe con más o menos nivel ayuda o perjudica exactamente igual que antes.

Cómo: entre OMORI y todo lo que es del mod (los enemigos, los jefes, STRANGER y OMORI?) la pelea se cuenta siempre con las estadísticas de
OMORI **tal como vienen** a su nivel. Lo que OMORI les hace es lo que haría con ellas; lo que le quitan es la misma **parte** de su HEART; y lo que
le cuestan las SKILLS y le devuelven las golosinas y el JUICE ahí, la misma parte de lo que le cabe. Las estadísticas que se elijan
(un equipo de netherite, de cuero, o unas puestas a mano) se notan contra las criaturas de Minecraft y contra otros jugadores.

Comprobado midiendo unas dieciséis mil cosas (cada golpe de cada enemigo a OMORI de siete niveles y tres emociones, los cinco cuchillos
contra cada enemigo, todas las SKILLS, los juguetes, los doce follow-ups, las golosinas, el BLEEDING, STRANGER y OMORI?) con cinco juegos de
estadísticas: las de siempre, las de netherite, las de piedra y cuero, unas puestas del revés y unas mucho más fuertes. Salen iguales.

Si lo que se quiere es que **ellos** cuesten más o menos (su HEART, su daño, sus niveles, sus tiempos, lo que hace cada uno), hay una pantalla
aparte para eso: [`FOES.md`](FOES.md).

### Cuánto cuesta cada uno, según el nivel con que se vaya

Tal como vienen:

Cada casilla: **golpes de cuchillo para vencerlo / golpes suyos que aguanta OMORI**, con el SHINY KNIFE, sin CHARM y sin emoción (solo golpes normales, sin SKILLS ni
follow-ups). Los enemigos que salen con varios niveles están con el más bajo y el más alto.

| Enemigo | Nivel | HEART | -10 | -5 | su mismo nivel | +5 | +10 |
|---|---|---|---|---|---|---|---|
| ¿TOPO BROTE CREEPER? | 1 | 17 | — | — | 4 / 3 | 3 / 8 | 3 / 22 |
| ¿CONEJO DEL BOSQUE? | 3 | 23 | — | — | 4 / 13 | 4 / 36 | 4 / 71 |
| ¿TOPO BROTE CREEPER? | 4 | 18 | — | — | 4 / 3 | 3 / 8 | 3 / 17 |
| ¿SLIME DE POLVO? | 5 | 12 | — | — | 2 / 22 | 2 / 54 | 2 / 112 |
| ¿CONEJO DEL BOSQUE? | 7 | 25 | — | 5 / 5 | 4 / 13 | 4 / 30 | 4 / 57 |
| ¿SLIME DE POLVO? | 8 | 13 | — | 3 / 8 | 2 / 22 | 2 / 44 | 2 / 85 |
| ¿HUSK DE JENGIBRE? | 8 | 33 | — | 6 / 4 | 6 / 12 | 5 / 23 | 5 / 43 |
| KITE KID | 8 | 195 | — | 34 / 3 | 30 / 9 | 28 / 17 | 25 / 32 |
| COMETA DE KID | 8 | 46 | — | 8 / 4 | 8 / 10 | 7 / 20 | 6 / 39 |
| COMETA GLITCHEADA | 8 | 13 | — | 3 / 6 | 2 / 17 | 2 / 34 | 2 / 64 |
| ¿CONEJITO ARAÑA? | 11 | 41 | 8 / 2 | 7 / 4 | 6 / 10 | 6 / 21 | 5 / 30 |
| ¿HUSK DE JENGIBRE? | 11 | 35 | 7 / 2 | 6 / 5 | 6 / 12 | 5 / 23 | 5 / 33 |
| KITE KID | 12 | 213 | 38 / 2 | 34 / 4 | 30 / 9 | 27 / 17 | 25 / 24 |
| COMETA DE KID | 12 | 50 | 9 / 2 | 8 / 5 | 7 / 10 | 7 / 20 | 6 / 28 |
| COMETA GLITCHEADA | 12 | 14 | 3 / 3 | 3 / 8 | 2 / 17 | 2 / 33 | 2 / 47 |
| ¿BOGGED EN MACETA? | 15 | 46 | 8 / 3 | 7 / 6 | 7 / 13 | 6 / 21 | 5 / 30 |
| ¿CONEJITO ARAÑA? | 16 | 47 | 8 / 3 | 7 / 5 | 6 / 10 | 6 / 15 | 6 / 21 |
| ¿VEX FANTASMA? | 18 | 57 | 9 / 3 | 8 / 5 | 7 / 9 | 7 / 13 | 6 / 17 |
| ¿BOGGED EN MACETA? | 19 | 50 | 8 / 4 | 7 / 8 | 6 / 13 | 6 / 18 | 6 / 24 |
| SOMETHING | 20 | 143 | 22 / 2 | 19 / 3 | 17 / 4 | 16 / 5 | 15 / 7 |
| ¿AHOGADO INVERSO? | 24 | 64 | 9 / 4 | 8 / 7 | 7 / 10 | 7 / 12 | 6 / 18 |
| ¿CONEJO GLOBO? | 24 | 46 | 7 / 5 | 6 / 8 | 6 / 12 | 5 / 15 | 5 / 22 |
| ¿VEX FANTASMA? | 25 | 64 | 9 / 4 | 8 / 6 | 7 / 9 | 7 / 12 | 6 / 16 |
| ¿MEJILLÓN TORTUGA? | 25 | 83 | 11 / 4 | 10 / 6 | 9 / 9 | 9 / 12 | 8 / 16 |
| ¿ALETA DE DELFÍN? | 26 | 65 | 9 / 5 | 8 / 7 | 7 / 10 | 7 / 14 | 6 / 18 |
| ¿CALAMBRUJA? | 28 | 67 | 9 / 6 | 8 / 8 | 8 / 10 | 7 / 15 | 6 / 19 |
| ¿CONEJO GLOBO? | 28 | 48 | 6 / 6 | 6 / 9 | 6 / 12 | 5 / 16 | 5 / 22 |
| ¿SNALEY LUMINOSO? | 28 | 228 | 29 / 4 | 26 / 5 | 24 / 7 | 22 / 9 | 21 / 12 |
| ¿AHOGADO INVERSO? | 29 | 69 | 9 / 5 | 8 / 7 | 7 / 10 | 7 / 14 | 7 / 18 |
| ¿MEJILLÓN TORTUGA? | 29 | 88 | 11 / 5 | 10 / 7 | 9 / 9 | 9 / 13 | 8 / 17 |
| SOMETHING | 30 | 143 | 17 / 2 | 16 / 3 | 15 / 4 | 14 / 5 | 13 / 6 |
| ¿ALETA DE DELFÍN? | 31 | 71 | 9 / 5 | 8 / 7 | 7 / 10 | 7 / 13 | 7 / 17 |
| ¿SHULKER SANDÍA? | 32 | 92 | 11 / 6 | 10 / 8 | 9 / 12 | 9 / 15 | 8 / 21 |
| ¿CALAMBRUJA? | 33 | 73 | 9 / 6 | 8 / 8 | 7 / 10 | 7 / 14 | 6 / 19 |
| ¿SNALEY LUMINOSO? | 33 | 250 | 29 / 4 | 27 / 5 | 24 / 7 | 23 / 9 | 21 / 12 |
| ??? (CINDI) | 35 | 21 | 3 / 2 | 3 / 2 | 2 / 3 | 2 / 3 | 2 / 4 |
| ??? (DOROTHI) | 35 | 21 | 3 / 2 | 3 / 3 | 2 / 3 | 2 / 4 | 2 / 5 |
| ??? (LILLI) | 35 | 21 | 3 / 2 | 3 / 3 | 2 / 3 | 2 / 4 | 2 / 5 |
| ??? (MERCI) | 35 | 21 | 3 / 2 | 3 / 2 | 2 / 3 | 2 / 3 | 2 / 4 |
| ??? (NANCI) | 35 | 32 | 4 / 2 | 4 / 2 | 3 / 3 | 3 / 4 | 3 / 4 |
| ??? (SALLI) | 35 | 21 | 3 / 3 | 3 / 3 | 2 / 4 | 2 / 5 | 2 / 7 |
| ??? (ANGI) | 35 | 32 | 4 / 2 | 4 / 2 | 3 / 3 | 3 / 4 | 3 / 5 |
| ??? | 35 | 32 | 4 / 8 | 4 / 11 | 3 / 15 | 3 / 19 | 3 / 27 |
| ¿TOPO SAQUEADOR? | 37 | 89 | 10 / 5 | 9 / 7 | 8 / 10 | 8 / 13 | 7 / 17 |
| ¿SHULKER SANDÍA? | 38 | 101 | 11 / 6 | 10 / 9 | 9 / 12 | 9 / 16 | 8 / 21 |
| SOMETHING IN THE DARK | 40 | 419 | 43 / 4 | 40 / 5 | 37 / 7 | 33 / 10 | 30 / 13 |
| KEL? | 40 | 299 | 31 / 8 | 28 / 11 | 26 / 15 | 24 / 20 | 22 / 27 |
| AUBREY? | 40 | 414 | 42 / 5 | 39 / 7 | 36 / 9 | 33 / 12 | 30 / 16 |
| HERO? | 40 | 322 | 33 / 11 | 31 / 16 | 28 / 20 | 26 / 28 | 23 / 38 |
| ARAÑA BEBÉ | 40 | 15 | 2 / 12 | 2 / 17 | 2 / 23 | 2 / 31 | 2 / 42 |
| ¿CONEJO ENDER? | 42 | 120 | 12 / 4 | 11 / 5 | 10 / 7 | 10 / 9 | — |
| SOMETHING IN THE WALLS | 42 | 449 | 44 / 4 | 41 / 5 | 38 / 6 | 34 / 8 | — |
| ARAÑA BEBÉ | 42 | 12 | 2 / 9 | 2 / 12 | 1 / 16 | 1 / 22 | — |
| SANDÍA MÍMICA | 42 | 480 | 48 / 6 | 44 / 8 | 40 / 10 | 37 / 14 | — |
| BRAZO DE SANDÍAS | 42 | 96 | 10 / 4 | 9 / 5 | 8 / 7 | 8 / 9 | — |
| ABBI | 43 | 610 | 59 / 2 | 55 / 3 | 50 / 3 | 46 / 4 | — |
| TENTÁCULO | 43 | 61 | 6 / 2 | 6 / 2 | 5 / 3 | 5 / 4 | — |
| ¿TOPO SAQUEADOR? | 43 | 98 | 10 / 5 | 9 / 7 | 8 / 10 | 8 / 13 | — |
| SOMETHING IN THE WATER | 44 | 476 | 45 / 3 | 43 / 4 | 39 / 6 | 35 / 7 | — |
| KING CRAWLER | 44 | 719 | 68 / 5 | 64 / 6 | 58 / 9 | 53 / 12 | — |
| ??? (CINDI) | 45 | 25 | 3 / 2 | 3 / 2 | 2 / 3 | 2 / 3 | — |
| ??? (DOROTHI) | 45 | 25 | 3 / 2 | 3 / 3 | 2 / 3 | 2 / 4 | — |
| ??? (LILLI) | 45 | 25 | 3 / 2 | 3 / 3 | 2 / 3 | 2 / 4 | — |
| ??? (MERCI) | 45 | 25 | 3 / 2 | 3 / 2 | 2 / 3 | 2 / 3 | — |
| ??? (NANCI) | 45 | 38 | 4 / 2 | 4 / 2 | 3 / 3 | 3 / 4 | — |
| ??? (SALLI) | 45 | 25 | 3 / 3 | 3 / 3 | 2 / 4 | 2 / 5 | — |
| ??? (ANGI) | 45 | 38 | 4 / 2 | 4 / 2 | 3 / 3 | 3 / 4 | — |
| SOMETHING IN THE DARK | 46 | 473 | 44 / 4 | 41 / 5 | 37 / 7 | — | — |
| SOMETHING IN THE WALLS | 48 | 501 | 45 / 4 | 42 / 5 | 38 / 6 | — | — |
| ARAÑA BEBÉ | 48 | 13 | 2 / 9 | 2 / 12 | 1 / 16 | — | — |
| ¿CONEJO ENDER? | 50 | 140 | 13 / 4 | 11 / 5 | 10 / 7 | — | — |
| SOMETHING IN THE WATER | 50 | 538 | 47 / 3 | 43 / 4 | 39 / 6 | — | — |

## 3. Las cuatro ultis contra otros jugadores

Las «ultis» son los cuatro terceros follow-ups: FINAL STRIKE (NEUTRAL), FRENZY (HAPPY), TERMINATE (ANGRY) y MEMENTO MORI (SAD). Todo lo de
esta sección vale **solo contra otros jugadores**: contra los jefes, los enemigos del mod y las criaturas de Minecraft valen lo de siempre
([`FOLLOWUP_DAMAGE.md`](FOLLOWUP_DAMAGE.md)).

### Por qué unas mataban de una y otras no

1. **No valían lo mismo.** En golpes de cuchillo: FRENZY 10, FINAL STRIKE 12, MEMENTO MORI 15, y TERMINATE 9 por cada punto de su wrath: 18
   con un ×2, 45 con un ×5. TERMINATE multiplica dos veces (el ×1,8 de FURIOUS y un minijuego sin tope).
2. **La armadura de Minecraft agranda la diferencia**: cuanto más fuerte es un golpe, menos le quita. La de netherite para el 54 % de FRENZY
   y el 42 % de FINAL STRIKE, y solo el 16 % (lo mínimo) de las otras dos.
3. **FRENZY dura quince segundos**, y mientras tanto el otro se cura: de 5 a 9 de vida si ha comido bien.
4. Con OMORI tal como viene no se notaba, porque las cuatro sobran para matar a un jugador. Se nota en cuanto se le iguala con uno (sección 1).

### Las cuatro igual de fuertes

Bien jugadas, las cuatro valen casi lo mismo, lo bastante para vencer a un jugador de netherite con toda su vida; mal jugadas, ninguna. Lo que
le quitan a uno con armadura de netherite y Protección 4, medido en el juego (tiene 20 de vida), por un OMORI de nivel 50 igualado con él y con
el RUSTY KNIFE:

| Ulti | Antes | Ahora | Ahora, a uno con sus 20 de vida y sin el anti-oneshot |
|---|---|---|---|
| FINAL STRIKE, los cortes a tiempo | 14 | 24 | Lo mata |
| FINAL STRIKE, ninguno a tiempo | sin medir | 5,5 | No |
| FRENZY (MANIC), todas las teclas | 15 | 32 | Lo mata con el último corte, aunque se cure mientras tanto |
| TERMINATE (FURIOUS), wrath ×1 | 12 | 2,4 | No |
| TERMINATE (FURIOUS), wrath ×2 | 28 | 5,6 | No |
| TERMINATE (FURIOUS), wrath ×5 | 77 | 25 | Lo mata |
| MEMENTO MORI | 28 | 26 | Lo mata |

Un ×5 de TERMINATE son unas diez líneas por el centro del corazón, unos seis segundos; un ×2, un par de segundos.

### Anti-oneshot

Un jugador con **más del 70 %** de su vida al que una ulti fuera a matar **se queda con un 10 %**. Después no vuelve a pasar **hasta dentro de 10
minutos**, ni tampoco en los 10 minutos después de que lo salve un TÓTEM DE LA INMORTALIDAD.

- El 70 % se mira justo antes de la ulti, y antes del cuchillazo que la empieza.
- Cuenta la ulti entera: se queda en ese 10 % aunque aún le falten golpes. Cualquier otro golpe de después sí puede matarlo.
- Si la ulti no lo iba a matar, quita lo que quita (aunque lo deje con menos de un 10 %) y la protección no se gasta.
- **No protege a otros OMORI**: ellos tienen su propio PLOT ARMOR (y su LUCKY TOKEN), y es lo único que los salva, también de una ulti.
- Un tótem en la mano no se gasta en la ulti de la que salva esto.
- Los 10 minutos son del tiempo del mundo, y siguen contando si muere o se desconecta.
- Cuando salta, aparece encima de él **un corazón con alas y una aureola**: late tres veces con el latido de PLOT ARMOR y al tercero **se rompe**, con
  el sonido de cristal del VULNERABLE. Dura dos segundos, sigue a su cabeza aunque la ulti lo tenga en el suelo o por los aires, y lo ve todo el que lo
  tenga delante. El jugador que se ha salvado lo ve igual, en grande, en mitad de su propia pantalla. No se lee nada.

### Las opciones

Las dos vienen **activadas**. Se cambian con un mundo abierto en Mods → OMORI → Config → **«Ultis (contra jugadores)»**, o en el archivo
`config/omori-ultis-server.toml` (en un servidor, el suyo):

| En el juego | En el archivo | De serie | Qué es |
|---|---|---|---|
| Las cuatro igual de fuertes | `evenAgainstPlayers` | sí | Si no, cada una vale contra un jugador lo que vale contra lo demás |
| Anti-oneshot | `oneShotGuard` | sí | La protección de arriba |
| Anti-oneshot: más del (%) | `oneShotGuardFrom` | 70 | La vida que hay que tener |
| Anti-oneshot: deja (%) | `oneShotGuardLeaves` | 10 | La vida que queda |
| Anti-oneshot: vuelve (min) | `oneShotGuardMinutes` | 10 | Los minutos hasta que vuelve a proteger |

![La lista de opciones y a quién protege](balance/3_ultis.png)

![El corazón, momento a momento, y dentro del juego](balance/4_corazon.png)

Comprobado con las pruebas `ultis` y `winged_heart` del mod de pruebas (`src/testmod/java/com/omori/omoritest/UltiTests.java` y
`WingedHeartTests.java`).
