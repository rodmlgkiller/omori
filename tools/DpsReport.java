import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * DpsReport.java LOG OUT.png: the "dps" test section's lines ("[OMORITEST] DPS;..." and "TAKEN;...") as tables
 * (Markdown, on the standard output) and as a chart (one panel a level: each emotion's HEART a second, of NEUTRAL's).
 */
public class DpsReport {

    record Run(String mode, int level, String emotion, String charm, long ticks, long asked, long missed, long landed, long critical, double heart,
               double damage, double speed, double hit, double luck, double charge, double measured, double model) {
        double seconds() {
            return ticks / 20.0;
        }

        String key() {
            return emotion + (charm.equals("none") ? "" : "+" + charm);
        }
    }

    record Taken(int level, String emotion, int hits, double heart, double juice, double armor) {
    }

    static final String[] ORDER = {"neutral", "happy", "happy+binoculars", "ecstatic", "ecstatic+binoculars", "manic", "manic+binoculars", "manic+gladiolus_hairband", "angry", "enraged",
            "furious", "furious+gladiolus_hairband", "sad", "depressed", "miserable"};

    public static void main(String[] a) throws Exception {
        List<Run> runs = new ArrayList<>();
        List<Taken> taken = new ArrayList<>();
        for (String line : Files.readAllLines(Path.of(a[0]), StandardCharsets.ISO_8859_1)) {
            int at = line.indexOf("[OMORITEST] DPS;");
            if (at >= 0) {
                String[] p = line.substring(at + 16).trim().split(";");
                runs.add(new Run(p[0], Integer.parseInt(p[1]), p[2], p[3], Long.parseLong(p[4]), Long.parseLong(p[5]), Long.parseLong(p[6]), Long.parseLong(p[7]),
                        Long.parseLong(p[8]), d(p[9]), d(p[10]), d(p[11]), d(p[12]), d(p[13]), d(p[14]), d(p[15]), d(p[16])));
            }
            at = line.indexOf("[OMORITEST] TAKEN;");
            if (at >= 0) {
                String[] p = line.substring(at + 18).trim().split(";");
                taken.add(new Taken(Integer.parseInt(p[0]), p[1], Integer.parseInt(p[2]), d(p[3]), d(p[4]), d(p[5])));
            }
        }
        // The clicked runs beside the server's own of the same level, emotion and charm.
        System.out.println("### Clic real (20 ticks/s) frente a golpes del servidor");
        System.out.println("| Caso | Modo | Ticks | Golpes/s | Fallos | Críticos | Carga media | Vida/s medida | Vida/s por las reglas |");
        System.out.println("|---|---|---|---|---|---|---|---|---|");
        for (Run click : runs) {
            if (!click.mode.equals("click")) {
                continue;
            }
            row(click);
            for (Run server : runs) {
                if (server.mode.equals("server") && server.level == click.level && server.key().equals(click.key())) {
                    row(server);
                }
            }
        }
        Map<Integer, Map<String, Run>> byLevel = new LinkedHashMap<>();
        for (Run run : runs) {
            if (run.mode.equals("server")) {
                byLevel.computeIfAbsent(run.level, level -> new LinkedHashMap<>()).put(run.key(), run);
            }
        }
        for (Map.Entry<Integer, Map<String, Run>> level : byLevel.entrySet()) {
            Run neutral = level.getValue().get("neutral");
            System.out.println();
            System.out.println("### Nivel " + level.getKey());
            System.out.println("| Emoción | Daño de ataque | Golpes/s | Fallos | Críticos | Vida por golpe acertado | Vida/s (DPS) | x NEUTRAL | DPS por las reglas |");
            System.out.println("|---|---|---|---|---|---|---|---|---|");
            for (String key : ORDER) {
                Run run = level.getValue().get(key);
                if (run == null) {
                    continue;
                }
                System.out.printf(Locale.ROOT, "| %s | %.2f | %.2f | %.1f %% | %.1f %% | %.2f | **%.1f** | **x%.2f** | %.1f |%n", name(key), run.damage,
                        run.asked / run.seconds(), 100.0 * run.missed / Math.max(1, run.asked), 100.0 * run.critical / Math.max(1, run.landed),
                        run.heart / Math.max(1, run.landed), run.measured, neutral == null ? 0 : run.measured / neutral.measured, run.model);
            }
        }
        System.out.println();
        System.out.println("### DPS de cada emoción respecto a NEUTRAL, por nivel (medido)");
        StringBuilder head = new StringBuilder("| Emoción |"), rule = new StringBuilder("|---|");
        for (int level : byLevel.keySet()) {
            head.append(" Nivel ").append(level).append(" |");
            rule.append("---|");
        }
        System.out.println(head);
        System.out.println(rule);
        for (String key : ORDER) {
            StringBuilder line = new StringBuilder("| " + name(key) + " |");
            for (Map<String, Run> level : byLevel.values()) {
                Run run = level.get(key), neutral = level.get("neutral");
                line.append(run == null || neutral == null ? " - |" : String.format(Locale.ROOT, " x%.2f |", run.measured / neutral.measured));
            }
            System.out.println(line);
        }
        if (!taken.isEmpty()) {
            Taken neutral = taken.stream().filter(t -> t.emotion.equals("neutral")).findFirst().orElse(taken.get(0));
            System.out.println();
            System.out.println("### Lo que recibe OMORI de un mismo golpe (nivel " + neutral.level + ", 40 de daño de un husk, " + neutral.hits + " golpes por emoción)");
            System.out.println("| Emoción | Vida perdida por golpe | x NEUTRAL | JUICE gastado por golpe |");
            System.out.println("|---|---|---|---|");
            for (Taken t : taken) {
                System.out.printf(Locale.ROOT, "| %s | %.2f | x%.2f | %.2f |%n", name(t.emotion), t.heart, t.heart / neutral.heart, t.juice);
            }
        }
        if (a.length > 1 && !byLevel.isEmpty()) {
            chart(byLevel, new File(a[1]));
        }
    }

