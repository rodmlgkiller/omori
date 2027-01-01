import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * FollowUpDamage.java LOG OUT.md [OUT.png]: the "fdmg" test section's lines ("[OMORITEST] FSTAT;..." and "FDMG;...") as
 * the user's table of what each of OMORI's follow-ups deals (in Spanish: it is theirs to read), each beside what its
 * rule says it should (the rules are written out again here, apart from the mod's own code: one is checked against the
 * other), and as a chart.
 * <p>
 * A follow-up's hits: what its rule asks of the game for each (its base: in knife hits, G, the attack damage OMORI has
 * with what it feels); then, as stats/OmoriCombat has every hit of an OMORI's: HIT in a hundred land (but the ones that
 * cannot miss), LUCK in a hundred of those are critical (x 1.5, then + 2; but the ones that never are, or always), and
 * each varies by a fifth either way.
 */
public class FollowUpDamage {

    /** OMORI's numbers feeling that, as the test wrote them. */
    record Stat(String emotion, int level, double knife, double attack, double luck, double hit, double speed, double delay, int heart, int juice) {
        double lands() {
            return Math.min(1, hit / 100);
        }

        double critical() {
            return Math.min(1, luck / 100);
        }
    }

    /** One hit as the game had it: its kind, what was asked, what was left of that before OMORI's own rules, after them, the HEART it took; M missed, C critical. */
    record Hit(String type, double said, double before, double ruled, double took, String flag) {
    }

    /** One use of a follow-up in the test. */
    record Use(String what, String emotion, int run, double knife, List<Hit> hits, String note, String problem) {
        List<Hit> own(Spec spec) {
            return hits.stream().filter(hit -> spec.own.contains(hit.type)).toList();
        }
    }

    /** How a kind of hit is ruled: whether it can miss, and whether it is critical by LUCK (1), never (0), always (2). */
    record Kind(boolean misses, int critical) {
        double mean(double base, Stat stat) {
            double lands = misses ? stat.lands() : 1, luck = critical == 1 ? stat.critical() : critical == 2 ? 1 : 0;
            return lands * (base * (1 + 0.5 * luck) + 2 * luck);
        }
    }

    static final Kind SKILL = new Kind(true, 1), CERTAIN = new Kind(false, 1), COUNTED = new Kind(false, 0), NEVER = new Kind(true, 0), STAB = new Kind(true, 2),
            KNIFE = new Kind(true, 1);

    /** A group of a follow-up's hits that are alike: how many, what each asks (knife hits and HEART besides: a x G + b), how they are ruled. */
    record Part(double count, double perKnife, double plus, Kind kind) {
        double base(Stat stat) {
            return count * (perKnife * stat.knife + plus);
        }

        double mean(Stat stat) {
            return count * kind.mean(perKnife * stat.knife + plus, stat);
        }
    }

    interface Parts {
        List<Part> of(Stat stat, List<Use> uses);
    }

    /**
     * A row of the table: its own name; which of the test's uses it is made of ({@code from}; {@code whole}: only the ones
     * that ran their whole time); whether it is of one hit of them ({@code perHit}) or of a whole use; as it is called;
     * the emotion it is measured in; its ENERGY; which kinds of hit are its own (the knife hit that sets it off is not);
     * its hits in words, its formula in words, what else it does; its parts.
     */
    record Spec(String id, String from, boolean perHit, boolean whole, String name, String emotion, int energy, String time, List<String> own, String hits,
                String formula, String also, Parts parts) {
    }

    /**
     * The mod's own numbers these rules go by, written out again: how many times as hard as the skill's the follow-up FINAL
     * STRIKE's cuts are (followup/FollowUps.FINAL_STRIKE_TIMES: the user's "Final strike deberia llegar a almenos un 70 %
     * del daño medio de otros follow up 3"; half as much again before), and what share of the HEART it has left one loses to
     * BLEEDING each time (effect/Bleeding.SHARE: the user's "debe hacer un 10%de la vida actual como daño"; 0.15 before).
     */
    static final double STRIKE_TIMES = 2.85, BLEEDS = 0.1;

    static double luckTenth(Stat stat) {
        return stat.luck / 10;
    }

    /** How hard a stab of its STABBING STANCE was, of its knife hit, in those uses (half as hard again; as hard again on one with no JUICE left). */
    static double stanceHard(List<Use> uses) {
        double stabs = 0, hard = 0;
        for (Use use : uses) {
            for (Hit hit : use.hits) {
                stabs++;
                hard += hit.said > 0 ? hit.before / hit.said : 1.5;
            }
        }
        return stabs == 0 ? 1.5 : hard / stabs;
    }

    static double hitsEach(List<Use> uses, double or) {
        return uses.isEmpty() ? or : uses.stream().mapToInt(use -> use.hits.size()).average().orElse(or);
    }

