# Enemigos y jefes: que cada uno cueste lo que se quiera

Por defecto todos son como son: cada enemigo y cada jefe, hechos para un OMORI de su nivel. Si se quiere otra cosa, hay una pantalla para cambiarlo
**todo** de **cada uno**, y otra cosa al lado que dice, sin tener que probarlo, **cómo iría una pelea con él**. Hay tres sitios para hacerlo, y los tres son lo mismo:

- **En el juego**: Mods → OMORI → Config → **«Enemigos y jefes (dificultad)»**, o el menú de OMORI (O) → **OPTIONS** → **ENEMIGOS Y JEFES**.
- **Fuera del juego**: el archivo `config/omori-foes.toml`. Encima de cada enemigo pone cómo viene (nivel, HEART, lo que quita un golpe, lo que da), y encima
  de cada cosa que hace, sus cifras y sus tiempos. Con el mundo abierto se aplica al guardar el archivo.
- **Con comandos** (operadores, para un servidor): `/omorifoes` (cómo están), `/omorifoes difficulty <una de las cinco>`, `/omorifoes show <enemigo>`,
  `/omorifoes fight <enemigo> [nivel]` (cómo iría la pelea), `/omorifoes set <ajuste> <valor>` (con los nombres del archivo) y `/omorifoes reset [enemigo]`.

Nada de lo que se cambia en la pantalla se usa hasta pulsar **APLICAR**; entonces vale en el acto, también para los que ya están en el mundo. Lo que se deja
a medias sigue ahí la próxima vez, mientras el juego esté abierto.

## La pantalla

**Todos.** Arriba, **DIFICULTAD**: HISTORIA, FÁCIL, TAL COMO VIENE, DIFÍCIL o PESADILLA, para todos a la vez; debajo, lo que vale para **todos los jefes** y para
**todos los demás**; y luego cada uno con su dibujo y sus niveles, ordenados por el sitio donde aparecen. Se escribe para buscar. En amarillo, los que tienen algo cambiado.

![Todos: la dificultad general, y al lado lo difícil que es cada jefe como viene y como queda](foes/1_todos.png)

**Uno.** Sus cifras, sus niveles en cada sitio, cómo es con quien no es OMORI, lo que da, y cada cosa que hace con su fuerza, su cantidad, su espera, su aviso y su
duración. Izquierda y derecha cambian; un número se puede escribir; SUPR lo deja como viene. Al lado, siempre, **como viene** junto a **ajustado**.

![Uno: sus cifras y sus dos peleas](foes/2_uno.png)
![Una de las cosas que hace](foes/3_lo_que_hace.png)

| Lo que se cambia | Qué es |
|---|---|
| HEART, DAÑO, VELOCIDAD, VISTA, EXP, CLAMS | Cuántas veces lo que trae |
| DEFENSA | La parte de cada golpe que no nota (con un 25 %, un golpe le quita tres cuartos) |
| ESPERAS, AVISOS | Lo que tarda entre una cosa y otra; lo que se ven venir sus golpes |
| FRECUENCIA | Lo a menudo que sale, entre los que salen donde él (0: nunca) |
| EMOCIÓN | Con cuál aparece: cualquiera, como viene, o siempre la misma |
| NIVELES | El menor y el mayor que tiene en cada sitio. Un jefe es del nivel del OMORI más fuerte que haya, dentro de esos dos |
| QUÉ HACE con quien no es OMORI | ATACA, SE DEFIENDE (solo si le han hecho daño antes) o LOS IGNORA; y cuánto le quita, cuánto le quitan y cuánta experiencia suelta |
| Cada cosa que hace | Si la hace o no; FUERZA, CANTIDAD, ESPERA, AVISO y DURACIÓN |

Lo de uno se multiplica por lo de todos: DIFÍCIL (daño x1,3) y el DAÑO de KEL? a x2 dan x2,6.

Cada cifra es la del sitio elegido. Algunos hacen cosas que solo pueden hacer en su propia sala (un MIEDO, sus caídas, sus luces o su agua): fuera de ella pone **AQUÍ NO**.
Y los «???» del PYREFLY FOREST nunca quitan allí más de una parte fija con cada golpe, por mucha FUERZA que se les dé (**MÁX.**); el DAÑO sí cuenta encima.

![Los cuarenta y tres, con su dibujo](foes/4_retratos.png)

## Cómo iría una pelea

Debajo de las cifras hay dos peleas: **contra un OMORI** (con el cuchillo que tiene a ese nivel) y **contra cualquier otro jugador** (con el arma y la armadura elegidas en la
pantalla FUERZA DE OMORI), cada una como viene y como está ajustada. La parte blanca de la barra son las peleas que gana quien pelea con él; la roja, las que gana él. Una palabra lo
resume, de UN PASEO a BRUTAL (gana menos de cinco de cada cien) o INVENCIBLE (no hay quien lo derribe), y al lado, lo que dura.

Son 240 peleas calculadas golpe a golpe (`balance/FoeDuel`): hace una cosa cada vez, con sus esperas y sus avisos; el otro ataca en cuanto puede, usa sus SKILLS si es OMORI, y esquiva
parte de los golpes que se ven venir (la mitad, si no se dice otra cosa: GOLPES ESQUIVADOS). También se puede decir de qué nivel es el OMORI, cuántos enemigos hay a la vez y dónde.
Quien pelea con él no huye, ni come, ni se cubre, ni recibe ayuda: sirve para saber lo difícil que es uno al lado de otro, y cuánto más o menos lo es como se ha dejado, no para adivinar
quién ganará.

**STRANGER** es aparte: solo un OMORI puede vencerlo (a los demás no les deja pasar de su primera fase, y ahí pone INVENCIBLE), y como para con sus tijeras la mayoría de los golpes, su
pelea es la más larga: unos cuatro minutos. Con sus ESPERAS mucho más cortas, sus girasoles secos salen más a menudo: si nadie acaba con sus LITTLE ONES, el JUICE que le devuelven puede no
dejarlo nunca sin él.
