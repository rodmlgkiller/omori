import com.omori.omorimod.client.AngryMotion;
import com.omori.omorimod.client.DefeatMotion;
import com.omori.omorimod.client.FollowUpMotion;
import com.omori.omorimod.client.HappyMotion;
import com.omori.omorimod.client.MementoMotion;
import com.omori.omorimod.client.SadMotion;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * OMORI's follow-ups' motions (client/FollowUpMotion) drawn outside the game, to work on them: the player's model as
 * boxes (its limbs in two halves, bending at elbow and knee as client/BentLimbs has them; its knife in its right hand as
 * the game holds it, cocked at its wrist as the motion says, its edge marked cyan), posed by a clip tick after tick as
 * client/FollowUpClient poses it, seen from its right side and from before it, each clip a sheet of frames; and, for the
 * clips that cut, how each cut is made with its knife as it lands ({@link #measure}: whether its edge goes first).
 * <p>
 * Compiled with the motions' own source (nothing of Minecraft's needed) and JOML:
 * javac -cp joml.jar -d OUT src/main/java/com/omori/omorimod/client/FollowUpMotion.java
 * src/main/java/com/omori/omorimod/client/HappyMotion.java src/main/java/com/omori/omorimod/client/AngryMotion.java
 * tools/FollowUpPreview.java;
 * java -cp OUT;joml.jar FollowUpPreview OUT_DIR [clip [first last step]]
 */
public class FollowUpPreview {

    static final int[] FINAL_STRIKE_CUTS = {2, 11, 21, 29, 37, 43, 50, 54, 59, 64, 67, 70, 75, 78};
    static final int CELL_W = 330, CELL_H = 300, PER_ROW = 6;
    static final float SCALE = 6.6F;
    /** The clip being drawn shakes between these ticks (FollowUpMotion.tremble), or null. */
    static float[] trembles;

    record Face(float[] xs, float[] ys, float depth, Color colour) {
    }

    /** A motion: its pose at a time (ticks), into {@code v}. */
    interface Motion {
        void sample(float t, float[] v);
    }

    /** Whether its knife is drawn in its hand. */
    static boolean armed = true;
    /** A defeated OMORI taken where it fell, by battle/OmoriDefeat's ticks (client/DefeatClient's own). */
    static final DefeatMotion.Taken TAKEN = DefeatMotion.taken(28, 44, 54, 6, 5.6F);

    /** What is drawn of FRENZY's drive: its first cuts, as its marks have them (followup/FrenzyChart's own count of them). */
    static final int FLURRY_CUTS = 30;

    static float[] flurryTimes() {
        float[] times = new float[72];
        float t = 0;
        for (int i = 1; i < times.length; i++) {
            t += 6.5F + (3F - 6.5F) * (float) Math.pow(Math.min(1, t / 300F), 0.9);
            times[i] = t;
        }
        return times;
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        out.mkdirs();
        String only = a.length > 1 ? a[1] : null;
        Object[][] clips = {
                {"attack_again", FollowUpMotion.attackAgain(3, 16, 30), new int[]{3, 16}, null},
                {"trip", FollowUpMotion.trip(8, 24), new int[]{8}, null},
                {"final_strike", FollowUpMotion.finalStrike(FINAL_STRIKE_CUTS, 78 + 16), FINAL_STRIKE_CUTS, null},
                // (Shoved over by TRIP: it comes down on tick 11; marked.)
                {"down", FollowUpMotion.down(50, 11), new int[]{11}, null},
                // (Held by a FINAL STRIKE done to it: thrown by its last cut, 78; down on its feet ten ticks on; marked.)
                {"held", FollowUpMotion.held(78, 10, 78 + 18), new int[]{78, 88}, FINAL_STRIKE_CUTS},
                // (The red sphere's pieces drawn into it: it bursts at 8.6, they come from 20.6 to 39.8; marked: those three.)
                {"absorb", FollowUpMotion.absorb(8.6F, 20.6F, 39.8F, 60), new int[]{9, 21, 40}, null},
                // A HAPPY OMORI's (client/HappyMotion): a stride's cycle of its run, with its arms going and flat out; SPRINT's
                // dash (its cut on tick 4); TRICKSHOT's throw (its knife gone on 5) and drop kick (landing on 7); FRENZY's
                // start, its stop, the eight cuts of its drive (through on 2), its last cut (on 7), and coming to nothing.
                {"run", HappyMotion.runClip(false), new int[0], null},
                {"run_flat", HappyMotion.runClip(true), new int[0], null},
                {"dash", HappyMotion.dash(4, 9), new int[]{4}, null},
                {"toss", HappyMotion.toss(5, 10), new int[]{5}, null},
                {"dropkick", HappyMotion.dropkick(7, 26), new int[]{7}, null},
                {"windup", HappyMotion.windup(12), new int[0], null},
                {"brake", HappyMotion.brake(14), new int[0], null},
                {"cut0", HappyMotion.cutClip(0), new int[]{2}, null},
                {"cut1", HappyMotion.cutClip(1), new int[]{2}, null},
                {"cut2", HappyMotion.cutClip(2), new int[]{2}, null},
                {"cut3", HappyMotion.cutClip(3), new int[]{2}, null},
                {"cut4", HappyMotion.cutClip(4), new int[]{2}, null},
                {"cut5", HappyMotion.cutClip(5), new int[]{2}, null},
                {"cut6", HappyMotion.cutClip(6), new int[]{2}, null},
                {"cut7", HappyMotion.cutClip(7), new int[]{2}, null},
                {"finish", HappyMotion.finish(7, 24), new int[]{7}, null},
                {"fail", HappyMotion.fail(40), new int[0], null},
                // An ANGRY OMORI's (client/AngryMotion): CRIPPLING STAB's stab (in on 3); LACERATION's cut (on 10); what its
                // TERMINATE ends in (in on 9, its knife turned from 22, torn out on 38) for a target as tall as itself, a low
                // one and a high one; the player it is done to; and out from behind its arms.
                {"stab", AngryMotion.stab(3, 15), new int[]{3}, null},
                {"lacerate", AngryMotion.lacerate(10, 26), new int[]{10}, null},
                {"execute", AngryMotion.execute(9, 22, 10, 38, 72, 0), new int[]{9, 38}, null},
                {"execute_low", AngryMotion.execute(9, 22, 10, 38, 72, -1), new int[]{9, 38}, null},
                {"execute_high", AngryMotion.execute(9, 22, 10, 38, 72, 1), new int[]{9, 38}, null},
                {"executed", AngryMotion.executed(9, 22, 38, 41), new int[]{9, 38}, null},
                {"unguard", AngryMotion.unguard(12), new int[0], null},
                // A SAD OMORI's (client/SadMotion): a blow turned aside in its DEFENSIVE RECOVERY (its knife's answer on 2);
                // a stab of its STABBING STANCE (in on 2).
                {"sad_parry", SadMotion.parry(2, 9), new int[]{2}, null},
                {"sad_stab", SadMotion.stab(2.2F, 10), new int[]{2}, null},
                // A SAD OMORI's MEMENTO MORI (client/MementoMotion): up again from how it sat; what it ends in (its cut on 7, its
                // quick stabs from 21 every 4, its last on 55); the player it is done to (cut on 7, down on 13).
                {"memento_rise", MementoMotion.rise(24, true), new int[0], null},
                {"memento_exec", MementoMotion.execute(7, 21, 4, 5, 55, 81), new int[]{7, 21, 25, 29, 33, 37, 55}, null},
                {"memento_pinned", MementoMotion.pinned(7, 6, 55, 95), new int[]{7, 13, 55}, null}};
        for (Object[] c : clips) {
            String name = (String) c[0];
            if (only != null && !only.equals(name)) {
                continue;
            }
            trembles = name.equals("absorb") ? new float[]{20.6F, 39.8F} : null;
            FollowUpMotion.Clip clip = (FollowUpMotion.Clip) c[1];
            if (name.equals("attack_again") || name.equals("final_strike") || name.startsWith("cut") || name.equals("lacerate")) {
                measure(name, clip, (int[]) c[2]);
            }
            float first = a.length > 2 ? Float.parseFloat(a[2]) : 0, last = a.length > 3 ? Float.parseFloat(a[3]) : clip.length;
            float step = a.length > 4 ? Float.parseFloat(a[4]) : 1;
            for (float view : views()) {
                sheet(new File(out, name + viewName(view) + (a.length > 2 ? "_" + (int) first + "_" + (int) last : "") + ".png"),
                        clip::sample, (int[]) c[2], (int[]) c[3], first, last, step, view);
            }
            System.out.println(name + ": " + clip.length + " ticks");
        }
        if (only == null || only.equals("guard")) {
            // TERMINATE's charge: behind its arms, its wrath growing over these ticks (none at first, nearly all by the last).
            float first = a.length > 2 ? Float.parseFloat(a[2]) : 0, last = a.length > 3 ? Float.parseFloat(a[3]) : 46;
            float step = a.length > 4 ? Float.parseFloat(a[4]) : 2;
            Motion guard = (t, v) -> AngryMotion.guard(t, Math.min(1, t / 40F), v);
            for (float view : views()) {
                sheet(new File(out, "guard" + viewName(view) + (a.length > 2 ? "_" + (int) first + "_" + (int) last : "") + ".png"),
                        guard, new int[0], null, first, last, step, view);
            }
            System.out.println("guard");
        }
        // A SAD OMORI's ways of standing (client/SadMotion): its hand on its chest, its knife arm before its neck, its knife
        // held up to stab (drawn tighter over these ticks, as it charges).
        Object[][] holds = {{"sad_heal", (Motion) SadMotion::heal}, {"sad_guard", (Motion) SadMotion::guard},
                {"sad_raised", (Motion) (t, v) -> SadMotion.raised(t, Math.min(1, t / 24F), v)},
                // ...and sat down with its words (MEMENTO MORI: down onto the floor, then curled the tighter over these ticks).
                {"memento_huddle", (Motion) (t, v) -> MementoMotion.huddle(t, Math.min(1, t / 40F), v)},
                // ...up with all of them typed: stood, bowed; going about, dragging its feet (a stride every sixteen ticks); and
                // its hand swung from there as it hits (over six ticks).
                {"memento_stood", (Motion) (t, v) -> MementoMotion.trudge(0, 0, 1, t, v)},
                {"memento_trudge", (Motion) (t, v) -> MementoMotion.trudge(t * MementoMotion.STRIDE / 16F, 1, 1, t, v)},
                {"memento_swing", (Motion) (t, v) -> {
                    MementoMotion.trudge(0, 0, 1, t, v);
                    MementoMotion.swing(v, t / 6F, 0, false);
                }},
                // A defeated OMORI taken back to WHITE SPACE (client/DefeatMotion; battle/OmoriDefeat's own ticks): where it
                // fell, with its door (open at 28, the red hand out at 44, its hand in it at 54, flown in by 59.6) and with
                // none; and falling into the void, its door thirty ticks under it, and only eight.
                {"defeat_ground", (Motion) (t, v) -> TAKEN.sample(t, true, v)},
                {"defeat_alone", (Motion) (t, v) -> TAKEN.sample(t, false, v)},
                {"defeat_fall", (Motion) (t, v) -> DefeatMotion.fall(t, 30, v)},
                {"defeat_fall_near", (Motion) (t, v) -> DefeatMotion.fall(t, 8, v)}};
        for (Object[] hold : holds) {
            String name = (String) hold[0];
            // (Taken back to WHITE SPACE: its body alone is looked at here, drawn without its knife.)
            armed = !name.startsWith("defeat_");
            if (only == null || only.equals(name)) {
                float first = a.length > 2 ? Float.parseFloat(a[2]) : 0, last = a.length > 3 ? Float.parseFloat(a[3]) : 28;
                float step = a.length > 4 ? Float.parseFloat(a[4]) : 4;
                for (float view : views()) {
                    sheet(new File(out, name + viewName(view) + (a.length > 2 ? "_" + (int) first + "_" + (int) last : "") + ".png"),
                            (Motion) hold[1], new int[0], null, first, last, step, view);
                }
                System.out.println(name);
            }
        }
        if (only == null || only.equals("flurry")) {
            // FRENZY's drive itself: its run's legs under its cuts, as client/HappyClient has them (a stride every six ticks).
            float[] times = flurryTimes();
            HappyMotion.Flurry flurry = new HappyMotion.Flurry(times);
            int[] marks = new int[FLURRY_CUTS];
            StringBuilder said = new StringBuilder("flurry:");
            int[] used = new int[HappyMotion.KINDS];
            for (int i = 0; i < times.length; i++) {
                used[flurry.kind(i)]++;
                said.append(String.format(" %d%s", flurry.kind(i), flurry.spins(i) ? "*" : ""));
            }
            System.out.println(said);
            System.out.println("  each way's count: " + java.util.Arrays.toString(used));
            for (int i = 0; i < FLURRY_CUTS; i++) {
                marks[i] = Math.round(times[i]);
                float[] way = flurry.way(i);
                System.out.println(String.format("  cut %2d at %5.1f: kind %d%s, its knife goes %+.2f to its right, %+.2f up, %+.2f forward", i, times[i], flurry.kind(i),
                        flurry.spins(i) ? " (spun into)" : "", way[0], way[1], way[2]));
            }
            Motion drive = (t, v) -> {
                HappyMotion.run(t * 8 / 6F, 0.3F, v);
                flurry.upper(t, v);
            };
            float first = a.length > 2 ? Float.parseFloat(a[2]) : 0, last = a.length > 3 ? Float.parseFloat(a[3]) : times[FLURRY_CUTS - 1];
            float step = a.length > 4 ? Float.parseFloat(a[4]) : 1;
            for (float view : new float[]{90, 35, 180}) {
                sheet(new File(out, "flurry" + (view == 90 ? "_side" : view == 35 ? "_front" : "_behind") + (a.length > 2 ? "_" + (int) first + "_" + (int) last : "") + ".png"),
                        drive, marks, null, first, last, step, view);
            }
        }
    }

    /**
     * From where each sheet is drawn (degrees round to its right from before it): from its right side and from before it;
     * or as -Dviews=90,35,180,270 says (180: from behind it; 270: from its left); -Dabove=30 looks down on it by that much.
     */
    static float[] views() {
        String said = System.getProperty("views");
        if (said == null) {
            return new float[]{90, 35};
        }
        String[] each = said.split(",");
        float[] views = new float[each.length];
        for (int i = 0; i < each.length; i++) {
            views[i] = Float.parseFloat(each[i].trim());
        }
        return views;
    }

    static String viewName(float view) {
        return view == 90 ? "_side" : view == 35 ? "_front" : view == 180 ? "_behind" : "_v" + Math.round(view);
    }

    static void sheet(File file, Motion clip, int[] marks, int[] jolts, float first, float last, float step, float view) throws Exception {
        int n = (int) Math.floor((last - first) / step) + 1, rows = (n + PER_ROW - 1) / PER_ROW;
        BufferedImage image = new BufferedImage(PER_ROW * CELL_W, rows * CELL_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x23262E));
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        float[] v = new float[FollowUpMotion.CHANNELS];
        for (int k = 0; k < n; k++) {
            float t = first + k * step;
            clip.sample(t, v);
            if (System.getProperty("spin") != null) {
                v[FollowUpMotion.R_ARM_SPIN] = Float.parseFloat(System.getProperty("spin"));
            }
            if (jolts != null) {
                FollowUpMotion.jolt(v, t, jolts);
            }
            if (trembles != null) {
                FollowUpMotion.tremble(v, t, trembles[0], trembles[1]);
            }
            int ox = k % PER_ROW * CELL_W, oy = k / PER_ROW * CELL_H;
            boolean marked = false;
            for (int mark : marks) {
                marked |= Math.abs(t - mark) < step / 2 + 0.01F;
            }
            g.setColor(marked ? new Color(0x4A2630) : new Color(0x2C303A));
            g.fillRect(ox + 2, oy + 2, CELL_W - 4, CELL_H - 4);
            int floor = oy + CELL_H - 34, middle = ox + CELL_W / 2;
            g.setColor(new Color(0x596070));
            g.setStroke(new BasicStroke(1.5F));
            g.drawLine(ox + 8, floor, ox + CELL_W - 8, floor);
            figure(g, v, view, middle, floor);
            g.setColor(marked ? new Color(0xFF7A7A) : new Color(0xC8CCD8));
            g.setFont(new Font("SansSerif", Font.BOLD, 14));
            g.drawString(String.format("t %.1f%s", t, marked ? "  CUT" : ""), ox + 10, oy + 20);
        }
        g.dispose();
        ImageIO.write(image, "png", file);
    }

    /** The model posed by {@code v}, drawn with its feet's place at (cx, floor), seen from {@code view} degrees round to its right. */
    static void figure(Graphics2D g, float[] pose, float view, int cx, int floor) {
        // (Its head as the game shows it: no further from its chest than a neck goes.)
        float[] v = pose.clone();
        FollowUpMotion.neck(v);
        List<Face> faces = new ArrayList<>();
        Vector3f hips = new Vector3f(0, 12, 0);
        Quaternionf torso = new Quaternionf().rotationZYX(v[FollowUpMotion.TORSO_ROLL], v[FollowUpMotion.TORSO_YAW], v[FollowUpMotion.TORSO_PITCH]);
        Vector3f neck = torso.transform(new Vector3f(0, -12, 0)).add(hips);
        // The whole of it: in its own place (left, up, forward; pixels), let down for its legs, turned and tipped.
        Matrix4f root = new Matrix4f()
                .translate(v[FollowUpMotion.ROOT_X] * 16, (v[FollowUpMotion.ROOT_Y] - FollowUpMotion.drop(v)) * 16, v[FollowUpMotion.ROOT_Z] * 16)
                .rotateY(v[FollowUpMotion.ROOT_YAW]).rotateX(v[FollowUpMotion.ROOT_PITCH]);
        Matrix4f seen = new Matrix4f().rotateX((float) Math.toRadians(Float.parseFloat(System.getProperty("above", "0")))).rotateY((float) Math.toRadians(view)).mul(root)
                // (The model's own space, its y down and its z back, into that: left, up, forward.)
                .translate(0, 24, 0).scale(1, -1, -1);
        Color skin = new Color(0xE9C9A6), hair = new Color(0x22222A), shirt = new Color(0xF2F2F4), shirtDark = new Color(0xC9CAD2),
                shorts = new Color(0x3B3F52), legSkin = new Color(0xDDBD9B), blade = new Color(0xFFFFFF);
        box(faces, new Matrix4f(seen).translate(neck).rotate(torso), -4, 0, -2, 4, 12, 2, shirt);
        Matrix4f head = new Matrix4f(seen).translate(neck).rotate(new Quaternionf().rotationZYX(v[FollowUpMotion.HEAD_ROLL], v[FollowUpMotion.HEAD_YAW],
                v[FollowUpMotion.HEAD_PITCH]));
        box(faces, head, -4, -8, -4, 4, 0, 4, skin);
        box(faces, new Matrix4f(head), -4.2F, -8.3F, -4.2F, 4.2F, -5.5F, 4.2F, hair);
        box(faces, new Matrix4f(head), -4.2F, -8.3F, 0, 4.2F, -1, 4.2F, hair);
        for (int side = -1; side <= 1; side += 2) {
            boolean right = side < 0;
            int arm = right ? FollowUpMotion.R_ARM_PITCH : FollowUpMotion.L_ARM_PITCH, leg = right ? FollowUpMotion.R_LEG_PITCH : FollowUpMotion.L_LEG_PITCH;
            Vector3f shoulder = torso.transform(new Vector3f(5 * side, -10, 0)).add(hips);
            Matrix4f upper = new Matrix4f(seen).translate(shoulder).rotate(torso)
                    .rotate(new Quaternionf().rotationZYX(v[arm + 2], v[arm + 1], v[arm]))
                    .rotateY(v[right ? FollowUpMotion.R_ARM_SPIN : FollowUpMotion.L_ARM_SPIN]);
            float x0 = right ? -3 : -1, x1 = right ? 1 : 3;
            box(faces, upper, x0, -2, -2, x1, 4, 2, right ? shirt : shirtDark);
            Matrix4f lower = new Matrix4f(upper).translate(0, 4, 0).rotateX(-v[arm + 3]).translate(0, -4, 0);
            box(faces, lower, x0, 4, -2, x1, 10, 2, right ? skin : legSkin);
            if (right && armed) {
                // Its knife as it holds it (FollowUpMotion.GRIP_*, TIP, BOLSTER: its pictures as the game holds them), cocked
                // in its fist as the motion says: its handle, its blade (out past its handle on its edge's side, down its arm), its point (red); its edge marked (cyan).
                Matrix4f knife = knife(lower, v);
                // (Its handle as its pictures have it, from its butt, marked orange, behind where it is held, to where its
                // blade begins: longer than a fist is wide, so one end of it or the other is always to be seen.)
                box(faces, new Matrix4f(knife), -1.3F, 9.3F, -4.1F, -0.7F, 10.7F, 1.3F, new Color(0x2A2A2E));
                box(faces, new Matrix4f(knife), -1.35F, 9.5F, 1.3F, -0.65F, 11.0F, 1.9F, new Color(0xF08A24));
                box(faces, new Matrix4f(knife), -1.4F, 9.0F, -11.6F, -0.6F, 11.6F, -3.2F, blade);
                box(faces, new Matrix4f(knife), -1.5F, 11.6F, -11.6F, -0.5F, 12.05F, -4.4F, new Color(0x35D6E8));
                box(faces, new Matrix4f(knife), -1.5F, 9.0F, -12.8F, -0.5F, 10.2F, -11.6F, new Color(0xE23A3A));
            }
            Matrix4f thigh = new Matrix4f(seen).translate(1.9F * side, 12, 0).rotate(new Quaternionf().rotationZYX(v[leg + 2], v[leg + 1], v[leg]));
            box(faces, thigh, -2, 0, -2, 2, 6, 2, right ? shorts : shorts.darker());
            Matrix4f shin = new Matrix4f(thigh).translate(0, 6, 0).rotateX(v[leg + 3]).translate(0, -6, 0);
            box(faces, shin, -2, 6, -2, 2, 12, 2, right ? legSkin : legSkin.darker());
        }
        faces.sort(Comparator.comparingDouble(Face::depth));
        for (Face face : faces) {
            Polygon polygon = new Polygon();
            for (int i = 0; i < 4; i++) {
                polygon.addPoint(cx + Math.round(face.xs[i] * SCALE), floor - Math.round(face.ys[i] * SCALE));
            }
            g.setColor(face.colour);
            g.fillPolygon(polygon);
            g.setColor(new Color(0, 0, 0, 110));
            g.setStroke(new BasicStroke(1));
            g.drawPolygon(polygon);
        }
    }

    /**
     * Its knife's own space: its forearm's, turned at its wrist about where it holds it (FollowUpMotion.GRIP_*), out of the
     * back of its fist as it is folded back (FollowUpMotion.gripOut), turned over about its own length (its flip); all of
     * that turned about its forearm's own length (its twist): as client/BentLimbs.toForearm draws it.
     */
    static Matrix4f knife(Matrix4f forearm, float[] v) {
        return new Matrix4f(forearm).translate(FollowUpMotion.GRIP_X, 0, 0).rotateY(v[FollowUpMotion.R_TWIST]).translate(-FollowUpMotion.GRIP_X, 0, 0)
                .translate(FollowUpMotion.GRIP_X, FollowUpMotion.GRIP_Y, FollowUpMotion.GRIP_Z + FollowUpMotion.gripOut(v[FollowUpMotion.R_WRIST]))
                .rotateX(v[FollowUpMotion.R_WRIST]).rotateZ(v[FollowUpMotion.R_FLIP])
                .translate(-FollowUpMotion.GRIP_X, -FollowUpMotion.GRIP_Y, -FollowUpMotion.GRIP_Z - FollowUpMotion.heldOut(v[FollowUpMotion.R_WRIST]));
    }

    /**
     * Its knife at that moment, where it is as a whole (the model's whole place and turn too: left, up, forward; pixels):
     * its point, its forearm's way, its blade's way (from its bolster to its point) and its edge's way.
     */
    static Vector3f[] knifeAt(FollowUpMotion.Clip clip, float t) {
        float[] v = new float[FollowUpMotion.CHANNELS];
        clip.sample(t, v);
        Matrix4f root = new Matrix4f()
                .translate(v[FollowUpMotion.ROOT_X] * 16, (v[FollowUpMotion.ROOT_Y] - FollowUpMotion.drop(v)) * 16, v[FollowUpMotion.ROOT_Z] * 16)
                .rotateY(v[FollowUpMotion.ROOT_YAW]).rotateX(v[FollowUpMotion.ROOT_PITCH]).translate(0, 24, 0).scale(1, -1, -1);
        Quaternionf torso = new Quaternionf().rotationZYX(v[FollowUpMotion.TORSO_ROLL], v[FollowUpMotion.TORSO_YAW], v[FollowUpMotion.TORSO_PITCH]);
        Vector3f shoulder = torso.transform(new Vector3f(-5, -10, 0)).add(0, 12, 0);
        Matrix4f upper = new Matrix4f(root).translate(shoulder).rotate(torso)
                .rotate(new Quaternionf().rotationZYX(v[FollowUpMotion.R_ARM_ROLL], v[FollowUpMotion.R_ARM_YAW], v[FollowUpMotion.R_ARM_PITCH]))
                .rotateY(v[FollowUpMotion.R_ARM_SPIN]);
        Matrix4f lower = new Matrix4f(upper).translate(0, 4, 0).rotateX(-v[FollowUpMotion.R_ELBOW]).translate(0, -4, 0);
        Matrix4f knife = knife(lower, v);
        float[] tip = FollowUpMotion.TIP, bolster = FollowUpMotion.BOLSTER, edge = FollowUpMotion.EDGE;
        Vector3f point = knife.transformPosition(new Vector3f(tip[0], tip[1], tip[2])), base = knife.transformPosition(new Vector3f(bolster[0], bolster[1], bolster[2]));
        Vector3f grip = lower.transformPosition(new Vector3f(FollowUpMotion.GRIP_X, FollowUpMotion.GRIP_Y, FollowUpMotion.GRIP_Z));
        // (Its forearm's way: from its elbow to its fist.)
        Vector3f elbow = upper.transformPosition(new Vector3f(-1, 4, 0));
        return new Vector3f[]{point, new Vector3f(grip).sub(elbow).normalize(), new Vector3f(point).sub(base).normalize(),
                knife.transformDirection(new Vector3f(edge[0], edge[1], edge[2])).normalize()};
    }

    /**
     * How each cut of a clip is made with its knife, as it lands: how fast its point goes (pixels a tick); how much its
     * edge goes first (1: straight into the cut; 0: its flat, or its point, goes first; below: its back); how much its
     * blade lies along the way it goes (near 0: across it, as a cut; 1: a thrust); how much its blade points out from its
     * forearm (out: on along it, its knife reaching further than its fist; 0: across it).
     */
    static void measure(String name, FollowUpMotion.Clip clip, int[] cuts) {
        float dt = 0.1F;
        StringBuilder all = new StringBuilder(name + ": at each cut  speed  edge-first  along  out\n");
        float worst = 2;
        for (int cut : cuts) {
            Vector3f[] before = knifeAt(clip, cut - dt), at = knifeAt(clip, cut), after = knifeAt(clip, cut + dt);
            Vector3f way = new Vector3f(after[0]).sub(before[0]).div(2 * dt);
            float speed = way.length();
            way.normalize();
            float edgeFirst = at[3].dot(way), along = Math.abs(at[2].dot(way)), outward = at[2].dot(at[1]);
            worst = Math.min(worst, edgeFirst);
            all.append(String.format("  t %3d   %5.1f   %+.2f   %.2f   %+.2f%n", cut, speed, edgeFirst, along, outward));
        }
        System.out.print(all);
        System.out.printf("  least edge-first: %+.2f%n", worst);
    }

    /** A box's faces that look at the viewer (towards +z), each as light as it faces up and forward. */
    static void box(List<Face> faces, Matrix4f at, float x0, float y0, float z0, float x1, float y1, float z1, Color colour) {
        Vector3f[] c = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            c[i] = at.transformPosition(new Vector3f((i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1));
        }
        int[][] quads = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        Vector3f middle = new Vector3f();
        for (Vector3f corner : c) {
            middle.add(corner);
        }
        middle.div(8);
        for (int[] q : quads) {
            Vector3f faceMiddle = new Vector3f(c[q[0]]).add(c[q[1]]).add(c[q[2]]).add(c[q[3]]).div(4);
            Vector3f normal = new Vector3f(faceMiddle).sub(middle).normalize();
            if (normal.z <= 0.02F) {
                continue;
            }
            float lit = Math.max(0.42F, Math.min(1, 0.55F + 0.3F * normal.y + 0.3F * normal.z - 0.1F * normal.x));
            float[] xs = new float[4], ys = new float[4];
            for (int i = 0; i < 4; i++) {
                xs[i] = c[q[i]].x;
                ys[i] = c[q[i]].y;
            }
            faces.add(new Face(xs, ys, faceMiddle.z, new Color((int) (colour.getRed() * lit), (int) (colour.getGreen() * lit), (int) (colour.getBlue() * lit))));
        }
    }
}