    static final List<Spec> SPECS = List.of(
            new Spec("attack_again", "attack_again", false, false, "ATTACK AGAIN", "neutral", 3, "1,5 s", List.of("skill"), "2 cortes tras el golpe que lo activa",
                    "2 × (2·G + LUCK/10) × 0,7", "—",
                    (stat, uses) -> List.of(new Part(2, 2 * 0.7, luckTenth(stat) * 0.7, SKILL))),
            new Spec("trip", "trip", false, false, "TRIP", "neutral", 3, "5 s de espera; el empujón, 1,2 s", List.of("skill"), "1 empujón a quien se acerque a 4 bloques (durante 5 s)",
                    "G + LUCK/10", "Lanza 7 bloques; el objetivo queda un nivel más SAD y con la SPEED muy bajada. Cuesta 6 de ENERGY si OMORI no está NEUTRAL.",
                    (stat, uses) -> List.of(new Part(1, 1, luckTenth(stat), SKILL))),
            new Spec("final_strike", "final_strike", false, false, "FINAL STRIKE (todos los cortes a tiempo)", "neutral", 10, "4,7 s", List.of("skill_armor_applied", "skill_mistimed"),
                    "14 cortes tras el golpe que lo activa (el último vale por 3)",
                    "3·G × " + n2(STRIKE_TIMES) + " × (16/14) × 1,25 = " + n2(3 * STRIKE_TIMES * 16 / 14 * 1.25) + "·G",
                    "OMORI no recibe daño mientras dura; el último corte lanza 4 bloques.",
                    (stat, uses) -> List.of(new Part(13, 3 * STRIKE_TIMES / 14 * 1.25, 0, SKILL), new Part(1, 3 * STRIKE_TIMES / 14 * 3 * 1.25, 0, SKILL))),
            new Spec("final_strike_mistimed", "final_strike_mistimed", false, false, "FINAL STRIKE (ningún corte a tiempo)", "neutral", 10, "4,7 s",
                    List.of("skill_armor_applied", "skill_mistimed"), "14 cortes; sólo el 1.º (que no se cronometra) cuenta como acertado",
                    "3·G × " + n2(STRIKE_TIMES) + " / 14 × (1,25 + 12 × 0,2 + 3 × 0,2) = " + n2(3 * STRIKE_TIMES / 14 * 4.25) + "·G",
                    "Los cortes fuera de tiempo hacen un 20 %, nunca son críticos y salen en gris.",
                    (stat, uses) -> List.of(new Part(1, 3 * STRIKE_TIMES / 14 * 1.25, 0, SKILL), new Part(12, 3 * STRIKE_TIMES / 14 * 0.2, 0, NEVER),
                            new Part(1, 3 * STRIKE_TIMES / 14 * 3 * 0.2, 0, NEVER))),
            new Spec("sprint_one", "sprint", true, false, "SPRINT (una pasada)", "manic", 3, "0,45 s la pasada", List.of("skill"), "1 corte por pasada (dash)",
                    "2·G por pasada", "Durante 5 s corre hasta un 40 % más rápido; a tope, el cuchillo alcanza el doble y cada golpe es una pasada; nada le hace daño durante la pasada.",
                    (stat, uses) -> List.of(new Part(1, 2, 0, SKILL))),
            new Spec("sprint", "sprint", false, false, "SPRINT (todas las pasadas que caben en 5 s)", "manic", 3, "5 s", List.of("skill"),
                    "una pasada cada vez que el cuchillo se recarga, 5 s", "2·G × n.º de pasadas",
                    "Es el máximo: el objetivo siempre a tiro y OMORI siempre a tope de velocidad (en la práctica hay que dar la vuelta y recuperar velocidad tras cada pasada).",
                    (stat, uses) -> List.of(new Part(hitsEach(uses, 1), 2, 0, SKILL))),
            new Spec("trickshot", "trickshot", false, false, "TRICKSHOT (desde 50 bloques)", "manic", 6, "≈ 5 s", List.of("skill_certain"), "cuchillo lanzado + patada voladora",
                    "2·G + 6·G = 8·G", "Objetivo a 10–50 bloques; el cuchillo lo clava en el sitio; la patada lanza 6–15 bloques. No puede fallar.",
                    (stat, uses) -> List.of(new Part(1, 2, 0, CERTAIN), new Part(1, 6, 0, CERTAIN))),
            new Spec("trickshot_near", "trickshot_near", false, false, "TRICKSHOT (desde 10 bloques)", "manic", 6, "≈ 3 s", List.of("skill_certain"), "cuchillo lanzado + patada voladora",
                    "2·G + (2 + 4·p)·G, con p = (carrera − 10) / 40", "La patada vale de 2·G (10 bloques de carrera) a 6·G (50 o más).",
                    (stat, uses) -> List.of(new Part(1, 2, 0, CERTAIN), new Part(1, uses.isEmpty() ? 2.3 : uses.stream()
                            .mapToDouble(use -> use.hits.stream().filter(hit -> hit.type.equals("skill_certain")).skip(1).mapToDouble(hit -> hit.said / use.knife).sum()).average().orElse(2.3),
                            0, CERTAIN))),
            new Spec("frenzy", "frenzy", false, false, "FRENZY (todas las teclas acertadas)", "manic", 10, "15 s de cortes (tras hasta 5 s de carrera)", List.of("skill_frenzy"),
                    "un corte por tecla acertada durante 15 s + corte final", "7·G (repartidos entre todos los cortes) + 3·G = 10·G",
                    "Corre al doble de velocidad sin poder parar; el corte final lanza 6 bloques. Cada tecla fallada es un corte perdido (MISS); con un 10 % falladas se acaba sin corte final. No puede fallar por HIT.",
                    (stat, uses) -> {
                        int cuts = uses.isEmpty() ? 72 : (int) Math.round(uses.stream().mapToInt(use -> use.hits.size() - 1).average().orElse(72));
                        return List.of(new Part(cuts, 7.0 / cuts, 0, CERTAIN), new Part(1, 3, 0, CERTAIN));
                    }),
            new Spec("crippling_stab", "crippling_stab", false, false, "CRIPPLING STAB", "furious", 3, "0,75 s", List.of("skill"), "1 puñalada tras el golpe que lo activa",
                    "3·G", "Deja VULNERABLE 60 s: el siguiente golpe que reciba (o la siguiente skill entera) hace ×1,5.",
                    (stat, uses) -> List.of(new Part(1, 3, 0, SKILL))),
            new Spec("laceration", "laceration", false, false, "LACERATION (por objetivo)", "furious", 6, "1,3 s", List.of("skill"), "1 corte a todo lo que haya en 4 × 4 bloques delante",
                    "4·G a cada objetivo",
                    "BLEEDING 30 s: cada 2 s pierde el " + n(BLEEDS * 100) + " % del HEART que le quede, ignorando armadura y resistencias (nunca mata).",
                    (stat, uses) -> List.of(new Part(1, 4, 0, SKILL))),
            new Spec("terminate_x1", "terminate_x1", false, false, "TERMINATE (wrath ×1,0: sin cargar)", "furious", 10, "hasta 10 s de carga + 3,6 s", List.of("skill_frenzy"),
                    "puñalada (20 %) + 10 giros (1 % c/u) + corte final (70 %)", "5·G × wrath",
                    "Wrath: empieza en 1,0; cada línea parada sobre el corazón suma de 0,05 a 0,4; el daño recibido mientras se cubre suma 1,0 por cada 20 % de su HEART. Deja BLEEDING 10 s × wrath. No puede fallar.",
                    (stat, uses) -> List.of(new Part(1, 5 * 0.2, 0, CERTAIN), new Part(10, 5 * 0.01, 0, CERTAIN), new Part(1, 5 * 0.7, 0, CERTAIN))),
            new Spec("terminate_x3", "terminate_x3", false, false, "TERMINATE (wrath ×3,0)", "furious", 10, "hasta 10 s de carga + 3,6 s", List.of("skill_frenzy"),
                    "puñalada (20 %) + 10 giros (1 % c/u) + corte final (70 %)", "5·G × 3 = 15·G", "Igual, con el wrath cargado hasta ×3,0 (p. ej. 5 líneas por el centro del corazón).",
                    (stat, uses) -> List.of(new Part(1, 15 * 0.2, 0, CERTAIN), new Part(10, 15 * 0.01, 0, CERTAIN), new Part(1, 15 * 0.7, 0, CERTAIN))),
            new Spec("defensive_recovery", "defensive_recovery", true, false, "DEFENSIVE RECOVERY (un parry)", "miserable", 3, "10 s", List.of("skill_certain"),
                    "1 contraataque por cada golpe desviado, durante 10 s", "1,5·G por parry",
                    "No ataca durante 10 s; el contraataque deja JUICE LEAK 20 s y no puede fallar. En su otro modo cura un 10 % del HEART máximo por segundo a cambio de un 10 % del JUICE máximo.",
                    (stat, uses) -> List.of(new Part(1, 1.5, 0, CERTAIN))),
            new Spec("stabbing_stance_one", "stabbing_stance", true, false, "STABBING STANCE (una puñalada)", "miserable", 6, "20 s", List.of("player_attack"),
                    "cada golpe, cargado del todo (carga el doble de lenta)", "(G × 1,5) × 1,5 + 2: siempre crítica",
                    "×2 en vez de ×1,5 si el objetivo ya no tiene JUICE. Cada puñalada: JUICE LEAK +20 s (máx. 45 s); inutiliza un escudo 3 s.",
                    (stat, uses) -> List.of(new Part(1, stanceHard(uses), 0, STAB))),
            new Spec("stabbing_stance", "stabbing_stance", false, true, "STABBING STANCE (sus 20 s enteros)", "miserable", 6, "20 s", List.of("player_attack"),
                    "una puñalada cada vez que se carga, 20 s", "((G × 1,5) × 1,5 + 2) × n.º de puñaladas",
                    "Golpeando en cuanto se carga cada vez, con el objetivo siempre a tiro.",
                    (stat, uses) -> List.of(new Part(hitsEach(uses, 11), stanceHard(uses), 0, STAB))),
            new Spec("memento_mori", "memento_mori", false, false, "MEMENTO MORI", "miserable", 10, "hasta 20 s sentado + 4 s", List.of("skill_memento"),
                    "corte (8 %) + 5 puñaladas rápidas (8 % c/u) + puñalada final (52 %)", "10 × (1,5·G + 2): diez golpes críticos",
                    "Sentado hasta 20 s tecleando 3 frases (recibe la mitad de daño); luego tiene 60 s para dar el golpe que lo activa. No puede fallar. Deja JUICE EXHAUSTION 60 s.",
                    (stat, uses) -> List.of(new Part(6, 15 * 0.08, 20 * 0.08, COUNTED), new Part(1, 15 * 0.52, 20 * 0.52, COUNTED))));

