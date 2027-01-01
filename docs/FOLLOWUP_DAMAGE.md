# Daño de los follow-ups de OMORI: tabla comparativa

Generado por `tools/FollowUpDamage.java` a partir de la prueba `fdmg` del mod de pruebas (`src/testmod/java/com/omori/omoritest/FollowUpDamageTests.java`). Para repetirla: `./gradlew runTestClient -Psections=fdmg` y después `java tools/FollowUpDamage.java <log> docs/FOLLOWUP_DAMAGE.md docs/followup_damage.png`.

![Daño de los follow-ups](followup_damage.png)

## Condiciones de la medición

- OMORI de **nivel 30**, con el **SHINY KNIFE** (mantenido nuevo) y **sin CHARM**.
- Emociones **al máximo**: NEUTRAL (no tiene niveles), **MANIC**, **FURIOUS** y **MISERABLE**.
- Objetivo: un husk **sin armadura** (DEF 0) y **sin emoción** (ni ventaja ni desventaja emocional), con 1000 de HEART, curado a cada tick.
- Contra **otro jugador**, FINAL STRIKE, FRENZY, TERMINATE y MEMENTO MORI valen otra cosa: [`BALANCE.md`](BALANCE.md), 3.
- Cada follow-up se usa varias veces. De cada golpe se apunta, con los eventos del propio juego: lo que la regla pide al juego (la **base**), lo que queda tras las reglas de combate de OMORI (HIT, LUCK, variación) y el HEART que quita de verdad.

## Las reglas de un golpe

- **G** = un golpe de cuchillo = `(ataque del cuchillo + ATK / 10) × emoción` (ANGRY ×1,25 · ENRAGED ×1,5 · FURIOUS ×1,8). Es el atributo de daño de ataque de OMORI.
- Cada golpe de un jugador omori: `daño = base × ventaja emocional × (crítico ? 1,5 : 1) × variación + (crítico ? 2 : 0)`, con una variación al azar de **±20 %**.
- Acierta con probabilidad **HIT %** (los golpes «certeros» no pueden fallar) y es crítico con probabilidad **LUCK %**.
- Por eso la **media esperada** de un golpe es `HIT × (base × (1 + 0,5 × LUCK) + 2 × LUCK)`; la variación de ±20 % se compensa sola.
- Después se aplican la armadura del objetivo y lo que su emoción hace con el daño que recibe (aquí: nada, DEF 0 y sin emoción).

| Emoción | G (HEART) | ATK | LUCK (% de crítico) | HIT (% de acierto) | Ataques por segundo | Golpe normal: media | Golpes normales: HEART por segundo |
|---|---|---|---|---|---|---|---|
| NEUTRAL | 9,90 | 49,0 | 5,0 | 100 | 1,55 | 10,2 | 15,8 |
| MANIC | 9,90 | 49,0 | 20,0 | 70,0 | 2,32 | 7,9 | 17,6 |
| FURIOUS | 17,82 | 88,2 | 5,0 | 100 | 1,55 | 18,4 | 28,3 |
| MISERABLE | 9,90 | 49,0 | 5,0 | 100 | 1,08 | 10,2 | 10,8 |

## Fórmula de cada follow-up

