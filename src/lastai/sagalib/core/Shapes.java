package lastai.sagalib.core;

import java.util.Arrays;

/**
 * Frame geometry of illustrations (SagaLib 1.5, docs/FORMAT.md "Visuals"): the outline of a
 * picture's box, a plain rectangle or one with rounded corners, as a convex polygon around the box's
 * centre (the game layer draws it as one textured triangle fan, no stencil buffer); the inset copy
 * used for soft edges and borders; the part of an image that fills a box ("cover" / "contain"); and
 * a layer's rectangle clipped to its box. The cut-out shapes of the 1.5 prototype (circle, hexagon,
 * ...) are parked in docs/parked/cutout-shapes.
 */
public final class Shapes {
    private Shapes() {}

    /**
     * The outline of a w×h box, as x,y pairs relative to its centre, counter-clockwise (y up).
     * {@code radius} &gt; 0 rounds the corners (capped at half the short side); 0 = a rectangle.
     */
    public static float[] outline(float w, float h, float radius) {
        float hw = w / 2f, hh = h / 2f;
        float r = Math.min(radius, Math.min(hw, hh));
        if (r <= 0.5f) return new float[]{-hw, -hh, hw, -hh, hw, hh, -hw, hh};
        int seg = 10;
        float[] out = new float[4 * (seg + 1) * 2];
        int k = 0;
        // corners counter-clockwise from bottom-left
        float[][] corners = {{-hw + r, -hh + r, 180}, {hw - r, -hh + r, 270}, {hw - r, hh - r, 0}, {-hw + r, hh - r, 90}};
        for (float[] c : corners) {
            for (int i = 0; i <= seg; i++) {
                double a = Math.toRadians(c[2] + 90.0 * i / seg);
                out[k++] = c[0] + (float) Math.cos(a) * r;
                out[k++] = c[1] + (float) Math.sin(a) * r;
            }
        }
        return k == out.length ? out : Arrays.copyOf(out, k);
    }

    /**
     * The outline moved {@code by} pixels towards the centre (per axis, so a rectangle's edges all
     * move by the same amount). Used for soft edges and borders.
     */
    public static float[] inset(float[] pts, float w, float h, float by) {
        float sx = w <= 0 ? 0 : Math.max(0f, 1f - 2f * by / w);
        float sy = h <= 0 ? 0 : Math.max(0f, 1f - 2f * by / h);
        float[] out = new float[pts.length];
        for (int i = 0; i < pts.length; i += 2) {
            out[i] = pts[i] * sx;
            out[i + 1] = pts[i + 1] * sy;
        }
        return out;
    }

    /**
     * The part of an imgW×imgH image shown in a boxW×boxH box, as {x0, y0, x1, y1} fractions of the
     * image (0..1, y from the top). "cover" crops the image to the box's aspect, "contain" and
     * "stretch" show all of it (contain: {@link #containBox} gives the drawn size). {@code zoom} ≥ 1
     * shows a smaller part, {@code panX}/{@code panY} (−1..1) move it inside the image.
     */
    public static float[] region(String fit, float imgW, float imgH, float boxW, float boxH, float zoom, float panX, float panY) {
        float fw = 1f, fh = 1f;
        if ("cover".equals(fit) && imgW > 0 && imgH > 0 && boxW > 0 && boxH > 0) {
            float img = imgW / imgH, box = boxW / boxH;
            if (img > box) fw = box / img;
            else fh = img / box;
        }
        if (zoom > 1f) {
            fw /= zoom;
            fh /= zoom;
        }
        float cx = 0.5f + clamp(panX, -1f, 1f) * (1f - fw) / 2f;
        float cy = 0.5f + clamp(panY, -1f, 1f) * (1f - fh) / 2f;
        return new float[]{cx - fw / 2f, cy - fh / 2f, cx + fw / 2f, cy + fh / 2f};
    }

    /**
     * Moves an image region {u0, v0, u1, v1} (v from the top) shown in a box of {@code boxW} ×
     * {@code boxH} pixels so the picture moves {@code dx} pixels right and {@code dy} pixels up on
     * screen, kept inside the image. The background's parallax: exact pixels, whatever the image's
     * aspect (a pan of −1..1 over the region's slack would also run through the room a cover fit
     * crops off, found in game 2026-11-28: a wide image moved many times its parallax sideways).
     */
    public static float[] shiftRegion(float[] r, float dx, float dy, float boxW, float boxH) {
        return shiftRegion(r, dx, dy, boxW, boxH, null);
    }

    /** As above, kept inside {@code bounds} {u0, v0, u1, v1} (a sprite sheet's cell; null = the whole image). */
    public static float[] shiftRegion(float[] r, float dx, float dy, float boxW, float boxH, float[] bounds) {
        float b0 = bounds == null ? 0f : bounds[0], b1 = bounds == null ? 0f : bounds[1];
        float b2 = bounds == null ? 1f : bounds[2], b3 = bounds == null ? 1f : bounds[3];
        float uw = r[2] - r[0], vh = r[3] - r[1];
        float du = boxW > 0 ? -dx * uw / boxW : 0, dv = boxH > 0 ? dy * vh / boxH : 0;
        float u0 = clamp(r[0] + du, b0, Math.max(b0, b2 - uw)), v0 = clamp(r[1] + dv, b1, Math.max(b1, b3 - vh));
        return new float[]{u0, v0, u0 + uw, v0 + vh};
    }

