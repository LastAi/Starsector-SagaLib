package lastai.sagalib.core;

/**
 * Timing of animated visuals (SagaLib 1.5, docs/FORMAT.md "Visuals"): which frame shows at a time,
 * where a frame sits in a sprite sheet, the pan/zoom of a still and the cross-fade of a slideshow.
 * Pure functions of the time since the visual appeared, so a paused or reopened dialog simply
 * continues from its own clock.
 */
public final class Anim {
    private Anim() {}

    /** The frame (0..count-1) at {@code t} seconds; {@code loop} false stops on the last frame, "pingpong" plays back and forth. */
    public static int frame(float t, float fps, int count, String loop) {
        if (count <= 1 || fps <= 0) return 0;
        int n = (int) Math.floor(Math.max(0f, t) * fps);
        if ("once".equals(loop)) return Math.min(n, count - 1);
        if ("pingpong".equals(loop)) {
            int period = 2 * (count - 1);
            int p = n % period;
            return p < count ? p : period - p;
        }
        return n % count;
    }

    /**
     * Where frame {@code f} of a sheet with {@code cols}×{@code rows} cells sits, as {x0, y0, x1, y1}
     * fractions of the image, cells read left to right from the top row (y grows downwards here).
     */
    public static float[] sheetCell(int f, int cols, int rows) {
        if (cols < 1) cols = 1;
        if (rows < 1) rows = 1;
        int c = f % cols, r = (f / cols) % rows;
        return new float[]{(float) c / cols, (float) r / rows, (float) (c + 1) / cols, (float) (r + 1) / rows};
    }

    /** How a dynamic layer changes when its memory does (docs/FORMAT.md "Dynamic visuals"). */
    public static final java.util.List<String> CHANGES = java.util.Arrays.asList("none", "fade", "flip", "slide");

    /**
     * A change at progress {@code p} (0..1): {old alpha, old width scale, new alpha, new width
     * scale, how much of the slide's offset is left (1 at the start, 0 at the end)}. "flip" squeezes
     * the old look to nothing and opens the new one from nothing (a card turning over); "slide"
     * brings the new one in from its offset, easing out, while the old fades; "fade" cross-fades.
     */
    public static float[] change(String kind, float p) {
        p = Math.max(0f, Math.min(1f, p));
        if ("flip".equals(kind)) {
            if (p < 0.5f) return new float[]{1f, 1f - 2f * p, 0f, 0f, 0f};
            return new float[]{0f, 0f, 1f, 2f * p - 1f, 0f};
        }
        if ("slide".equals(kind)) {
            float e = 1f - (1f - p) * (1f - p) * (1f - p);
            return new float[]{1f - p, 1f, Math.min(1f, p * 3f), 1f, 1f - e};
        }
        if ("fade".equals(kind)) return new float[]{1f - p, 1f, p, 1f, 0f};
        return new float[]{0f, 1f, 1f, 1f, 0f};
    }

    /** 0..1..0 over {@code seconds} (back and forth), for a slow pan or zoom that never jumps. */
    public static float pingPong(float t, float seconds) {
        if (seconds <= 0) return 0;
        float p = (Math.max(0f, t) % (2 * seconds)) / seconds;
        float x = p <= 1 ? p : 2 - p;
        return x * x * (3 - 2 * x); // smoothstep: eases at both ends
    }

    /**
     * A slideshow of {@code count} images, each held {@code hold} seconds then cross-faded over
     * {@code fade} seconds: {image, next image, mix 0..1 of the next one}. {@code once}: stops on the last.
     */
    public static float[] slide(float t, float hold, float fade, int count, boolean once) {
        if (count <= 1) return new float[]{0, 0, 0};
        if (hold < 0) hold = 0;
        if (fade < 0) fade = 0;
        float step = hold + fade;
        if (step <= 0) return new float[]{0, 0, 0};
        int n = (int) Math.floor(Math.max(0f, t) / step);
        if (once && n >= count - 1) return new float[]{count - 1, count - 1, 0};
        float in = Math.max(0f, t) - n * step;
        int a = n % count, b = (n + 1) % count;
        float mix = in <= hold || fade <= 0 ? 0 : (in - hold) / fade;
        return new float[]{a, b, Math.min(1f, mix)};
    }
}