| Emoción | Follow-up | ENERGY | Dura | Golpes | Fórmula de la base | ¿Puede fallar? | Críticos | Además |
|---|---|---|---|---|---|---|---|---|
| NEUTRAL | **ATTACK AGAIN** | 3 | 1,5 s | 2 cortes tras el golpe que lo activa | `2 × (2·G + LUCK/10) × 0,7` | Sí (HIT) | Por LUCK | — |
| NEUTRAL | **TRIP** | 3 | 5 s de espera; el empujón, 1,2 s | 1 empujón a quien se acerque a 4 bloques (durante 5 s) | `G + LUCK/10` | Sí (HIT) | Por LUCK | Lanza 7 bloques; el objetivo queda un nivel más SAD y con la SPEED muy bajada. Cuesta 6 de ENERGY si OMORI no está NEUTRAL. |
| NEUTRAL | **FINAL STRIKE (todos los cortes a tiempo)** | 10 | 4,7 s | 14 cortes tras el golpe que lo activa (el último vale por 3) | `3·G × 2,85 × (16/14) × 1,25 = 12,21·G` | Sí (HIT) | Por LUCK | OMORI no recibe daño mientras dura; el último corte lanza 4 bloques. |
| NEUTRAL | **FINAL STRIKE (ningún corte a tiempo)** | 10 | 4,7 s | 14 cortes; sólo el 1.º (que no se cronometra) cuenta como acertado | `3·G × 2,85 / 14 × (1,25 + 12 × 0,2 + 3 × 0,2) = 2,60·G` | Sí (HIT) | Nunca (salvo el 1.º) | Los cortes fuera de tiempo hacen un 20 %, nunca son críticos y salen en gris. |
| MANIC | **SPRINT (una pasada)** | 3 | 0,45 s la pasada | 1 corte por pasada (dash) | `2·G por pasada` | Sí (HIT) | Por LUCK | Durante 5 s corre hasta un 40 % más rápido; a tope, el cuchillo alcanza el doble y cada golpe es una pasada; nada le hace daño durante la pasada. |
| MANIC | **SPRINT (todas las pasadas que caben en 5 s)** | 3 | 5 s | una pasada cada vez que el cuchillo se recarga, 5 s | `2·G × n.º de pasadas` | Sí (HIT) | Por LUCK | Es el máximo: el objetivo siempre a tiro y OMORI siempre a tope de velocidad (en la práctica hay que dar la vuelta y recuperar velocidad tras cada pasada). |
| MANIC | **TRICKSHOT (desde 50 bloques)** | 6 | ≈ 5 s | cuchillo lanzado + patada voladora | `2·G + 6·G = 8·G` | No | Por LUCK | Objetivo a 10–50 bloques; el cuchillo lo clava en el sitio; la patada lanza 6–15 bloques. No puede fallar. |
| MANIC | **TRICKSHOT (desde 10 bloques)** | 6 | ≈ 3 s | cuchillo lanzado + patada voladora | `2·G + (2 + 4·p)·G, con p = (carrera − 10) / 40` | No | Por LUCK | La patada vale de 2·G (10 bloques de carrera) a 6·G (50 o más). |
| MANIC | **FRENZY (todas las teclas acertadas)** | 10 | 15 s de cortes (tras hasta 5 s de carrera) | un corte por tecla acertada durante 15 s + corte final | `7·G (repartidos entre todos los cortes) + 3·G = 10·G` | No | Por LUCK | Corre al doble de velocidad sin poder parar; el corte final lanza 6 bloques. Cada tecla fallada es un corte perdido (MISS); con un 10 % falladas se acaba sin corte final. No puede fallar por HIT. |
| FURIOUS | **CRIPPLING STAB** | 3 | 0,75 s | 1 puñalada tras el golpe que lo activa | `3·G` | Sí (HIT) | Por LUCK | Deja VULNERABLE 60 s: el siguiente golpe que reciba (o la siguiente skill entera) hace ×1,5. |
| FURIOUS | **LACERATION (por objetivo)** | 6 | 1,3 s | 1 corte a todo lo que haya en 4 × 4 bloques delante | `4·G a cada objetivo` | Sí (HIT) | Por LUCK | BLEEDING 30 s: cada 2 s pierde el 10,0 % del HEART que le quede, ignorando armadura y resistencias (nunca mata). |
| FURIOUS | **TERMINATE (wrath ×1,0: sin cargar)** | 10 | hasta 10 s de carga + 3,6 s | puñalada (20 %) + 10 giros (1 % c/u) + corte final (70 %) | `5·G × wrath` | No | Por LUCK | Wrath: empieza en 1,0; cada línea parada sobre el corazón suma de 0,05 a 0,4; el daño recibido mientras se cubre suma 1,0 por cada 20 % de su HEART. Deja BLEEDING 10 s × wrath. No puede fallar. |
| FURIOUS | **TERMINATE (wrath ×3,0)** | 10 | hasta 10 s de carga + 3,6 s | puñalada (20 %) + 10 giros (1 % c/u) + corte final (70 %) | `5·G × 3 = 15·G` | No | Por LUCK | Igual, con el wrath cargado hasta ×3,0 (p. ej. 5 líneas por el centro del corazón). |
| MISERABLE | **DEFENSIVE RECOVERY (un parry)** | 3 | 10 s | 1 contraataque por cada golpe desviado, durante 10 s | `1,5·G por parry` | No | Por LUCK | No ataca durante 10 s; el contraataque deja JUICE LEAK 20 s y no puede fallar. En su otro modo cura un 10 % del HEART máximo por segundo a cambio de un 10 % del JUICE máximo. |
| MISERABLE | **STABBING STANCE (una puñalada)** | 6 | 20 s | cada golpe, cargado del todo (carga el doble de lenta) | `(G × 1,5) × 1,5 + 2: siempre crítica` | Sí (HIT) | Siempre | ×2 en vez de ×1,5 si el objetivo ya no tiene JUICE. Cada puñalada: JUICE LEAK +20 s (máx. 45 s); inutiliza un escudo 3 s. |
| MISERABLE | **STABBING STANCE (sus 20 s enteros)** | 6 | 20 s | una puñalada cada vez que se carga, 20 s | `((G × 1,5) × 1,5 + 2) × n.º de puñaladas` | Sí (HIT) | Siempre | Golpeando en cuanto se carga cada vez, con el objetivo siempre a tiro. |
| MISERABLE | **MEMENTO MORI** | 10 | hasta 20 s sentado + 4 s | corte (8 %) + 5 puñaladas rápidas (8 % c/u) + puñalada final (52 %) | `10 × (1,5·G + 2): diez golpes críticos` | No | Ya contados en la base | Sentado hasta 20 s tecleando 3 frases (recibe la mitad de daño); luego tiene 60 s para dar el golpe que lo activa. No puede fallar. Deja JUICE EXHAUSTION 60 s. |

## Cálculo y medición

- **Base**: la suma de lo que la fórmula pide al juego, sin azar.
- **Pedido en la prueba**: lo que el juego recibió de verdad como base (media de los usos); debe coincidir con la base calculada.
- **Media esperada**: la base con HIT y críticos.
- **Medido**: el HEART que quitó de verdad en la prueba (media; entre paréntesis el menor y el mayor). Con pocos usos, el azar (±20 %, críticos, fallos) lo mueve bastante.

