package lastai.sagalib.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Gauges (SagaLib 1.5, docs/FORMAT.md "Bars and icons"): a cut-out shape with a border, filled up
 * to a fraction with a colour, a gradient or an image, the rest empty (a colour, an image, or
 * nothing). A bar is one gauge; an icon row is several sharing one value (3.5 of 5 hearts: three
 * full, one half, one empty).
 * <p>
 * Pure geometry, no game classes: outlines are x,y pairs around the shape's centre, counter-clockwise
 * (y up). They are drawn as triangles (ear clipping, so a star or a heart works too, not only convex
 * shapes) with an alpha weight per vertex ({@code k}, 1 inside, 0 at the outer edge of the one-pixel
 * smoothing ring). The fill is cut with a straight line across the triangles, so it works turned
 * and on any shape. Vertices are triples x, y, k.
 */
public final class Gauge {
    private Gauge() {}

    public static final List<String> SHAPES = Collections.unmodifiableList(Arrays.asList(
            "rect", "rounded", "pill", "circle", "oval", "diamond", "hexagon", "octagon", "star", "heart"));
    /** Which way the fill grows: from the left edge to the right ("right"), and so on. */
    public static final List<String> DIRECTIONS = Collections.unmodifiableList(Arrays.asList("right", "left", "up", "down"));

    /** The outline of {@code shape} in a w×h box (around its centre, counter-clockwise). Unknown shapes give "rect". */
    public static float[] outline(String shape, float w, float h, float radius) {
        float hw = w / 2f, hh = h / 2f;
        float[] p;
        if ("rounded".equals(shape)) p = Shapes.outline(w, h, radius > 0 ? radius : Math.min(w, h) * 0.25f);
        else if ("pill".equals(shape)) p = Shapes.outline(w, h, Math.min(w, h) / 2f);
        else if ("circle".equals(shape)) {
            float r = Math.min(hw, hh);
            p = ellipse(r, r, 48);
        } else if ("oval".equals(shape)) p = ellipse(hw, hh, 48);
        else if ("diamond".equals(shape)) p = new float[]{0, -hh, hw, 0, 0, hh, -hw, 0};
        else if ("hexagon".equals(shape)) {
            float q = Math.min(hw / 2f, hh * 0.577f);
            p = new float[]{-hw, 0, -hw + q, -hh, hw - q, -hh, hw, 0, hw - q, hh, -hw + q, hh};
        } else if ("octagon".equals(shape)) {
            float c = Math.min(hw, hh) * 0.586f;
            p = new float[]{-hw, -hh + c, -hw + c, -hh, hw - c, -hh, hw, -hh + c, hw, hh - c, hw - c, hh, -hw + c, hh, -hw, hh - c};
        } else if ("star".equals(shape)) p = fit(star(5, 0.45f), w, h);
        else if ("heart".equals(shape)) p = fit(heart(24), w, h);
        else p = Shapes.outline(w, h, 0);
        return ccw(dedupe(p));
    }

    /** Drops corners that repeat the one before (a pill's arcs meet end to end), which would stall the triangulation. */
    static float[] dedupe(float[] p) {
        int n = p.length / 2;
        float[] out = new float[p.length];
        int k = 0;
        for (int i = 0; i < n; i++) {
            float x = p[i * 2], y = p[i * 2 + 1];
            if (k >= 2 && Math.abs(out[k - 2] - x) < 1e-4f && Math.abs(out[k - 1] - y) < 1e-4f) continue;
            out[k++] = x;
            out[k++] = y;
        }
        while (k >= 4 && Math.abs(out[k - 2] - out[0]) < 1e-4f && Math.abs(out[k - 1] - out[1]) < 1e-4f) k -= 2;
        return k == out.length ? out : Arrays.copyOf(out, k);
    }