    static final Map<String, String> EMOTION = Map.of("neutral", "NEUTRAL", "manic", "MANIC", "furious", "FURIOUS", "miserable", "MISERABLE");
    static final Map<String, Color> COLOUR = Map.of("neutral", new Color(0xE8E8E8), "manic", new Color(0xFFD42E), "furious", new Color(0xF23D30), "miserable", new Color(0x5578F2));

    static String n(double value) {
        return Double.isNaN(value) ? "—" : String.format(Locale.ROOT, Math.abs(value) >= 100 ? "%.0f" : "%.1f", value).replace('.', ',');
    }

    static String n2(double value) {
        return String.format(Locale.ROOT, "%.2f", value).replace('.', ',');
    }

    /** A row as it came out: what its rule asks, what that comes to with HIT and LUCK, what was asked and taken in the test (its mean, its least, its most), of how many. */
    record Row(Spec spec, double base, double mean, double said, double measured, double least, double most, int count, String sum) {
    }

    public static void main(String[] a) throws Exception {
        Map<String, Stat> stats = new LinkedHashMap<>();
        Map<String, List<Use>> uses = new LinkedHashMap<>();
        // (FINAL STRIKE against the other emotions' third follow-ups, level by level, as the test reckoned it: FRULE's lines.)
        Map<Integer, double[]> rule = new java.util.TreeMap<>();
        for (String line : Files.readAllLines(Path.of(a[0]), StandardCharsets.ISO_8859_1)) {
            int ruled = line.indexOf("[OMORITEST] FRULE;");
            if (ruled >= 0) {
                String[] p = line.substring(ruled + 18).trim().split(";");
                double[] numbers = new double[p.length - 1];
                for (int i = 1; i < p.length; i++) {
                    numbers[i - 1] = Double.parseDouble(p[i]);
                }
                rule.put(Integer.parseInt(p[0]), numbers);
                continue;
            }
            int at = line.indexOf("[OMORITEST] FSTAT;");
            if (at >= 0) {
                String[] p = line.substring(at + 18).split(";");
                stats.put(p[0], new Stat(p[0], Integer.parseInt(p[1]), Double.parseDouble(p[2]), Double.parseDouble(p[3]), Double.parseDouble(p[4]), Double.parseDouble(p[5]),
                        Double.parseDouble(p[6]), Double.parseDouble(p[7]), Integer.parseInt(p[8]), Integer.parseInt(p[9].trim())));
                continue;
            }
            at = line.indexOf("[OMORITEST] FDMG;");
            if (at < 0) {
                continue;
            }
            String[] p = line.substring(at + 17).split(";", -1);
            List<Hit> hits = new ArrayList<>();
            if (p.length > 17 && !p[17].isBlank()) {
                for (String one : p[17].trim().split("\\|")) {
                    String[] h = one.split(":");
                    if (h.length >= 6) {
                        hits.add(new Hit(h[0], Double.parseDouble(h[1]), Double.parseDouble(h[2]), Double.parseDouble(h[3]), Double.parseDouble(h[4]), h[5].trim()));
                    }
                }
            }
            uses.computeIfAbsent(p[0], key -> new ArrayList<>()).add(new Use(p[0], p[1], Integer.parseInt(p[2]), Double.parseDouble(p[4]), hits, p[15], p[16]));
        }
        if (stats.isEmpty()) {
            throw new IllegalStateException("no FSTAT line in " + a[0]);
        }
        List<Row> rows = new ArrayList<>();
        StringBuilder problems = new StringBuilder();
        for (Spec spec : SPECS) {
            Stat stat = stats.get(spec.emotion);
            List<Use> its = uses.getOrDefault(spec.from, List.of()).stream().filter(use -> !spec.whole || use.note.contains("whole=true")).toList();
            List<Part> parts = spec.parts.of(stat, its);
            double base = parts.stream().mapToDouble(part -> part.base(stat)).sum(), mean = parts.stream().mapToDouble(part -> part.mean(stat)).sum();
            // (STABBING STANCE: what its stance makes of its knife hit is its base.)
            java.util.function.ToDoubleFunction<Hit> asked = spec.from.equals("stabbing_stance") ? Hit::before : Hit::said;
            double[] said, took;
            if (spec.perHit) {
                said = its.stream().flatMap(use -> use.own(spec).stream()).mapToDouble(asked).toArray();
                took = its.stream().flatMap(use -> use.own(spec).stream()).mapToDouble(Hit::took).toArray();
            } else {
                said = its.stream().mapToDouble(use -> use.own(spec).stream().mapToDouble(asked).sum()).toArray();
                took = its.stream().mapToDouble(use -> use.own(spec).stream().mapToDouble(Hit::took).sum()).toArray();
            }
            StringBuilder sum = new StringBuilder();
            for (Part part : parts) {
                sum.append(sum.length() == 0 ? "" : " + ").append(part.count == 1 ? "" : n(part.count) + " × ").append(n2(part.perKnife * stat.knife + part.plus));
            }
            rows.add(new Row(spec, base, mean, java.util.Arrays.stream(said).average().orElse(Double.NaN), java.util.Arrays.stream(took).average().orElse(Double.NaN),
                    java.util.Arrays.stream(took).min().orElse(Double.NaN), java.util.Arrays.stream(took).max().orElse(Double.NaN), took.length, sum.toString()));
            if (!spec.perHit && !spec.whole) {
                for (Use use : its) {
                    if (!use.problem.equals("ok")) {
                        problems.append("- ").append(spec.name).append(", uso ").append(use.run + 1).append(": ").append(use.problem).append("\n");
                    }
                }
            }
        }

        StringBuilder out = new StringBuilder();
        int level = stats.values().iterator().next().level;
        out.append("# Daño de los follow-ups de OMORI: tabla comparativa\n\n");
        out.append("Generado por `tools/FollowUpDamage.java` a partir de la prueba `fdmg` del mod de pruebas (`src/testmod/java/com/omori/omoritest/FollowUpDamageTests.java`). ")
                .append("Para repetirla: `./gradlew runTestClient -Psections=fdmg` y después `java tools/FollowUpDamage.java <log> docs/FOLLOWUP_DAMAGE.md docs/followup_damage.png`.\n\n");
        out.append("![Daño de los follow-ups](followup_damage.png)\n\n");
        out.append("## Condiciones de la medición\n\n");
        out.append("- OMORI de **nivel ").append(level).append("**, con el **SHINY KNIFE** (mantenido nuevo) y **sin CHARM**.\n");
        out.append("- Emociones **al máximo**: NEUTRAL (no tiene niveles), **MANIC**, **FURIOUS** y **MISERABLE**.\n");
        out.append("- Objetivo: un husk **sin armadura** (DEF 0) y **sin emoción** (ni ventaja ni desventaja emocional), con 1000 de HEART, curado a cada tick.\n");
        out.append("- Contra **otro jugador**, FINAL STRIKE, FRENZY, TERMINATE y MEMENTO MORI valen otra cosa: [`BALANCE.md`](BALANCE.md), 3.\n");
        out.append("- Cada follow-up se usa varias veces. De cada golpe se apunta, con los eventos del propio juego: lo que la regla pide al juego (la **base**), ")
                .append("lo que queda tras las reglas de combate de OMORI (HIT, LUCK, variación) y el HEART que quita de verdad.\n\n");
        out.append("## Las reglas de un golpe\n\n");
        out.append("- **G** = un golpe de cuchillo = `(ataque del cuchillo + ATK / 10) × emoción` (ANGRY ×1,25 · ENRAGED ×1,5 · FURIOUS ×1,8). Es el atributo de daño de ataque de OMORI.\n");
        out.append("- Cada golpe de un jugador omori: `daño = base × ventaja emocional × (crítico ? 1,5 : 1) × variación + (crítico ? 2 : 0)`, con una variación al azar de **±20 %**.\n");
        out.append("- Acierta con probabilidad **HIT %** (los golpes «certeros» no pueden fallar) y es crítico con probabilidad **LUCK %**.\n");
        out.append("- Por eso la **media esperada** de un golpe es `HIT × (base × (1 + 0,5 × LUCK) + 2 × LUCK)`; la variación de ±20 % se compensa sola.\n");
        out.append("- Después se aplican la armadura del objetivo y lo que su emoción hace con el daño que recibe (aquí: nada, DEF 0 y sin emoción).\n\n");
        out.append("| Emoción | G (HEART) | ATK | LUCK (% de crítico) | HIT (% de acierto) | Ataques por segundo | Golpe normal: media | Golpes normales: HEART por segundo |\n")
                .append("|---|---|---|---|---|---|---|---|\n");
        for (Stat stat : stats.values()) {
            double plain = KNIFE.mean(stat.knife, stat), every = Math.ceil(20 / stat.speed - 1e-6);
            out.append("| ").append(EMOTION.getOrDefault(stat.emotion, stat.emotion)).append(" | ").append(n2(stat.knife)).append(" | ").append(n(stat.attack)).append(" | ")
                    .append(n(stat.luck)).append(" | ").append(n(stat.hit)).append(" | ").append(n2(stat.speed)).append(" | ").append(n(plain)).append(" | ")
                    .append(n(20 / every * plain)).append(" |\n");
        }
        out.append("\n## Fórmula de cada follow-up\n\n");
        out.append("| Emoción | Follow-up | ENERGY | Dura | Golpes | Fórmula de la base | ¿Puede fallar? | Críticos | Además |\n|---|---|---|---|---|---|---|---|---|\n");
        for (Row row : rows) {
            Spec spec = row.spec;
            List<Part> parts = spec.parts.of(stats.get(spec.emotion), List.of());
            Kind kind = parts.get(parts.size() - 1).kind;
            out.append("| ").append(EMOTION.get(spec.emotion)).append(" | **").append(spec.name).append("** | ").append(spec.energy).append(" | ").append(spec.time).append(" | ")
                    .append(spec.hits).append(" | `")
                    .append(spec.formula).append("` | ").append(parts.get(0).kind.misses ? "Sí (HIT)" : "No").append(" | ")
                    .append(kind.critical == 1 ? "Por LUCK" : kind.critical == 2 ? "Siempre" : spec.id.equals("memento_mori") ? "Ya contados en la base" : "Nunca (salvo el 1.º)")
                    .append(" | ").append(spec.also).append(" |\n");
        }
        out.append("\n## Cálculo y medición\n\n");
        out.append("- **Base**: la suma de lo que la fórmula pide al juego, sin azar.\n- **Pedido en la prueba**: lo que el juego recibió de verdad como base (media de los usos); ")
                .append("debe coincidir con la base calculada.\n- **Media esperada**: la base con HIT y críticos.\n- **Medido**: el HEART que quitó de verdad en la prueba (media; ")
                .append("entre paréntesis el menor y el mayor). Con pocos usos, el azar (±20 %, críticos, fallos) lo mueve bastante.\n\n");
        out.append("| Follow-up | Emoción | Cálculo de la base | Base | Pedido en la prueba | Media esperada | Medido (mín–máx) | Muestras | ENERGY | Esperado por ENERGY |\n")
                .append("|---|---|---|---|---|---|---|---|---|---|\n");
        for (Row row : rows) {
            Spec spec = row.spec;
            out.append("| **").append(spec.name).append("** | ").append(EMOTION.get(spec.emotion)).append(" | ").append(row.sum).append(" | ").append(n(row.base)).append(" | ")
                    .append(n(row.said)).append(" | ").append(n(row.mean)).append(" | ")
                    .append(row.count == 0 ? "—" : n(row.measured) + " (" + n(row.least) + "–" + n(row.most) + ")").append(" | ").append(row.count)
                    .append(spec.perHit ? " golpes" : " usos").append(" | ").append(spec.energy).append(" | ").append(n(row.mean / spec.energy)).append(" |\n");
        }
        out.append("\nComprobación de las fórmulas en la prueba: ").append(problems.length() == 0
                ? "**en todos los usos, cada golpe pedido al juego fue exactamente el de su fórmula** (la prueba lo comprueba golpe a golpe y falla si no).\n"
                : "hubo diferencias:\n" + problems);
        out.append("\n## Ranking\n\n| # | Por daño total esperado | HEART | × golpe normal | = segundos de golpes normales | | Por daño esperado por punto de ENERGY | HEART / ENERGY |\n")
                .append("|---|---|---|---|---|---|---|---|\n");
        List<Row> byTotal = rows.stream().sorted(Comparator.comparingDouble((Row row) -> -row.mean)).toList();
        List<Row> byEnergy = rows.stream().sorted(Comparator.comparingDouble((Row row) -> -row.mean / row.spec.energy)).toList();
        for (int i = 0; i < rows.size(); i++) {
            Row total = byTotal.get(i), energy = byEnergy.get(i);
            Stat stat = stats.get(total.spec.emotion);
            double plain = KNIFE.mean(stat.knife, stat), second = 20 / Math.ceil(20 / stat.speed - 1e-6) * plain;
            out.append("| ").append(i + 1).append(" | ").append(total.spec.name).append(" · ").append(EMOTION.get(total.spec.emotion)).append(" | ").append(n(total.mean)).append(" | ")
                    .append(n(total.mean / plain)).append(" | ").append(n(total.mean / second)).append(" s | | ").append(energy.spec.name).append(" · ")
                    .append(EMOTION.get(energy.spec.emotion)).append(" | ").append(n(energy.mean / energy.spec.energy)).append(" |\n");
        }
        out.append("\n- «× golpe normal»: cuántos golpes normales de cuchillo de esa misma emoción (con sus fallos y críticos) vale.\n")
                .append("- «= segundos de golpes normales»: cuánto tiempo golpeando normal, en cuanto se recarga el cuchillo, hace falta para igualarlo con esa emoción ")
                .append("(compáralo con lo que dura el follow-up, en la tabla de fórmulas).\n");
        if (!rule.isEmpty()) {
            out.append("\n## FINAL STRIKE frente a los otros terceros follow-ups\n\n");
            out.append("La regla pedida: FINAL STRIKE (con todos los cortes a tiempo) debe valer **al menos un 70 %** de la media de los terceros follow-ups de las otras ")
                    .append("emociones (FRENZY con todas las teclas, TERMINATE y MEMENTO MORI), cada uno con su emoción al máximo. El wrath de TERMINATE no tiene un valor único: ")
                    .append("se cuentan sus dos filas de la tabla (×1,0 y ×3,0; entre las dos, como un ×2,0). Por eso los cortes de FINAL STRIKE valen **×")
                    .append(n2(STRIKE_TIMES)).append("** los de la skill (antes ×1,5). Media esperada, con el SHINY KNIFE y sin CHARM:\n\n");
            out.append("| Nivel | G | FINAL STRIKE | FRENZY | TERMINATE ×1 | TERMINATE ×3 | MEMENTO MORI | Media de los otros | FINAL STRIKE / media |\n|---|---|---|---|---|---|---|---|---|\n");
            for (Map.Entry<Integer, double[]> one : rule.entrySet()) {
                double[] v = one.getValue();
                out.append("| ").append(one.getKey()).append(" | ").append(n2(v[0])).append(" | **").append(n(v[1])).append("** | ").append(n(v[2])).append(" | ").append(n(v[3]))
                        .append(" | ").append(n(v[4])).append(" | ").append(n(v[5])).append(" | ").append(n(v[6])).append(" | **").append(n(v[7] * 100)).append(" %** |\n");
            }
            out.append("\nEl nivel 1 es el caso más justo: lo que no depende de G (los 2 de HEART de cada crítico, que FRENZY reparte entre muchos cortes) pesa más cuanto más flojo es OMORI.\n");
        }
        out.append("\n## Lo que no es daño directo\n\n");
        java.util.Set<String> told = new java.util.LinkedHashSet<>();
        for (List<Use> its : uses.values()) {
            for (Use use : its) {
                StringBuilder all = out;
                out = new StringBuilder();
                if (use.note.startsWith("bled=")) {
                    String[] p = use.note.replace("bled=", "").replace("of=", "").split(",");
                    double bled = Double.parseDouble(p[0]), of = Double.parseDouble(p[1]);
                    out.append("- **BLEEDING de LACERATION** (medido): en sus 30 s el husk perdió **").append(n(bled)).append(" de ").append(n(of)).append(" de HEART** (")
                            .append(n(100 * bled / of)).append(" %). Por la regla: 15 veces un ").append(n(BLEEDS * 100)).append(" % de lo que le queda = 1 − ")
                            .append(n2(1 - BLEEDS)).append("^15 = ").append(n(100 * (1 - Math.pow(1 - BLEEDS, 15)))).append(" %. Es un porcentaje: ")
                            .append("contra objetivos con mucho HEART vale mucho más que cualquier golpe (aunque nunca mata por sí solo).\n");
                } else if (use.note.startsWith("healed=")) {
                    Map<String, String> v = new LinkedHashMap<>();
                    for (String one : use.note.split(",")) {
                        v.put(one.substring(0, one.indexOf('=')), one.substring(one.indexOf('=') + 1));
                    }
                    out.append("- **DEFENSIVE RECOVERY, modo curación** (medido): en 5 s curó **").append(v.get("healed").replace('.', ',')).append(" de ")
                            .append(v.get("of").replace('.', ',')).append(" de HEART** gastando ").append(v.get("juice")).append(" de ").append(v.get("ofjuice"))
                            .append(" de JUICE (un 10 % del HEART máximo por segundo, por un 10 % del JUICE máximo).\n");
                }
                // (The same thing measured twice, to the same: said once.)
                String said = out.toString();
                out = all;
                if (told.add(said)) {
                    out.append(said);
                }
            }
        }
        out.append("- **VULNERABLE** (CRIPPLING STAB, 60 s): el siguiente golpe que reciba el objetivo hace ×1,5; una skill o follow-up de varios golpes cuenta entera como un solo golpe ")
                .append("(p. ej. un TERMINATE entero ×1,5).\n");
        out.append("- **TERMINATE** deja además BLEEDING 10 s × wrath; **STABBING STANCE** y el parry dejan JUICE LEAK; **MEMENTO MORI** deja JUICE EXHAUSTION 60 s.\n");
        out.append("- **El golpe que activa** ATTACK AGAIN, FINAL STRIKE, CRIPPLING STAB, TERMINATE y MEMENTO MORI es un golpe normal de cuchillo aparte, que no está sumado en las tablas ")
                .append("(su media está en la primera tabla, «Golpe normal»).\n");
        out.append("- Los **críticos suman 2 de HEART fijos** cada uno: a los follow-ups de muchos golpes pequeños (FRENZY, FINAL STRIKE) les cunden mucho más que a los de un solo golpe grande, ")
                .append("sobre todo con la LUCK de MANIC.\n");
        out.append("\n## Detalle de cada uso en la prueba\n\n| Follow-up (prueba) | Uso | Golpes propios | Fallos (MISS) | Críticos | Base pedida | HEART quitado | Nota |\n|---|---|---|---|---|---|---|---|\n");
        for (Spec spec : SPECS) {
            if (spec.perHit && SPECS.stream().anyMatch(other -> other != spec && other.from.equals(spec.from) && !other.perHit) || spec.whole) {
                continue;
            }
            for (Use use : uses.getOrDefault(spec.from, List.of())) {
                List<Hit> own = use.own(spec);
                out.append("| ").append(spec.from.toUpperCase(Locale.ROOT).replace('_', ' ')).append(" | ").append(use.run + 1).append(" | ").append(own.size()).append(" | ")
                        .append(own.stream().filter(hit -> hit.flag.equals("M")).count()).append(" | ").append(own.stream().filter(hit -> hit.flag.equals("C")).count()).append(" | ")
                        .append(n(own.stream().mapToDouble(spec.from.equals("stabbing_stance") ? Hit::before : Hit::said).sum())).append(" | ")
                        .append(n(own.stream().mapToDouble(Hit::took).sum())).append(" | ").append(use.note.equals("-") ? "" : use.note.replace(",", ", ")).append(" |\n");
            }
        }
        Files.writeString(Path.of(a[1]), out.toString(), StandardCharsets.UTF_8);
        System.out.println("wrote " + a[1] + " (" + uses.values().stream().mapToInt(List::size).sum() + " uses)" + (problems.length() == 0 ? "" : "\n" + problems));
        if (a.length > 2) {
            chart(new File(a[2]), rows, level);
        }
    }

