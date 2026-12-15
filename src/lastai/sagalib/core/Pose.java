package lastai.sagalib.core;

/**
 * How an image layer is turned, scaled and laid on a surface (SagaLib 1.5, #97 the clock): pure maths,
 * shared with Saga Forge's preview (shared/pose.ts).
 *
 * <ul>
 * <li>Origin: the point of the layer (fractions of its rectangle from the top-left) that sits at its
 * x, y; it turns, scales and lies on its plane around that point.</li>
 * <li>Turn and grow: degrees counter-clockwise added to its rotation, and a scale it is multiplied by,
 * read from memory; a change glides over the layer's ease seconds, a turn the short way round, or
 * always clockwise / counter-clockwise.</li>
 * <li>Hand (a dial's hand): value / max of a sweep from a start, in dial degrees (clockwise from 12
 * o'clock); "points" says where the picture points as drawn (down = 180).</li>
 * <li>Plane: the surface the layer lies on, seen at an angle (a clock face turned away): the face's
 * up and right as vectors from the origin to its 12 and its 3 o'clock, in the visual's pixels with y
 * down, from the origin. The layer is drawn flat, then laid on the face: it follows the face's ellipse
 * as it turns, thinner where the face is foreshortened. Sizes are as seen pointing at 12: a hand as
 * long as the way to the 12 mark reaches the 3 mark at 3.</li>
 * </ul>
 */
public final class Pose {
    private Pose() {}

    public static final java.util.List<String> WAYS = java.util.Collections.unmodifiableList(java.util.Arrays.asList("short", "clockwise", "counter", "exact"));

    /** Degrees into (−180, 180]. */
    public static float wrap180(float d) {
        float x = d % 360f;
        if (x > 180f) x -= 360f;
        if (x <= -180f) x += 360f;
        return x;
    }

    /**
     * The angle to glide to from {@code from} so that it ends at {@code to} (both degrees counter-clockwise,
     * the same modulo 360): the short way round, or always clockwise (the angle falls) or counter-clockwise;
     * "exact" goes to the angle as read, whole turns included (a minute hand spins once round for an hour).
     */
    public static float aim(float from, float to, String way) {
        if ("exact".equals(way)) return to;
        float d = to - from;
        if ("clockwise".equals(way)) {
            d = ((d % 360f) + 360f) % 360f;
            if (d > 0) d -= 360f;
        } else if ("counter".equals(way)) d = ((d % 360f) + 360f) % 360f;
        else d = wrap180(d);
        return from + d;
    }

    /**
     * A hand's turn, in degrees counter-clockwise (as a layer's rotation): value / max of the sweep from
     * the start (dial degrees, clockwise from 12), less where the picture points. A sweep under a full
     * turn stops at its ends; a full one goes round (13 on a 12 clock is 1).
     */
    public static float handTurn(float value, float max, float start, float sweep, float points) {
        float f = max > 0 && !Float.isNaN(value) ? value / max : 0f;
        if (Math.abs(sweep) < 360f) f = Math.max(0f, Math.min(1f, f));
        float dial = start + f * sweep;
        return -(dial - points);
    }

    /**
     * The plane's matrix {a, b, c, d} in the visual's pixels with y down (x' = a·x + c·y, y' = b·x + d·y)
     * from the face's up (to 12) and right (to 3) vectors; null when they don't make a surface (a zero
     * vector, or both along one line).
     */
    public static float[] plane(float ux, float uy, float rx, float ry) {
        float len = (float) Math.hypot(ux, uy);
        if (len < 1e-3f) return null;
        // face right (1, 0) → r / len; face down (0, 1) → −u / len
        float a = rx / len, b = ry / len, c = -ux / len, d = -uy / len;
        if (Math.abs(a * d - b * c) < 1e-3f) return null;
        return new float[]{a, b, c, d};
    }

    /** The same matrix for y up (OpenGL): {a, b, c, d} with x' = a·x + c·y, y' = b·x + d·y. */
    public static float[] yUp(float[] m) {
        return m == null ? null : new float[]{m[0], -m[1], -m[2], m[3]};
    }
}