    /**
     * A view (SagaLib 1.5.0, Saga Forge's crops): an image reference ending in {@code #x,y,w,h} shows
     * only that rectangle of the image, in the image's own pixels from its top-left. Returns the
     * reference without the view.
     */
    public static String viewBase(String ref) {
        int i = ref == null ? -1 : ref.lastIndexOf('#');
        return i > 0 ? ref.substring(0, i) : ref;
    }

    /** The view's {x, y, w, h} in pixels; null when the reference has none or it isn't four numbers with w, h &gt; 0. */
    public static float[] viewPixels(String ref) {
        int i = ref == null ? -1 : ref.lastIndexOf('#');
        if (i <= 0) return null;
        String[] p = ref.substring(i + 1).split(",");
        if (p.length != 4) return null;
        float[] v = new float[4];
        try {
            for (int k = 0; k < 4; k++) v[k] = Float.parseFloat(p[k].trim());
        } catch (NumberFormatException e) {
            return null;
        }
        if (!(v[2] > 0) || !(v[3] > 0) || Float.isNaN(v[0]) || Float.isNaN(v[1])) return null;
        return v;
    }

    /** True when the reference has a view part ("#..."), valid or not. */
    public static boolean hasView(String ref) {
        return ref != null && ref.lastIndexOf('#') > 0;
    }

    /** A view as fractions {u0, v0, u1, v1} (v from the top) of a {@code imgW} × {@code imgH} image, kept inside it; null without a view. */
    public static float[] viewCell(float[] px, float imgW, float imgH) {
        if (px == null || imgW <= 0 || imgH <= 0) return null;
        float u0 = clamp(px[0] / imgW, 0f, 1f), v0 = clamp(px[1] / imgH, 0f, 1f);
        float u1 = clamp((px[0] + px[2]) / imgW, u0, 1f), v1 = clamp((px[1] + px[3]) / imgH, v0, 1f);
        if (u1 <= u0 || v1 <= v0) return null;
        return new float[]{u0, v0, u1, v1};
    }

    /** The image region {u0, v0, u1, v1} mirrored for {@code flip} ("x", "y", "xy"; null or "" = as it is). */
    public static float[] flip(float[] uv, String flip) {
        if (flip == null || flip.isEmpty() || uv == null) return uv;
        float[] r = uv.clone();
        if (flip.indexOf('x') >= 0) { r[0] = uv[2]; r[2] = uv[0]; }
        if (flip.indexOf('y') >= 0) { r[1] = uv[3]; r[3] = uv[1]; }
        return r;
    }

    /** A sprite sheet's {@code cell} inside a {@code view} (both fractions, v from the top); either may be null. */
    public static float[] inView(float[] view, float[] cell) {
        if (view == null) return cell;
        if (cell == null) return view;
        float sx = view[2] - view[0], sy = view[3] - view[1];
        return new float[]{view[0] + cell[0] * sx, view[1] + cell[1] * sy, view[0] + cell[2] * sx, view[1] + cell[3] * sy};
    }

    /** The size {w, h} an image takes in a box with "contain": the whole image, its aspect kept. */
    public static float[] containBox(float imgW, float imgH, float boxW, float boxH) {
        if (imgW <= 0 || imgH <= 0) return new float[]{boxW, boxH};
        float s = Math.min(boxW / imgW, boxH / imgH);
        return new float[]{imgW * s, imgH * s};
    }

    /**
     * A layer's rectangle {x0, y0, x1, y1} (screen, y up) clipped to the box {bx0, by0, bx1, by1},
     * with the image region {u0, v0, u1, v1} (fractions, v from the top) cut down to match. Returns
     * {x0, y0, x1, y1, u0, v0, u1, v1}, or null when nothing of the layer is inside the box.
     */
    public static float[] clip(float[] rect, float[] box, float[] uv) {
        float x0 = Math.max(rect[0], box[0]), y0 = Math.max(rect[1], box[1]);
        float x1 = Math.min(rect[2], box[2]), y1 = Math.min(rect[3], box[3]);
        if (x1 <= x0 || y1 <= y0) return null;
        float rw = rect[2] - rect[0], rh = rect[3] - rect[1];
        if (rw <= 0 || rh <= 0) return null;
        float du = uv[2] - uv[0], dv = uv[3] - uv[1];
        float u0 = uv[0] + du * (x0 - rect[0]) / rw;
        float u1 = uv[0] + du * (x1 - rect[0]) / rw;
        // v runs from the top: the rectangle's top (y1) is v0
        float v0 = uv[1] + dv * (rect[3] - y1) / rh;
        float v1 = uv[1] + dv * (rect[3] - y0) / rh;
        return new float[]{x0, y0, x1, y1, u0, v0, u1, v1};
    }

    public static float clamp(float v, float lo, float hi) { return v < lo ? lo : v > hi ? hi : v; }
}