| Follow-up | Emoción | Cálculo de la base | Base | Pedido en la prueba | Media esperada | Medido (mín–máx) | Muestras | ENERGY | Esperado por ENERGY |
|---|---|---|---|---|---|---|---|---|---|
| **ATTACK AGAIN** | NEUTRAL | 2,0 × 14,21 | 28,4 | 28,4 | 29,3 | 28,9 (23,6–37,0) | 20 usos | 3 | 9,8 |
| **TRIP** | NEUTRAL | 10,40 | 10,4 | 10,4 | 10,8 | 10,3 (8,4–12,4) | 20 usos | 3 | 3,6 |
| **FINAL STRIKE (todos los cortes a tiempo)** | NEUTRAL | 13,0 × 7,56 + 22,67 | 121 | 121 | 125 | 126 (113–140) | 8 usos | 10 | 12,5 |
| **FINAL STRIKE (ningún corte a tiempo)** | NEUTRAL | 7,56 + 12,0 × 1,21 + 3,63 | 25,7 | 25,7 | 26,0 | 27,1 (26,8–27,4) | 2 usos | 10 | 2,6 |
| **SPRINT (una pasada)** | MANIC | 19,80 | 19,8 | 19,8 | 15,5 | 15,5 (0,0–37,5) | 220 golpes | 3 | 5,2 |
| **SPRINT (todas las pasadas que caben en 5 s)** | MANIC | 11,0 × 19,80 | 218 | 218 | 171 | 171 (112–238) | 20 usos | 3 | 56,9 |
| **TRICKSHOT (desde 50 bloques)** | MANIC | 19,80 + 59,40 | 79,2 | 79,2 | 87,9 | 79,8 (65,0–103) | 16 usos | 6 | 14,7 |
| **TRICKSHOT (desde 10 bloques)** | MANIC | 19,80 + 22,82 | 42,6 | 42,6 | 47,7 | 45,8 (39,0–50,0) | 4 usos | 6 | 7,9 |
| **FRENZY (todas las teclas acertadas)** | MANIC | 72,0 × 0,96 + 29,70 | 99,0 | 99,0 | 138 | 136 (128–148) | 8 usos | 10 | 13,8 |
| **CRIPPLING STAB** | FURIOUS | 53,46 | 53,5 | 53,5 | 54,9 | 56,0 (44,5–70,5) | 20 usos | 3 | 18,3 |
| **LACERATION (por objetivo)** | FURIOUS | 71,28 | 71,3 | 71,3 | 73,2 | 71,1 (57,4–98,1) | 20 usos | 6 | 12,2 |
| **TERMINATE (wrath ×1,0: sin cargar)** | FURIOUS | 17,82 + 10,0 × 0,89 + 62,37 | 89,1 | 89,1 | 92,5 | 86,6 (75,2–98,6) | 20 usos | 10 | 9,3 |
| **TERMINATE (wrath ×3,0)** | FURIOUS | 53,46 + 10,0 × 2,67 + 187,11 | 267 | 267 | 275 | 272 (241–333) | 20 usos | 10 | 27,5 |
| **DEFENSIVE RECOVERY (un parry)** | MISERABLE | 14,85 | 14,9 | 14,9 | 15,3 | 15,5 (11,9–27,2) | 60 golpes | 3 | 5,1 |
| **STABBING STANCE (una puñalada)** | MISERABLE | 14,85 | 14,9 | 14,9 | 24,3 | 24,1 (19,8–28,7) | 140 golpes | 6 | 4,0 |
| **STABBING STANCE (sus 20 s enteros)** | MISERABLE | 11,0 × 14,85 | 163 | 163 | 267 | 265 (259–273) | 4 usos | 6 | 44,5 |
| **MEMENTO MORI** | MISERABLE | 6,0 × 13,48 + 87,62 | 169 | 169 | 169 | 167 (152–192) | 20 usos | 10 | 16,9 |

Comprobación de las fórmulas en la prueba: **en todos los usos, cada golpe pedido al juego fue exactamente el de su fórmula** (la prueba lo comprueba golpe a golpe y falla si no).

## Ranking

| # | Por daño total esperado | HEART | × golpe normal | = segundos de golpes normales | | Por daño esperado por punto de ENERGY | HEART / ENERGY |
|---|---|---|---|---|---|---|---|
| 1 | TERMINATE (wrath ×3,0) · FURIOUS | 275 | 15,0 | 9,7 s | | SPRINT (todas las pasadas que caben en 5 s) · MANIC | 56,9 |
| 2 | STABBING STANCE (sus 20 s enteros) · MISERABLE | 267 | 26,1 | 24,8 s | | STABBING STANCE (sus 20 s enteros) · MISERABLE | 44,5 |
| 3 | SPRINT (todas las pasadas que caben en 5 s) · MANIC | 171 | 21,6 | 9,7 s | | TERMINATE (wrath ×3,0) · FURIOUS | 27,5 |
| 4 | MEMENTO MORI · MISERABLE | 169 | 16,4 | 15,6 s | | CRIPPLING STAB · FURIOUS | 18,3 |
| 5 | FRENZY (todas las teclas acertadas) · MANIC | 138 | 17,5 | 7,9 s | | MEMENTO MORI · MISERABLE | 16,9 |
| 6 | FINAL STRIKE (todos los cortes a tiempo) · NEUTRAL | 125 | 12,2 | 8,0 s | | TRICKSHOT (desde 50 bloques) · MANIC | 14,7 |
| 7 | TERMINATE (wrath ×1,0: sin cargar) · FURIOUS | 92,5 | 5,0 | 3,3 s | | FRENZY (todas las teclas acertadas) · MANIC | 13,8 |
| 8 | TRICKSHOT (desde 50 bloques) · MANIC | 87,9 | 11,1 | 5,0 s | | FINAL STRIKE (todos los cortes a tiempo) · NEUTRAL | 12,5 |
| 9 | LACERATION (por objetivo) · FURIOUS | 73,2 | 4,0 | 2,6 s | | LACERATION (por objetivo) · FURIOUS | 12,2 |
| 10 | CRIPPLING STAB · FURIOUS | 54,9 | 3,0 | 1,9 s | | ATTACK AGAIN · NEUTRAL | 9,8 |
| 11 | TRICKSHOT (desde 10 bloques) · MANIC | 47,7 | 6,0 | 2,7 s | | TERMINATE (wrath ×1,0: sin cargar) · FURIOUS | 9,3 |
| 12 | ATTACK AGAIN · NEUTRAL | 29,3 | 2,9 | 1,9 s | | TRICKSHOT (desde 10 bloques) · MANIC | 7,9 |
| 13 | FINAL STRIKE (ningún corte a tiempo) · NEUTRAL | 26,0 | 2,5 | 1,6 s | | SPRINT (una pasada) · MANIC | 5,2 |
| 14 | STABBING STANCE (una puñalada) · MISERABLE | 24,3 | 2,4 | 2,3 s | | DEFENSIVE RECOVERY (un parry) · MISERABLE | 5,1 |
| 15 | SPRINT (una pasada) · MANIC | 15,5 | 2,0 | 0,9 s | | STABBING STANCE (una puñalada) · MISERABLE | 4,0 |
| 16 | DEFENSIVE RECOVERY (un parry) · MISERABLE | 15,3 | 1,5 | 1,4 s | | TRIP · NEUTRAL | 3,6 |
| 17 | TRIP · NEUTRAL | 10,8 | 1,1 | 0,7 s | | FINAL STRIKE (ningún corte a tiempo) · NEUTRAL | 2,6 |