    static void row(Run run) {
        System.out.printf(Locale.ROOT, "| nivel %d %s | %s | %d | %.3f | %.1f %% | %.1f %% | %.3f | %.2f | %.2f |%n", run.level, name(run.key()),
                run.mode.equals("click") ? "clic real" : "servidor", run.ticks, run.asked / run.seconds(), 100.0 * run.missed / Math.max(1, run.asked),
                100.0 * run.critical / Math.max(1, run.landed), run.charge, run.measured, run.model);
    }

    static double d(String text) {
        return Double.parseDouble(text);
    }

    static String name(String key) {
        return key.toUpperCase(Locale.ROOT).replace("+", " + ");
    }

    // ---------------------------------------------------------------- the chart

    static final Color SURFACE = new Color(0xFCFCFB), INK = new Color(0x0B0B0B), SECOND = new Color(0x52514E), MUTED = new Color(0x898781),
            GRID = new Color(0xE1E0D9), AXIS = new Color(0xC3C2B7), BAR = new Color(0x2A78D6), BAR_LIGHT = new Color(0x86B6EF);
    static final String SANS = "Segoe UI";

    /** One panel a level: a bar an emotion (two for the ones that MISS: without and with BINOCULARS), its HEART a second of NEUTRAL's. */
    static void chart(Map<Integer, Map<String, Run>> byLevel, File out) throws Exception {
        String[] emotions = {"neutral", "happy", "ecstatic", "manic", "angry", "enraged", "furious", "sad", "depressed", "miserable"};
        int panels = byLevel.size(), scale = 2;
        int labelW = 112, plotW = 300, tipW = 62, panelW = labelW + plotW + tipW, gap = 26, left = 28, top = 132, band = 36, bar = 12;
        // (No narrower than its title and its notes are long.)
        int w = Math.max(1180, left * 2 + panels * panelW + (panels - 1) * gap), h = top + emotions.length * band + 3 * 14 + 78;
        BufferedImage image = new BufferedImage(w * scale, h * scale, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.scale(scale, scale);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setColor(SURFACE);
        g.fillRect(0, 0, w, h);
        g.setColor(INK);
        g.setFont(new Font(SANS, Font.BOLD, 21));
        g.drawString("Daño por segundo de los ataques normales de OMORI según su emoción", left, 40);
        g.setColor(SECOND);
        g.setFont(new Font(SANS, Font.PLAIN, 14));
        g.drawString("SHINY KNIFE, golpeando en cuanto se recarga el ataque. Medido en el juego; cada barra es el DPS dividido entre el de NEUTRAL de ese nivel.", left, 64);
        // The legend: two states of the same emotion, one hue in two steps.
        int lx = left, ly = 88;
        g.setColor(BAR);
        g.fillRect(lx, ly - 10, 14, 10);
        g.setColor(SECOND);
        g.drawString("sin CHARM", lx + 20, ly);
        lx += 20 + g.getFontMetrics().stringWidth("sin CHARM") + 22;
        g.setColor(BAR_LIGHT);
        g.fillRect(lx, ly - 10, 14, 10);
        g.setColor(SECOND);
        g.drawString("con BINOCULARS", lx + 20, ly);
        double most = 0;
        for (Map<String, Run> level : byLevel.values()) {
            Run neutral = level.get("neutral");
            for (Run run : level.values()) {
                // (Of what is drawn: its emotions, bare and with BINOCULARS.)
                if (run.charm().equals("none") || run.charm().equals("binoculars")) {
                    most = Math.max(most, run.measured / neutral.measured);
                }
            }
        }
        double axisMost = Math.ceil(most * 2) / 2.0;
        int p = 0;
        for (Map.Entry<Integer, Map<String, Run>> level : byLevel.entrySet()) {
            int x0 = left + p * (panelW + gap) + labelW, y0 = top;
            Run neutral = level.getValue().get("neutral");
            g.setColor(INK);
            g.setFont(new Font(SANS, Font.BOLD, 15));
            g.drawString("Nivel " + level.getKey(), x0 - labelW, y0 - 14);
            g.setColor(MUTED);
            g.setFont(new Font(SANS, Font.PLAIN, 13));
            g.drawString(String.format(Locale.ROOT, "NEUTRAL: %.1f de vida por segundo", neutral.measured).replace('.', ','),
                    x0 - labelW + 64 + (level.getKey() > 9 ? 9 : 0), y0 - 14);
            int rows = 0, y = y0;
            int[] rowY = new int[emotions.length];
            for (int i = 0; i < emotions.length; i++) {
                // (A little air between the families.)
                if (i == 1 || i == 4 || i == 7) {
                    y += 14;
                }
                rowY[i] = y;
                y += band;
                rows++;
            }
            int bottom = y;
            // Gridlines and the axis' numbers: hairlines, a step off the surface; NEUTRAL's own (x1) a step darker.
            g.setFont(new Font(SANS, Font.PLAIN, 12));
            for (double tick = 0; tick <= axisMost + 1e-9; tick += 0.5) {
                int x = x0 + (int) Math.round(tick / axisMost * plotW);
                boolean whole = Math.abs(tick - Math.rint(tick)) < 1e-9;
                if (!whole) {
                    continue;
                }
                g.setColor(tick == 1 ? AXIS : GRID);
                g.setStroke(new BasicStroke(1));
                g.drawLine(x, y0 - 2, x, bottom);
                g.setColor(MUTED);
                String text = "x" + (int) tick;
                g.drawString(text, x - g.getFontMetrics().stringWidth(text) / 2F, bottom + 16);
            }
            g.setColor(AXIS);
            g.drawLine(x0, y0 - 2, x0, bottom);
            for (int i = 0; i < emotions.length; i++) {
                Run run = level.getValue().get(emotions[i]), with = level.getValue().get(emotions[i] + "+binoculars");
                if (run == null) {
                    continue;
                }
                g.setColor(SECOND);
                g.setFont(new Font(SANS, Font.PLAIN, 13));
                String label = emotions[i].toUpperCase(Locale.ROOT);
                FontMetrics fm = g.getFontMetrics();
                int middle = rowY[i] + band / 2;
                g.drawString(label, x0 - 10 - fm.stringWidth(label), middle + 4.5F);
                int first = with == null ? middle - bar / 2 : middle - bar - 1;
                bar(g, x0, first, run.measured / neutral.measured / axisMost * plotW, bar, BAR, run.measured / neutral.measured);
                if (with != null) {
                    bar(g, x0, first + bar + 2, with.measured / neutral.measured / axisMost * plotW, bar, BAR_LIGHT, with.measured / neutral.measured);
                }
            }
            p++;
        }
        g.setColor(MUTED);
        g.setFont(new Font(SANS, Font.PLAIN, 12));
        g.drawString("x1 = el DPS de NEUTRAL en ese nivel. Objetivo sin armadura ni emoción; sin saltos (sin críticos de caída). Los datos de cada barra están en la tabla.",
                left, h - 22);
        g.dispose();
        ImageIO.write(image, "png", out);
    }

    /** A bar from its baseline: square there, its data end rounded (4 px); its value at its tip, in the text's ink. */
    static void bar(Graphics2D g, int x, int y, double length, int thick, Color colour, double value) {
        float len = (float) Math.max(2, length), r = Math.min(4, len / 2);
        Path2D.Float path = new Path2D.Float();
        path.moveTo(x, y);
        path.lineTo(x + len - r, y);
        path.quadTo(x + len, y, x + len, y + r);
        path.lineTo(x + len, y + thick - r);
        path.quadTo(x + len, y + thick, x + len - r, y + thick);
        path.lineTo(x, y + thick);
        path.closePath();
        g.setColor(colour);
        g.fill(path);
        g.setColor(SECOND);
        g.setFont(new Font(SANS, Font.PLAIN, 12));
        g.drawString(String.format(Locale.ROOT, "x%.2f", value).replace('.', ','), x + len + 6, y + thick - 1.5F);
    }
}