    /** A chart of it: each row's mean by its rule (a bar, its emotion's colour) and as measured (a mark), and the same for each point of ENERGY. */
    static void chart(File file, List<Row> rows, int level) throws Exception {
        int rowH = 34, left = 470, barW = 500, gap = 120, top = 86, width = left + barW + gap + barW + 70, height = top + rows.size() * rowH + 44;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0x1C1F27));
        g.fillRect(0, 0, width, height);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 23));
        g.drawString("Daño de los follow-ups de OMORI (nivel " + level + ", SHINY KNIFE, objetivo sin armadura, emociones al máximo)", 20, 34);
        g.setFont(new Font("SansSerif", Font.BOLD, 16));
        g.drawString("HEART por uso (barra: media esperada; raya blanca: medido en la prueba)", left, 70);
        g.drawString("Media esperada por punto de ENERGY", left + barW + gap, 70);
        double most = rows.stream().mapToDouble(row -> Math.max(row.mean, Double.isNaN(row.measured) ? 0 : row.measured)).max().orElse(1);
        double mostEach = rows.stream().mapToDouble(row -> row.mean / row.spec.energy).max().orElse(1);
        Font label = new Font("SansSerif", Font.PLAIN, 15), number = new Font("SansSerif", Font.BOLD, 15);
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            Spec spec = row.spec;
            int y = top + i * rowH;
            g.setFont(label);
            g.setColor(new Color(0xD8DCE6));
            String name = spec.name + "  [" + spec.energy + "]";
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(name, left - 12 - metrics.stringWidth(name), y + 21);
            g.setColor(COLOUR.get(spec.emotion));
            int w = (int) Math.round(row.mean / most * barW), seen = Double.isNaN(row.measured) ? 0 : (int) Math.round(row.measured / most * barW);
            g.fillRect(left, y + 5, Math.max(2, w), rowH - 12);
            if (!Double.isNaN(row.measured)) {
                g.setColor(new Color(0x1C1F27));
                g.fillRect(left + seen - 3, y, 6, rowH - 2);
                g.setColor(Color.WHITE);
                g.fillRect(left + seen - 1, y + 1, 3, rowH - 4);
            }
            g.setFont(number);
            g.setColor(Color.WHITE);
            g.drawString(n(row.mean), left + Math.max(w, seen) + 8, y + 21);
            g.setColor(COLOUR.get(spec.emotion));
            int each = (int) Math.round(row.mean / spec.energy / mostEach * barW);
            g.fillRect(left + barW + gap, y + 5, Math.max(2, each), rowH - 12);
            g.setColor(Color.WHITE);
            g.drawString(n(row.mean / spec.energy), left + barW + gap + each + 8, y + 21);
        }
        g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.setColor(new Color(0xA0A6B4));
        g.drawString("Entre corchetes: la ENERGY que cuesta. Blanco: NEUTRAL · amarillo: MANIC · rojo: FURIOUS · azul: MISERABLE.", 20, height - 16);
        g.dispose();
        ImageIO.write(image, "png", file);
        System.out.println("wrote " + file);
    }
}
