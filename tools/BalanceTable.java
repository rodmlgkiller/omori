import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The tables of docs/BALANCE.md, out of what the test mod's sections "balance" and "even" write in the game's log
 * (src/testmod/.../BalanceTests.java, EvenTests.java):
 * <pre>java tools/BalanceTable.java src/main/resources/assets/omori/lang/es_es.json latest.log [another.log...]</pre>
 * BALANCE: what is recommended for each loadout; DUELS: duels really fought in the game with it; FOE: how hard each of the
 * mod's enemies is for OMORIs of some levels (so many hits to beat it / so many of its hits it stands). To the console.
 */
public class BalanceTable {

    private static final int[] BY = {-10, -5, 0, 5, 10};

    public static void main(String[] args) throws Exception {
        Map<String, String> words = new HashMap<>();
        Matcher word = Pattern.compile("\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(Files.readString(Path.of(args[0]), StandardCharsets.UTF_8));
        while (word.find()) {
            words.put(word.group(1), word.group(2));
        }
        Map<String, String[]> balance = new LinkedHashMap<>(), duels = new LinkedHashMap<>(), foes = new LinkedHashMap<>();
        for (int i = 1; i < args.length; i++) {
            for (String line : Files.readAllLines(Path.of(args[i]), StandardCharsets.ISO_8859_1)) {
                int at = line.indexOf("[OMORITEST] ");
                String[] cells = at < 0 ? new String[0] : line.substring(at + 12).split(";");
                if (cells.length < 4) {
                    continue;
                }
                switch (cells[0]) {
                    case "BALANCE" -> balance.put(cells[1], cells);
                    case "DUELS" -> duels.put(cells[1], cells);
                    case "FOE" -> foes.put(cells[1] + ";" + cells[2], cells);
                    default -> {
                    }
                }
            }
        }
        System.out.println("| Jugador | HEART | DEFENSE | Un golpe (RED KNIFE) | Lo mínimo de un golpe | Dura | Gana OMORI |\n|---|---|---|---|---|---|---|");
        for (String[] c : balance.values()) {
            System.out.printf("| %s | %s | %s | %s | %s | %s s | %s %% |%n", gear(c[1]), c[2], c[3], point(c[4]), point(c[5]), point(c[6]), point(c[7]));
        }
        System.out.println("\n| Duelo | Peleas | Gana OMORI (de verdad / calculado) | Dura (de verdad / calculado) |\n|---|---|---|---|");
        for (String[] c : duels.values()) {
            System.out.printf("| %s | %s | %s %% / %s %% | %s s / %s s |%n", gear(c[1]), c[2], point(c[3]), point(c[4]), point(c[5]), point(c[6]));
        }
        StringBuilder head = new StringBuilder("\n| Enemigo | Nivel | HEART |"), under = new StringBuilder("\n|---|---|---|");
        for (int by : BY) {
            head.append(by == 0 ? " su mismo nivel |" : String.format(" %+d |", by));
            under.append("---|");
        }
        System.out.println(head.append(under));
        List<String[]> rows = new ArrayList<>(foes.values());
        rows.sort((a, b) -> Integer.compare(Integer.parseInt(a[2]), Integer.parseInt(b[2])));
        // (KING CRAWLER and its body are one: what would be told twice, once.)
        java.util.Set<String> told = new java.util.HashSet<>();
        for (String[] c : rows) {
            int level = Integer.parseInt(c[2]);
            Map<Integer, String> at = new HashMap<>();
            for (int i = 4; i < c.length; i++) {
                String[] one = c[i].split("[:/]");
                at.put(Integer.parseInt(one[0]) - level, hits(one[1]) + " / " + hits(one[2]));
            }
            StringBuilder row = new StringBuilder(String.format("| %s | %d | %s |", words.getOrDefault("entity.omori." + c[1], c[1]), level, c[3]));
            for (int by : BY) {
                row.append(' ').append(at.getOrDefault(by, "—")).append(" |");
            }
            if (told.add(row.toString())) {
                System.out.println(row);
            }
        }
    }

    /** So many whole hits: the last one counts as much as it is needed. */
    private static String hits(String told) {
        double hits = Double.parseDouble(told);
        return hits > 999 ? "∞" : String.valueOf((int) Math.ceil(hits - 1e-9));
    }

    private static String point(String number) {
        return number.replace('.', ',');
    }

    /** A loadout in Spanish ("minecraft:iron_sword (Sharpness 2), minecraft:iron_helmet..." as balance/Loadout#words says it, or a duel's name). */
    private static String gear(String words) {
        List<String> said = new ArrayList<>(), pieces = new ArrayList<>();
        for (String part : words.replace("minecraft:", "").split(", ")) {
            String thing = part.replaceAll(" \\(.*", ""), enchanted = part.contains("(") ? " " + part.substring(part.indexOf('(')) : "";
            int cut = thing.lastIndexOf('_');
            String what = THINGS.get(thing.substring(cut + 1)), of = cut < 0 ? null : OF.get(thing.substring(0, cut));
            if (what == null || of == null) {
                said.add(SAID.getOrDefault(part, part));
            } else if (PIECES.contains(what)) {
                pieces.add(of + enchanted);
            } else {
                said.add(what + " de " + of + enchanted);
            }
        }
        // (A whole armor of the same: once.)
        if (pieces.size() == PIECES.size() && pieces.stream().distinct().count() == 1) {
            said.add("armadura de " + pieces.getFirst());
        } else {
            pieces.forEach(piece -> said.add("pieza de " + piece));
        }
        return String.join(", ", said).replace("Sharpness", "Filo").replace("Protection", "Protección");
    }

    private static final List<String> PIECES = List.of("casco", "peto", "grebas", "botas");
    private static final Map<String, String> THINGS = Map.of("sword", "espada", "axe", "hacha", "helmet", "casco", "chestplate", "peto", "leggings", "grebas", "boots", "botas");
    private static final Map<String, String> OF = Map.of("wooden", "madera", "stone", "piedra", "leather", "cuero", "chainmail", "malla", "iron", "hierro",
            "golden", "oro", "diamond", "diamante", "netherite", "netherita");
    private static final Map<String, String> SAID = new HashMap<>(Map.of("no weapon", "sin arma", "no armor", "sin armadura", "netherite", "netherita", "iron", "hierro", "diamond", "diamante",
            "a netherite axe", "hacha y armadura de netherita", "its basic hits alone", "solo golpes normales", "OMORI as it comes", "contra OMORI tal como viene"));

    /** Duels with other mods' gear (OtherGearTests). */
    static {
        SAID.putAll(Map.of("another mod's carver and steel", "cuchillo y armadura de un mod inventado", "a gun and more health", "pistola que quita 14, dos veces por segundo, y 60 de vida", "by hand", "a mano",
                "a hammer that hits for 40", "martillo que quita 40", "whole armor of 60", "armadura de 60 y 100 de vida, a mano",
                "the steel sword of Create Ironworks' and the reinforced diving suit of Hybrid Aquatic's", "espada de acero de Create: Ironworks y traje de buzo reforzado de Hybrid Aquatic",
                "the netherite knife of Farmer's Delight's and the heavy armor of Immersive Armors'", "cuchillo de netherita de Farmer's Delight y armadura pesada de Immersive Armors"));
    }
}