    private static float[] ellipse(float rx, float ry, int n) {
        float[] out = new float[n * 2];
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            out[i * 2] = (float) (Math.cos(a) * rx);
            out[i * 2 + 1] = (float) (Math.sin(a) * ry);
        }
        return out;
    }

    /** A star of {@code points} points, the inner corners at {@code inner} of the radius, one point up. */
    static float[] star(int points, float inner) {
        float[] out = new float[points * 4];
        for (int i = 0; i < points * 2; i++) {
            double a = Math.PI / 2 + Math.PI * i / points;
            float r = i % 2 == 0 ? 1f : inner;
            out[i * 2] = (float) Math.cos(a) * r;
            out[i * 2 + 1] = (float) Math.sin(a) * r;
        }
        return out;
    }

    /**
     * A heart from two round lobes and two straight sides to the tip, counter-clockwise from the tip.
     * Not the classic heart curve: that one has a cusp at the top dip, and a border moved in from a
     * cusp crosses itself (seen in game, 2026-12-01). Here the dip is a plain corner (the lobes
     * meet) and the tip is about 80°, both of which a border follows cleanly. {@code seg}: points per lobe.
     */
    static float[] heart(int seg) {
        // the right lobe (the left one mirrors it); the lobes overlap enough that the dip opens about 90°
        // (a narrower notch folds a border moved out from it: points beside it pass the other side)
        double cx = 0.2, cy = 0.2, r = 0.28;
        double tipY = -0.5;
        // where the side from the tip touches the right lobe: (C − P)·(cos φ, sin φ) = −r
        double ax = cx, ay = cy - tipY, len = Math.sqrt(ax * ax + ay * ay);
        double psi = Math.atan2(ay, ax), touch = psi - Math.acos(-r / len);
        double dip = Math.atan2(Math.sqrt(r * r - cx * cx), -cx); // where the lobes meet (x = 0)
        float[] out = new float[(2 + 2 * seg) * 2];
        int k = 0;
        out[k++] = 0f;
        out[k++] = (float) tipY;
        for (int i = 0; i < seg; i++) {           // right lobe, from the side's touch point up and over to the dip
            double a = touch + (dip - touch) * i / (seg - 1);
            out[k++] = (float) (cx + Math.cos(a) * r);
            out[k++] = (float) (cy + Math.sin(a) * r);
        }
        for (int i = seg - 1; i >= 0; i--) {      // left lobe: the right one mirrored, from the dip down to its touch point
            double a = touch + (dip - touch) * i / (seg - 1);
            if (i == seg - 1) continue;          // the dip is already there
            out[k++] = (float) -(cx + Math.cos(a) * r);
            out[k++] = (float) (cy + Math.sin(a) * r);
        }
        return Arrays.copyOf(out, k);
    }

    /** Points scaled and moved so their bounds fill a w×h box around (0, 0). */
    static float[] fit(float[] p, float w, float h) {
        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
        for (int i = 0; i < p.length; i += 2) {
            x0 = Math.min(x0, p[i]);
            x1 = Math.max(x1, p[i]);
            y0 = Math.min(y0, p[i + 1]);
            y1 = Math.max(y1, p[i + 1]);
        }
        float sx = x1 > x0 ? w / (x1 - x0) : 0, sy = y1 > y0 ? h / (y1 - y0) : 0;
        float[] out = new float[p.length];
        for (int i = 0; i < p.length; i += 2) {
            out[i] = (p[i] - x0) * sx - w / 2f;
            out[i + 1] = (p[i + 1] - y0) * sy - h / 2f;
        }
        return out;
    }

    /** Twice the signed area (positive: counter-clockwise). */
    static float area2(float[] p) {
        float a = 0;
        int n = p.length / 2;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            a += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1];
        }
        return a;
    }

    /** The outline counter-clockwise (reversed if it ran clockwise). */
    static float[] ccw(float[] p) {
        if (area2(p) >= 0) return p;
        int n = p.length / 2;
        float[] out = new float[p.length];
        for (int i = 0; i < n; i++) {
            out[i * 2] = p[(n - 1 - i) * 2];
            out[i * 2 + 1] = p[(n - 1 - i) * 2 + 1];
        }
        return out;
    }

    /**
     * Triangles covering a simple polygon (counter-clockwise), by ear clipping; each vertex x, y, k
     * with weight {@code k}. Works for concave outlines (a star, a heart).
     */
    public static float[] triangulate(float[] p, float k) {
        int n = p.length / 2;
        if (n < 3) return new float[0];
        int[] idx = new int[n];
        for (int i = 0; i < n; i++) idx[i] = i;
        float[] out = new float[(n - 2) * 9];
        int o = 0, count = n, guard = 0;
        int i = 0;
        while (count > 3 && guard < n * n) {
            guard++;
            int a = idx[(i + count - 1) % count], b = idx[i % count], c = idx[(i + 1) % count];
            if (isEar(p, idx, count, a, b, c)) {
                o = tri(out, o, p, a, b, c, k);
                // drop b
                int at = i % count;
                System.arraycopy(idx, at + 1, idx, at, count - at - 1);
                count--;
                i = Math.max(0, at - 1);
            } else i = (i + 1) % count;
        }
        if (count == 3) o = tri(out, o, p, idx[0], idx[1], idx[2], k);
        else {
            // a degenerate outline (it crosses itself): what is left as a fan
            for (int j = 1; j + 1 < count; j++) o = tri(out, o, p, idx[0], idx[j], idx[j + 1], k);
        }
        return o == out.length ? out : Arrays.copyOf(out, o);
    }

    private static int tri(float[] out, int o, float[] p, int a, int b, int c, float k) {
        if (o + 9 > out.length) return o;
        for (int v : new int[]{a, b, c}) {
            out[o++] = p[v * 2];
            out[o++] = p[v * 2 + 1];
            out[o++] = k;
        }
        return o;
    }

    private static float cross(float ax, float ay, float bx, float by, float cx, float cy) {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }

    private static boolean isEar(float[] p, int[] idx, int count, int a, int b, int c) {
        float ax = p[a * 2], ay = p[a * 2 + 1], bx = p[b * 2], by = p[b * 2 + 1], cx = p[c * 2], cy = p[c * 2 + 1];
        if (cross(ax, ay, bx, by, cx, cy) <= 1e-7f) return false; // a reflex (or flat) corner
        for (int j = 0; j < count; j++) {
            int v = idx[j];
            if (v == a || v == b || v == c) continue;
            float px = p[v * 2], py = p[v * 2 + 1];
            if (cross(ax, ay, bx, by, px, py) >= 0 && cross(bx, by, cx, cy, px, py) >= 0 && cross(cx, cy, ax, ay, px, py) >= 0) return false;
        }
        return true;
    }

    /**
     * The outline moved {@code d} pixels outwards (negative: inwards) along each corner's normal,
     * mitred, a sharp corner's mitre held to {@code 3 × |d|}. For borders and the smoothing ring.
     */
    public static float[] offset(float[] p, float d) {
        int n = p.length / 2;
        float[] out = new float[p.length];
        for (int i = 0; i < n; i++) {
            int a = (i + n - 1) % n, c = (i + 1) % n;
            float[] n1 = normal(p[a * 2], p[a * 2 + 1], p[i * 2], p[i * 2 + 1]);
            float[] n2 = normal(p[i * 2], p[i * 2 + 1], p[c * 2], p[c * 2 + 1]);
            float nx = n1[0] + n2[0], ny = n1[1] + n2[1];
            float len = (float) Math.sqrt(nx * nx + ny * ny);
            if (len < 1e-6f) {
                nx = n1[0];
                ny = n1[1];
                len = 1f;
            }
            nx /= len;
            ny /= len;
            float cos = nx * n1[0] + ny * n1[1];
            float m = cos > 1e-3f ? d / cos : d;
            if (Math.abs(m) > 3f * Math.abs(d)) m = 3f * d;
            out[i * 2] = p[i * 2] + nx * m;
            out[i * 2 + 1] = p[i * 2 + 1] + ny * m;
        }
        unfold(p, out);
        return out;
    }

    /**
     * Near a sharp inner corner (a heart's dip seen from outside, a star's point from inside) the
     * moved edges get shorter than the move and turn back on themselves, so the moved outline crosses
     * itself. Such an edge (pointing against the original) is collapsed to its middle, until none is
     * left; the corner count stays the same, so rings still pair corner with corner.
     */
    static void unfold(float[] p, float[] out) {
        int n = p.length / 2;
        for (int pass = 0; pass < n; pass++) {
            boolean changed = false;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                float ox = p[j * 2] - p[i * 2], oy = p[j * 2 + 1] - p[i * 2 + 1];
                float mx = out[j * 2] - out[i * 2], my = out[j * 2 + 1] - out[i * 2 + 1];
                if (ox * mx + oy * my < 0) {
                    float cx = (out[i * 2] + out[j * 2]) / 2f, cy = (out[i * 2 + 1] + out[j * 2 + 1]) / 2f;
                    out[i * 2] = out[j * 2] = cx;
                    out[i * 2 + 1] = out[j * 2 + 1] = cy;
                    changed = true;
                }
            }
            if (!changed) break;
        }
    }

    /** The outward normal of edge a→b of a counter-clockwise outline. */
    private static float[] normal(float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-6f) return new float[]{0, 0};
        return new float[]{dy / len, -dx / len};
    }

    /** Triangles of the band between two outlines of the same corners: {@code a} with weight ka, {@code b} with kb. */
    public static float[] ring(float[] a, float ka, float[] b, float kb) {
        int n = Math.min(a.length, b.length) / 2;
        float[] out = new float[n * 18];
        int o = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float[][] q = {{a[i * 2], a[i * 2 + 1], ka}, {a[j * 2], a[j * 2 + 1], ka}, {b[j * 2], b[j * 2 + 1], kb}, {b[i * 2], b[i * 2 + 1], kb}};
            for (int[] t : new int[][]{{0, 1, 2}, {0, 2, 3}})
                for (int v : t) {
                    out[o++] = q[v][0];
                    out[o++] = q[v][1];
                    out[o++] = q[v][2];
                }
        }
        return out;
    }

    /** How far along the fill direction a point is: 0 where the fill starts, 1 where it ends. */
    public static float along(String direction, float x, float y, float w, float h) {
        if ("left".equals(direction)) return w <= 0 ? 0 : (w / 2f - x) / w;
        if ("up".equals(direction)) return h <= 0 ? 0 : (y + h / 2f) / h;
        if ("down".equals(direction)) return h <= 0 ? 0 : (h / 2f - y) / h;
        return w <= 0 ? 0 : (x + w / 2f) / w;
    }

    /**
     * The part of triangles {@code tris} (x, y, k) on one side of the fill line: {@code filled} the
     * part up to {@code frac} along the direction, else the rest. Triangles cut by the line are cut
     * (x, y and k interpolated).
     */
    public static float[] cut(float[] tris, String direction, float w, float h, float frac, boolean filled) {
        if (filled && frac >= 1f || !filled && frac <= 0f) return tris;
        if (filled && frac <= 0f || !filled && frac >= 1f) return new float[0];
        float[] out = new float[tris.length * 2];
        int o = 0;
        float[][] poly = new float[4][];
        for (int t = 0; t + 9 <= tris.length; t += 9) {
            int m = 0;
            for (int e = 0; e < 3; e++) {
                int a = t + e * 3, b = t + ((e + 1) % 3) * 3;
                float ga = side(tris, a, direction, w, h, frac, filled), gb = side(tris, b, direction, w, h, frac, filled);
                if (ga <= 0) poly[m++] = new float[]{tris[a], tris[a + 1], tris[a + 2]};
                if ((ga < 0 && gb > 0) || (ga > 0 && gb < 0)) {
                    float s = ga / (ga - gb);
                    poly[m++] = new float[]{tris[a] + (tris[b] - tris[a]) * s, tris[a + 1] + (tris[b + 1] - tris[a + 1]) * s, tris[a + 2] + (tris[b + 2] - tris[a + 2]) * s};
                }
                if (m >= 4) break;
            }
            for (int j = 1; j + 1 < m; j++) {
                if (o + 9 > out.length) break;
                for (float[] v : new float[][]{poly[0], poly[j], poly[j + 1]}) {
                    out[o++] = v[0];
                    out[o++] = v[1];
                    out[o++] = v[2];
                }
            }
        }
        return Arrays.copyOf(out, o);
    }

    /** ≤ 0 where a vertex is kept: the filled part is along ≤ frac. */
    private static float side(float[] v, int i, String direction, float w, float h, float frac, boolean filled) {
        float g = along(direction, v[i], v[i + 1], w, h) - frac;
        return filled ? g : -g;
    }

    /** A bar's fill, 0..1: value / max (a max of 0 or less: empty). */
    public static float fraction(float value, float max) {
        if (max <= 0 || Float.isNaN(value)) return 0f;
        return Math.max(0f, Math.min(1f, value / max));
    }

    /** Each icon's fill, 0..1, in fill order: {@code value} of {@code count} (3.5 of 5: 1, 1, 1, 0.5, 0). */
    public static float[] icons(float value, int count) {
        float[] out = new float[Math.max(0, count)];
        for (int i = 0; i < out.length; i++) out[i] = Float.isNaN(value) ? 0f : Math.max(0f, Math.min(1f, value - i));
        return out;
    }

    /** The most icons a row draws. */
    public static final int MAX_ICONS = 20;
}