- «× golpe normal»: cuántos golpes normales de cuchillo de esa misma emoción (con sus fallos y críticos) vale.
- «= segundos de golpes normales»: cuánto tiempo golpeando normal, en cuanto se recarga el cuchillo, hace falta para igualarlo con esa emoción (compáralo con lo que dura el follow-up, en la tabla de fórmulas).

## FINAL STRIKE frente a los otros terceros follow-ups

La regla pedida: FINAL STRIKE (con todos los cortes a tiempo) debe valer **al menos un 70 %** de la media de los terceros follow-ups de las otras emociones (FRENZY con todas las teclas, TERMINATE y MEMENTO MORI), cada uno con su emoción al máximo. El wrath de TERMINATE no tiene un valor único: se cuentan sus dos filas de la tabla (×1,0 y ×3,0; entre las dos, como un ×2,0). Por eso los cortes de FINAL STRIKE valen **×2,85** los de la skill (antes ×1,5). Media esperada, con el SHINY KNIFE y sin CHARM:

| Nivel | G | FINAL STRIKE | FRENZY | TERMINATE ×1 | TERMINATE ×3 | MEMENTO MORI | Media de los otros | FINAL STRIKE / media |
|---|---|---|---|---|---|---|---|---|
| 1 | 5,50 | **70,3** | 89,7 | 51,9 | 153 | 103 | 99,4 | **70,7 %** |
| 30 | 9,90 | **125** | 138 | 92,5 | 275 | 169 | 169 | **74,4 %** |
| 50 | 14,00 | **177** | 183 | 130 | 389 | 230 | 233 | **75,8 %** |

El nivel 1 es el caso más justo: lo que no depende de G (los 2 de HEART de cada crítico, que FRENZY reparte entre muchos cortes) pesa más cuanto más flojo es OMORI.

## Lo que no es daño directo

- **BLEEDING de LACERATION** (medido): en sus 30 s el husk perdió **794 de 1000 de HEART** (79,4 %). Por la regla: 15 veces un 10,0 % de lo que le queda = 1 − 0,90^15 = 79,4 %. Es un porcentaje: contra objetivos con mucho HEART vale mucho más que cualquier golpe (aunque nunca mata por sí solo).
  - **Desde el 2026-12-24** cada pérdida es de **15 de HEART como mucho** (`bleeding.mostDamage` en `omori-server.toml`): en 30 s, 225 como mucho. Los 794 de arriba y la columna de la tabla son de antes de ese límite.
- **DEFENSIVE RECOVERY, modo curación** (medido): en 5 s curó **102,50 de 205,00 de HEART** gastando 65 de 129 de JUICE (un 10 % del HEART máximo por segundo, por un 10 % del JUICE máximo).
- **VULNERABLE** (CRIPPLING STAB, 60 s): el siguiente golpe que reciba el objetivo hace ×1,5; una skill o follow-up de varios golpes cuenta entera como un solo golpe (p. ej. un TERMINATE entero ×1,5).
- **TERMINATE** deja además BLEEDING 10 s × wrath; **STABBING STANCE** y el parry dejan JUICE LEAK; **MEMENTO MORI** deja JUICE EXHAUSTION 60 s.
- **El golpe que activa** ATTACK AGAIN, FINAL STRIKE, CRIPPLING STAB, TERMINATE y MEMENTO MORI es un golpe normal de cuchillo aparte, que no está sumado en las tablas (su media está en la primera tabla, «Golpe normal»).
- Los **críticos suman 2 de HEART fijos** cada uno: a los follow-ups de muchos golpes pequeños (FRENZY, FINAL STRIKE) les cunden mucho más que a los de un solo golpe grande, sobre todo con la LUCK de MANIC.

## Detalle de cada uso en la prueba

