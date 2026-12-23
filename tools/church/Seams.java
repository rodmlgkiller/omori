import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where a model's faces fight for the same place (z-fighting: the user, 2026-12-23, "hay zfighting entre los arbustos y las
 * paredes o otros arbustos"): two faces on one plane, one over the other, their pictures there not the same. Faces are
 * flat and square to the axes; both sides of each are drawn, so which way they face does not matter.
 */
final class Seams {
    private Seams() {
    }

    /** One face: its plane (axis, where), its rectangle there (blocks), itself. */
    private record Face(int axis, float at, float a0, float b0, float a1, float b1, Quad quad) {
    }

    /** How many pairs of faces fight, the first of them printed; from: only faces from this quad on are looked at. */
    static int count(Mesh mesh, String name, int print) {
        Map<Long, List<Face>> planes = new HashMap<>();
        for (Quad q : mesh.quads) {
            for (int axis = 0; axis < 3; axis++) {
                float at = q.v[axis];
                if (Math.abs(q.v[3 + axis] - at) > 1e-4 || Math.abs(q.v[6 + axis] - at) > 1e-4) {
                    continue;
                }
                int a = axis == 0 ? 2 : 0, b = axis == 1 ? 2 : 1;
                float a0 = Float.MAX_VALUE, b0 = a0, a1 = -a0, b1 = -a0;
                for (int k = 0; k < 12; k += 3) {
                    a0 = Math.min(a0, q.v[k + a]);
                    a1 = Math.max(a1, q.v[k + a]);
                    b0 = Math.min(b0, q.v[k + b]);
                    b1 = Math.max(b1, q.v[k + b]);
                }
                planes.computeIfAbsent(axis * 10_000_000L + Math.round(at * 160), k -> new ArrayList<>()).add(new Face(axis, at, a0, b0, a1, b1, q));
                break;
            }
        }
        int pairs = 0;
        for (List<Face> on : planes.values()) {
            on.sort(java.util.Comparator.comparingDouble(Face::a0));
            for (int i = 0; i < on.size(); i++) {
                Face f = on.get(i);
                for (int j = i + 1; j < on.size() && on.get(j).a0 < f.a1 - 1e-3; j++) {
                    Face g = on.get(j);
                    float b0 = Math.max(f.b0, g.b0), b1 = Math.min(f.b1, g.b1), a0 = g.a0, a1 = Math.min(f.a1, g.a1);
                    if (b1 - b0 < 1e-3 || a1 - a0 < 1e-3 || !differ(mesh, f, g, a0, b0, a1, b1)) {
                        continue;
                    }
                    if (pairs++ < print) {
                        System.out.printf("  %s: faces on %s = %.3f fight over %.2f..%.2f, %.2f..%.2f%n", name, "xyz".charAt(f.axis), f.at, a0, a1, b0, b1);
                    }
                }
            }
        }
        System.out.println(name + ": " + pairs + " pairs of faces fighting for one place, of " + mesh.quads.size());
        return pairs;
    }

    private static boolean differ(Mesh mesh, Face f, Face g, float a0, float b0, float a1, float b1) {
        for (float a = a0 + 1 / 32F; a < a1; a += 1 / 16F) {
            for (float b = b0 + 1 / 32F; b < b1; b += 1 / 16F) {
                int c = colour(mesh, f, a, b), d = colour(mesh, g, a, b);
                if (c >>> 24 >= 128 && d >>> 24 >= 128 && c != d) {
                    return true;
                }
            }
        }
        return false;
    }

    /** A face's colour at a place of its plane, as lit. */
    private static int colour(Mesh mesh, Face f, float a, float b) {
        Quad q = f.quad;
        int ia = f.axis == 0 ? 2 : 0, ib = f.axis == 1 ? 2 : 1;
        // (Its corners 0 to 3 along t, 0 to 1 down... : by its two edges from corner 1.)
        float ua = q.v[ia] - q.v[3 + ia], ub = q.v[ib] - q.v[3 + ib], wa = q.v[6 + ia] - q.v[3 + ia], wb = q.v[6 + ib] - q.v[3 + ib];
        float det = ua * wb - ub * wa, pa = a - q.v[3 + ia], pb = b - q.v[3 + ib];
        if (Math.abs(det) < 1e-9) {
            return 0;
        }
        float u = (pa * wb - pb * wa) / det, w = (ua * pb - ub * pa) / det;
        float s = q.st[2] + u * (q.st[0] - q.st[2]) + w * (q.st[4] - q.st[2]), t = q.st[3] + u * (q.st[1] - q.st[3]) + w * (q.st[5] - q.st[3]);
        if (q.moving >= 0) {
            return 0xFF000001 + q.moving;
        }
        Img img = mesh.atlas.imgs.get(q.tex);
        int c = img.get(Math.max(0, Math.min(img.w - 1, (int) s)), Math.max(0, Math.min(img.h - 1, (int) t)));
        int out = c & 0xFF000000;
        for (int k = 0; k < 24; k += 8) {
            out |= (int) ((c >> k & 255) * q.shade) << k;
        }
        return out;
    }
}