| Follow-up (prueba) | Uso | Golpes propios | Fallos (MISS) | Críticos | Base pedida | HEART quitado | Nota |
|---|---|---|---|---|---|---|---|
| ATTACK AGAIN | 1 | 2 | 0 | 0 | 28,4 | 26,2 |  |
| ATTACK AGAIN | 2 | 2 | 0 | 1 | 28,4 | 31,3 |  |
| ATTACK AGAIN | 3 | 2 | 0 | 0 | 28,4 | 30,1 |  |
| ATTACK AGAIN | 4 | 2 | 0 | 0 | 28,4 | 28,7 |  |
| ATTACK AGAIN | 5 | 2 | 0 | 0 | 28,4 | 30,1 |  |
| ATTACK AGAIN | 1 | 2 | 0 | 0 | 28,4 | 33,2 |  |
| ATTACK AGAIN | 2 | 2 | 0 | 0 | 28,4 | 27,5 |  |
| ATTACK AGAIN | 3 | 2 | 0 | 0 | 28,4 | 27,2 |  |
| ATTACK AGAIN | 4 | 2 | 0 | 0 | 28,4 | 29,9 |  |
| ATTACK AGAIN | 5 | 2 | 0 | 0 | 28,4 | 31,4 |  |
| ATTACK AGAIN | 1 | 2 | 0 | 0 | 28,4 | 28,7 |  |
| ATTACK AGAIN | 2 | 2 | 0 | 1 | 28,4 | 34,2 |  |
| ATTACK AGAIN | 3 | 2 | 0 | 0 | 28,4 | 25,9 |  |
| ATTACK AGAIN | 4 | 2 | 0 | 0 | 28,4 | 27,9 |  |
| ATTACK AGAIN | 5 | 2 | 0 | 0 | 28,4 | 23,6 |  |
| ATTACK AGAIN | 1 | 2 | 0 | 0 | 28,4 | 26,6 |  |
| ATTACK AGAIN | 2 | 2 | 0 | 0 | 28,4 | 27,5 |  |
| ATTACK AGAIN | 3 | 2 | 0 | 0 | 28,4 | 26,3 |  |
| ATTACK AGAIN | 4 | 2 | 0 | 0 | 28,4 | 25,3 |  |
| ATTACK AGAIN | 5 | 2 | 0 | 1 | 28,4 | 37,0 |  |
| TRIP | 1 | 1 | 0 | 0 | 10,4 | 8,4 |  |
| TRIP | 2 | 1 | 0 | 0 | 10,4 | 12,4 |  |
| TRIP | 3 | 1 | 0 | 0 | 10,4 | 11,3 |  |
| TRIP | 4 | 1 | 0 | 0 | 10,4 | 12,0 |  |
| TRIP | 5 | 1 | 0 | 0 | 10,4 | 10,4 |  |
| TRIP | 1 | 1 | 0 | 0 | 10,4 | 8,5 |  |
| TRIP | 2 | 1 | 0 | 0 | 10,4 | 11,7 |  |
| TRIP | 3 | 1 | 0 | 0 | 10,4 | 8,8 |  |
| TRIP | 4 | 1 | 0 | 0 | 10,4 | 11,1 |  |
| TRIP | 5 | 1 | 0 | 0 | 10,4 | 8,9 |  |
| TRIP | 1 | 1 | 0 | 0 | 10,4 | 11,3 |  |
| TRIP | 2 | 1 | 0 | 0 | 10,4 | 10,7 |  |
| TRIP | 3 | 1 | 0 | 0 | 10,4 | 10,5 |  |
| TRIP | 4 | 1 | 0 | 0 | 10,4 | 12,4 |  |
| TRIP | 5 | 1 | 0 | 0 | 10,4 | 10,2 |  |
| TRIP | 1 | 1 | 0 | 0 | 10,4 | 9,2 |  |
| TRIP | 2 | 1 | 0 | 0 | 10,4 | 9,0 |  |
| TRIP | 3 | 1 | 0 | 0 | 10,4 | 9,7 |  |
| TRIP | 4 | 1 | 0 | 0 | 10,4 | 9,6 |  |
| TRIP | 5 | 1 | 0 | 0 | 10,4 | 10,0 |  |
| FINAL STRIKE | 1 | 14 | 0 | 1 | 121 | 128 |  |
| FINAL STRIKE | 2 | 14 | 0 | 3 | 121 | 140 |  |
| FINAL STRIKE | 3 | 14 | 0 | 2 | 121 | 140 |  |
| FINAL STRIKE | 4 | 14 | 0 | 0 | 121 | 120 |  |
| FINAL STRIKE | 1 | 14 | 0 | 0 | 121 | 126 |  |
| FINAL STRIKE | 2 | 14 | 0 | 0 | 121 | 115 |  |
| FINAL STRIKE | 3 | 14 | 0 | 0 | 121 | 113 |  |
| FINAL STRIKE | 4 | 14 | 0 | 0 | 121 | 124 |  |
| FINAL STRIKE MISTIMED | 5 | 14 | 0 | 0 | 25,7 | 27,4 |  |
| FINAL STRIKE MISTIMED | 5 | 14 | 0 | 0 | 25,7 | 26,8 |  |
| SPRINT | 1 | 11 | 4 | 2 | 218 | 166 |  |
| SPRINT | 2 | 11 | 3 | 0 | 218 | 156 |  |
| SPRINT | 3 | 11 | 4 | 1 | 218 | 150 |  |
| SPRINT | 4 | 11 | 1 | 1 | 218 | 212 |  |
| SPRINT | 5 | 11 | 3 | 0 | 218 | 164 |  |
| SPRINT | 1 | 11 | 3 | 2 | 218 | 182 |  |
| SPRINT | 2 | 11 | 5 | 1 | 218 | 137 |  |
| SPRINT | 3 | 11 | 5 | 1 | 218 | 133 |  |
| SPRINT | 4 | 11 | 2 | 1 | 218 | 188 |  |
| SPRINT | 5 | 11 | 1 | 4 | 218 | 238 |  |
| SPRINT | 1 | 11 | 4 | 2 | 218 | 159 |  |
| SPRINT | 2 | 11 | 6 | 2 | 218 | 120 |  |
| SPRINT | 3 | 11 | 6 | 1 | 218 | 112 |  |
| SPRINT | 4 | 11 | 5 | 0 | 218 | 124 |  |
| SPRINT | 5 | 11 | 3 | 3 | 218 | 204 |  |
| SPRINT | 1 | 11 | 2 | 2 | 218 | 208 |  |
| SPRINT | 2 | 11 | 3 | 2 | 218 | 195 |  |
| SPRINT | 3 | 11 | 3 | 2 | 218 | 185 |  |
| SPRINT | 4 | 11 | 2 | 3 | 218 | 207 |  |
| SPRINT | 5 | 11 | 3 | 1 | 218 | 170 |  |
| TRICKSHOT | 1 | 2 | 0 | 0 | 79,2 | 75,8 | kick=6.000 |
| TRICKSHOT | 2 | 2 | 0 | 0 | 79,2 | 66,4 | kick=6.000 |
| TRICKSHOT | 3 | 2 | 0 | 0 | 79,2 | 78,4 | kick=6.000 |
| TRICKSHOT | 4 | 2 | 0 | 0 | 79,2 | 78,3 | kick=6.000 |
| TRICKSHOT | 1 | 2 | 0 | 0 | 79,2 | 73,5 | kick=6.000 |
| TRICKSHOT | 2 | 2 | 0 | 1 | 79,2 | 78,8 | kick=6.000 |
| TRICKSHOT | 3 | 2 | 0 | 0 | 79,2 | 72,9 | kick=6.000 |
| TRICKSHOT | 4 | 2 | 0 | 1 | 79,2 | 97,6 | kick=6.000 |
| TRICKSHOT | 1 | 2 | 0 | 0 | 79,2 | 68,4 | kick=6.000 |
| TRICKSHOT | 2 | 2 | 0 | 1 | 79,2 | 94,9 | kick=6.000 |
| TRICKSHOT | 3 | 2 | 0 | 0 | 79,2 | 65,0 | kick=6.000 |
| TRICKSHOT | 4 | 2 | 0 | 1 | 79,2 | 103 | kick=6.000 |
| TRICKSHOT | 1 | 2 | 0 | 0 | 79,2 | 85,8 | kick=6.000 |
| TRICKSHOT | 2 | 2 | 0 | 1 | 79,2 | 93,2 | kick=6.000 |
| TRICKSHOT | 3 | 2 | 0 | 0 | 79,2 | 72,4 | kick=6.000 |
| TRICKSHOT | 4 | 2 | 0 | 0 | 79,2 | 72,9 | kick=6.000 |
| TRICKSHOT NEAR | 5 | 2 | 0 | 0 | 42,6 | 50,0 | kick=2.305 |
| TRICKSHOT NEAR | 5 | 2 | 0 | 0 | 42,6 | 46,1 | kick=2.305 |
| TRICKSHOT NEAR | 5 | 2 | 0 | 0 | 42,6 | 39,0 | kick=2.305 |
| TRICKSHOT NEAR | 5 | 2 | 0 | 1 | 42,6 | 48,2 | kick=2.305 |
| FRENZY | 1 | 73 | 0 | 13 | 99,0 | 128 | marks=72, cuts=72, ended=72/1 |
| FRENZY | 2 | 73 | 0 | 16 | 99,0 | 136 | marks=72, cuts=72, ended=72/1 |
| FRENZY | 1 | 73 | 0 | 16 | 99,0 | 142 | marks=72, cuts=72, ended=72/1 |
| FRENZY | 2 | 73 | 0 | 17 | 99,0 | 148 | marks=72, cuts=72, ended=72/1 |
| FRENZY | 1 | 73 | 0 | 13 | 99,0 | 131 | marks=72, cuts=72, ended=72/1 |
| FRENZY | 2 | 73 | 0 | 13 | 99,0 | 138 | marks=72, cuts=72, ended=72/1 |
| FRENZY | 1 | 73 | 0 | 14 | 99,0 | 128 | marks=72, cuts=72, ended=72/1 |
| FRENZY | 2 | 73 | 0 | 15 | 99,0 | 137 | marks=72, cuts=72, ended=72/1 |
| CRIPPLING STAB | 1 | 1 | 0 | 1 | 53,5 | 70,5 | vulnerable=true |
| CRIPPLING STAB | 2 | 1 | 0 | 0 | 53,5 | 56,5 | vulnerable=true |
| CRIPPLING STAB | 3 | 1 | 0 | 0 | 53,5 | 45,5 | vulnerable=true |
| CRIPPLING STAB | 4 | 1 | 0 | 0 | 53,5 | 48,8 | vulnerable=true |
| CRIPPLING STAB | 5 | 1 | 0 | 0 | 53,5 | 62,3 | vulnerable=true |
| CRIPPLING STAB | 1 | 1 | 0 | 0 | 53,5 | 50,1 | vulnerable=true |
| CRIPPLING STAB | 2 | 1 | 0 | 0 | 53,5 | 56,2 | vulnerable=true |
| CRIPPLING STAB | 3 | 1 | 0 | 0 | 53,5 | 60,6 | vulnerable=true |
| CRIPPLING STAB | 4 | 1 | 0 | 0 | 53,5 | 64,1 | vulnerable=true |
| CRIPPLING STAB | 5 | 1 | 0 | 0 | 53,5 | 57,4 | vulnerable=true |
| CRIPPLING STAB | 1 | 1 | 0 | 0 | 53,5 | 55,3 | vulnerable=true |
| CRIPPLING STAB | 2 | 1 | 0 | 0 | 53,5 | 58,1 | vulnerable=true |
| CRIPPLING STAB | 3 | 1 | 0 | 0 | 53,5 | 49,4 | vulnerable=true |
| CRIPPLING STAB | 4 | 1 | 0 | 0 | 53,5 | 62,8 | vulnerable=true |
| CRIPPLING STAB | 5 | 1 | 0 | 0 | 53,5 | 63,9 | vulnerable=true |
| CRIPPLING STAB | 1 | 1 | 0 | 0 | 53,5 | 52,3 | vulnerable=true |
| CRIPPLING STAB | 2 | 1 | 0 | 0 | 53,5 | 44,5 | vulnerable=true |
| CRIPPLING STAB | 3 | 1 | 0 | 0 | 53,5 | 54,1 | vulnerable=true |
| CRIPPLING STAB | 4 | 1 | 0 | 0 | 53,5 | 50,0 | vulnerable=true |
| CRIPPLING STAB | 5 | 1 | 0 | 0 | 53,5 | 57,3 | vulnerable=true |
| LACERATION | 1 | 1 | 0 | 0 | 71,3 | 68,4 |  |
| LACERATION | 2 | 1 | 0 | 0 | 71,3 | 61,8 |  |
| LACERATION | 3 | 1 | 0 | 0 | 71,3 | 71,6 |  |
| LACERATION | 4 | 1 | 0 | 0 | 71,3 | 72,3 |  |
| LACERATION | 5 | 1 | 0 | 0 | 71,3 | 84,6 |  |
| LACERATION | 1 | 1 | 0 | 0 | 71,3 | 68,8 |  |
| LACERATION | 2 | 1 | 0 | 0 | 71,3 | 58,9 |  |
| LACERATION | 3 | 1 | 0 | 0 | 71,3 | 60,1 |  |
| LACERATION | 4 | 1 | 0 | 0 | 71,3 | 57,5 |  |
| LACERATION | 5 | 1 | 0 | 0 | 71,3 | 81,3 |  |
| LACERATION | 1 | 1 | 0 | 0 | 71,3 | 68,5 | bled=794.11, of=1000.00 |
| LACERATION | 2 | 1 | 0 | 0 | 71,3 | 73,1 |  |
| LACERATION | 3 | 1 | 0 | 0 | 71,3 | 75,1 |  |
| LACERATION | 4 | 1 | 0 | 0 | 71,3 | 78,6 |  |
| LACERATION | 5 | 1 | 0 | 0 | 71,3 | 57,4 |  |
| LACERATION | 1 | 1 | 0 | 1 | 71,3 | 98,1 | bled=794.11, of=1000.00 |
| LACERATION | 2 | 1 | 0 | 0 | 71,3 | 83,5 |  |
| LACERATION | 3 | 1 | 0 | 0 | 71,3 | 74,2 |  |
| LACERATION | 4 | 1 | 0 | 0 | 71,3 | 70,3 |  |
| LACERATION | 5 | 1 | 0 | 0 | 71,3 | 58,1 |  |
| TERMINATE X1 | 1 | 12 | 0 | 0 | 89,1 | 96,9 | wrath=1.00, blows=12 |
| TERMINATE X1 | 2 | 12 | 0 | 1 | 89,1 | 86,4 | wrath=1.00, blows=12 |
| TERMINATE X1 | 3 | 12 | 0 | 0 | 89,1 | 85,8 | wrath=1.00, blows=12 |
| TERMINATE X1 | 4 | 12 | 0 | 0 | 89,1 | 88,9 | wrath=1.00, blows=12 |
| TERMINATE X1 | 5 | 12 | 0 | 0 | 89,1 | 84,9 | wrath=1.00, blows=12 |
| TERMINATE X1 | 1 | 12 | 0 | 1 | 89,1 | 98,6 | wrath=1.00, blows=12 |
| TERMINATE X1 | 2 | 12 | 0 | 1 | 89,1 | 88,7 | wrath=1.00, blows=12 |
| TERMINATE X1 | 3 | 12 | 0 | 0 | 89,1 | 93,1 | wrath=1.00, blows=12 |
| TERMINATE X1 | 4 | 12 | 0 | 1 | 89,1 | 84,7 | wrath=1.00, blows=12 |
| TERMINATE X1 | 5 | 12 | 0 | 2 | 89,1 | 90,9 | wrath=1.00, blows=12 |
| TERMINATE X1 | 1 | 12 | 0 | 1 | 89,1 | 84,1 | wrath=1.00, blows=12 |
| TERMINATE X1 | 2 | 12 | 0 | 1 | 89,1 | 90,7 | wrath=1.00, blows=12 |
| TERMINATE X1 | 3 | 12 | 0 | 0 | 89,1 | 83,7 | wrath=1.00, blows=12 |
| TERMINATE X1 | 4 | 12 | 0 | 0 | 89,1 | 80,6 | wrath=1.00, blows=12 |
| TERMINATE X1 | 5 | 12 | 0 | 0 | 89,1 | 79,6 | wrath=1.00, blows=12 |
| TERMINATE X1 | 1 | 12 | 0 | 2 | 89,1 | 80,5 | wrath=1.00, blows=12 |
| TERMINATE X1 | 2 | 12 | 0 | 1 | 89,1 | 90,1 | wrath=1.00, blows=12 |
| TERMINATE X1 | 3 | 12 | 0 | 0 | 89,1 | 91,6 | wrath=1.00, blows=12 |
| TERMINATE X1 | 4 | 12 | 0 | 0 | 89,1 | 75,2 | wrath=1.00, blows=12 |
| TERMINATE X1 | 5 | 12 | 0 | 0 | 89,1 | 76,5 | wrath=1.00, blows=12 |
| TERMINATE X3 | 1 | 12 | 0 | 1 | 267 | 296 | wrath=3.00, blows=12 |
| TERMINATE X3 | 2 | 12 | 0 | 1 | 267 | 241 | wrath=3.00, blows=12 |
| TERMINATE X3 | 3 | 12 | 0 | 1 | 267 | 245 | wrath=3.00, blows=12 |
| TERMINATE X3 | 4 | 12 | 0 | 0 | 267 | 274 | wrath=3.00, blows=12 |
| TERMINATE X3 | 5 | 12 | 0 | 1 | 267 | 271 | wrath=3.00, blows=12 |
| TERMINATE X3 | 1 | 12 | 0 | 1 | 267 | 270 | wrath=3.00, blows=12 |
| TERMINATE X3 | 2 | 12 | 0 | 1 | 267 | 318 | wrath=3.00, blows=12 |
| TERMINATE X3 | 3 | 12 | 0 | 1 | 267 | 273 | wrath=3.00, blows=12 |
| TERMINATE X3 | 4 | 12 | 0 | 1 | 267 | 241 | wrath=3.00, blows=12 |
| TERMINATE X3 | 5 | 12 | 0 | 0 | 267 | 275 | wrath=3.00, blows=12 |
| TERMINATE X3 | 1 | 12 | 0 | 0 | 267 | 249 | wrath=3.00, blows=12 |
| TERMINATE X3 | 2 | 12 | 0 | 1 | 267 | 265 | wrath=3.00, blows=12 |
| TERMINATE X3 | 3 | 12 | 0 | 0 | 267 | 283 | wrath=3.00, blows=12 |
| TERMINATE X3 | 4 | 12 | 0 | 1 | 267 | 273 | wrath=3.00, blows=12 |
| TERMINATE X3 | 5 | 12 | 0 | 0 | 267 | 274 | wrath=3.00, blows=12 |
| TERMINATE X3 | 1 | 12 | 0 | 0 | 267 | 248 | wrath=3.00, blows=12 |
| TERMINATE X3 | 2 | 12 | 0 | 0 | 267 | 249 | wrath=3.00, blows=12 |
| TERMINATE X3 | 3 | 12 | 0 | 1 | 267 | 313 | wrath=3.00, blows=12 |
| TERMINATE X3 | 4 | 12 | 0 | 0 | 267 | 243 | wrath=3.00, blows=12 |
| TERMINATE X3 | 5 | 12 | 0 | 1 | 267 | 333 | wrath=3.00, blows=12 |
| DEFENSIVE RECOVERY | 1 | 3 | 0 | 0 | 44,6 | 38,4 |  |
| DEFENSIVE RECOVERY | 2 | 3 | 0 | 0 | 44,6 | 47,2 |  |
| DEFENSIVE RECOVERY | 3 | 3 | 0 | 0 | 44,6 | 43,3 |  |
| DEFENSIVE RECOVERY | 4 | 3 | 0 | 0 | 44,6 | 51,8 |  |
| DEFENSIVE RECOVERY | 5 | 3 | 0 | 0 | 44,6 | 42,0 |  |
| DEFENSIVE RECOVERY | 1 | 3 | 0 | 0 | 44,6 | 43,8 |  |
| DEFENSIVE RECOVERY | 2 | 3 | 0 | 0 | 44,6 | 40,6 |  |
| DEFENSIVE RECOVERY | 3 | 3 | 0 | 0 | 44,6 | 47,9 |  |
| DEFENSIVE RECOVERY | 4 | 3 | 0 | 1 | 44,6 | 55,5 |  |
| DEFENSIVE RECOVERY | 5 | 3 | 0 | 0 | 44,6 | 42,1 |  |
| DEFENSIVE RECOVERY | 1 | 3 | 0 | 0 | 44,6 | 44,6 |  |
| DEFENSIVE RECOVERY | 2 | 3 | 0 | 0 | 44,6 | 47,2 |  |
| DEFENSIVE RECOVERY | 3 | 3 | 0 | 0 | 44,6 | 45,3 |  |
| DEFENSIVE RECOVERY | 4 | 3 | 0 | 0 | 44,6 | 48,4 |  |
| DEFENSIVE RECOVERY | 5 | 3 | 0 | 0 | 44,6 | 40,0 |  |
| DEFENSIVE RECOVERY | 1 | 3 | 0 | 0 | 44,6 | 46,8 |  |
| DEFENSIVE RECOVERY | 2 | 3 | 0 | 1 | 44,6 | 56,2 |  |
| DEFENSIVE RECOVERY | 3 | 3 | 0 | 0 | 44,6 | 45,3 |  |
| DEFENSIVE RECOVERY | 4 | 3 | 0 | 1 | 44,6 | 55,6 |  |
| DEFENSIVE RECOVERY | 5 | 3 | 0 | 0 | 44,6 | 46,7 |  |
| MEMENTO MORI | 1 | 7 | 0 | 0 | 169 | 159 |  |
| MEMENTO MORI | 2 | 7 | 0 | 0 | 169 | 181 |  |
| MEMENTO MORI | 3 | 7 | 0 | 0 | 169 | 156 |  |
| MEMENTO MORI | 4 | 7 | 0 | 0 | 169 | 171 |  |
| MEMENTO MORI | 5 | 7 | 0 | 0 | 169 | 163 |  |
| MEMENTO MORI | 1 | 7 | 0 | 0 | 169 | 152 |  |
| MEMENTO MORI | 2 | 7 | 0 | 0 | 169 | 156 |  |
| MEMENTO MORI | 3 | 7 | 0 | 0 | 169 | 168 |  |
| MEMENTO MORI | 4 | 7 | 0 | 0 | 169 | 163 |  |
| MEMENTO MORI | 5 | 7 | 0 | 0 | 169 | 152 |  |
| MEMENTO MORI | 1 | 7 | 0 | 0 | 169 | 182 |  |
| MEMENTO MORI | 2 | 7 | 0 | 0 | 169 | 182 |  |
| MEMENTO MORI | 3 | 7 | 0 | 0 | 169 | 177 |  |
| MEMENTO MORI | 4 | 7 | 0 | 0 | 169 | 164 |  |
| MEMENTO MORI | 5 | 7 | 0 | 0 | 169 | 192 |  |
| MEMENTO MORI | 1 | 7 | 0 | 0 | 169 | 156 |  |
| MEMENTO MORI | 2 | 7 | 0 | 0 | 169 | 182 |  |
| MEMENTO MORI | 3 | 7 | 0 | 0 | 169 | 171 |  |
| MEMENTO MORI | 4 | 7 | 0 | 0 | 169 | 154 |  |
| MEMENTO MORI | 5 | 7 | 0 | 0 | 169 | 166 |  |
