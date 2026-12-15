package lastai.sagalib.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Illustration formats (SagaLib 1.5, docs/FORMAT.md "Visuals", mock-up
 * docs/mockups/illustration-formats.html): aspect ratios and where each goes, and where a layer of
 * a layered picture sits. Pure maths, so it is unit tested; the game layer (ui/VisualPanel) only
 * measures and draws.
 * <p>
 * What the game does (measured in game, 2026-11-28, 0.98a-RC8 at 1280 × 800): the visual panel
 * gives a custom panel exactly the size asked for, its top-left corner fixed at the picture
 * column's top-left; the picture column starts 10 px right of the text panel and moves with it
 * (the text panel's y offset moves both; a positive offset moves them up); the text panel and the
 * options are centred vertically, so a text panel n shorter moves its top down by n / 2. The game
 * doesn't clip what a custom panel draws to the panel. The visual panel is drawn after the text and
 * the options, so a picture can't go behind them (the mock-up's H, "backdrop", doesn't work).
 */
public final class Formats {
    private Formats() {}

    /** A standard .. strip = the mock-up's formats A .. G (H, backdrop, doesn't work in game). */
    public static final List<String> NAMES = Collections.unmodifiableList(Arrays.asList(
            "standard", "square", "portrait", "letterbox", "banner", "column", "strip", "free"));

    /** "free": any width × height, for visuals shown inside other visuals (a layer of type visual), cards and menus; not in the dialog's picture slot. */
    public static final String FREE = "free";

    public static final List<String> ANCHORS = Collections.unmodifiableList(Arrays.asList(
            "center", "top", "bottom", "left", "right", "topleft", "topright", "bottomleft", "bottomright"));

    /** Where a picture narrower than the column sits: centred, against the dialog's outer edge, or against the text. */
    public static final List<String> ALIGNS = Collections.unmodifiableList(Arrays.asList("center", "outer", "inner"));

    /** Where the text goes under a banner: in its own column (as usual), across the banner's width, or on the picture column's side. */
    public static final List<String> BANNER_TEXTS = Collections.unmodifiableList(Arrays.asList("column", "wide", "right"));

    /** SF_ClearText / a visual's clearText: keep the rule's own text, or clear it all. */
    public static final List<String> CLEAR_TEXTS = Collections.unmodifiableList(Arrays.asList("keep", "all"));

    /** The picture column's width (vanilla's illustration width) and the gap between the text and it. */
    public static final float COLUMN = 480f, GAP = 10f;

    /** Gap kept between the column format and the dialog's bottom. */
    public static final float MARGIN = 10f;

    public static boolean known(String format) { return NAMES.contains(format); }

    /** The format's own size {w, h} in UI pixels; 0 = worked out in game (the dialog's or the text's width or height). */
    public static float[] size(String format) {
        // 300 × 300 (decided 2026-11-29): a 512 × 512 file is then exactly the base illustration's pixel density
        if ("square".equals(format)) return new float[]{300, 300};
        if ("portrait".equals(format)) return new float[]{320, 480};
        if ("letterbox".equals(format)) return new float[]{480, 206};
        if ("banner".equals(format)) return new float[]{0, 300};
        if ("column".equals(format)) return new float[]{480, 0};
        if ("strip".equals(format)) return new float[]{0, 130};
        return new float[]{480, 300};
    }

    /**
     * Where the format goes: "visual" (the picture column, where vanilla shows illustrations),
     * "banner" (across the top of the dialog; the text moves down), "column" (the picture column's
     * whole height) or "text" (inline in the text, scrolls with it).
     */
    public static String place(String format) {
        if ("banner".equals(format) || "column".equals(format)) return format;
        if ("strip".equals(format)) return "text";
        return "visual";
    }

    /**
     * The size {w, h} to ask the visual panel for: the format's (or the visual's own) size for the
     * picture-column formats; the standard 480 × 300 slot for banner and column, which are drawn
     * outside their panel from the slot's position.
     */
    public static float[] panelSize(String format, float w, float h) {
        String place = place(format);
        if (!"visual".equals(place)) return new float[]{COLUMN, 300};
        float[] own = size(format);
        return new float[]{w > 0 ? w : own[0], h > 0 ? h : own[1]};
    }

    /** How much wider the text gets for {@code widenText}: the room a picture narrower than the column leaves. */
    public static float freedWidth(String format, float w) {
        if (!"visual".equals(place(format)) && !"column".equals(place(format))) return 0;
        float fw = w > 0 ? w : size(format)[0];
        return Math.max(0f, COLUMN - fw);
    }

    /**
     * The size {w, h} of a visual inline (in the text, a card, a menu): its own size, the format's,
     * or for sizes worked out in game the text's width ({@code textW}) and a sensible height. The
     * caller scales it down to fit.
     */
    public static float[] inlineSize(String format, float w, float h, float textW) {
        float[] own = size(format);
        float fw = w > 0 ? w : own[0] > 0 ? own[0] : Math.max(100f, textW);
        float fh = h > 0 ? h : own[1] > 0 ? own[1] : fw * 0.625f;
        if ("column".equals(format) && h <= 0) fh = fw * 1.5f;
        return new float[]{fw, fh};
    }

    /**
     * The dialog's bottom (y up), estimated from the screen height and the picture column's top: the
     * dialog is centred vertically, so its bottom is as far above the screen's bottom as its top is
     * below the screen's top. Used for the column format's height.
     */
    public static float dialogBottom(float screenH, float slotTop) {
        float bottom = screenH - slotTop;
        return bottom < slotTop ? bottom : 0f;
    }

    /**
     * Where a format is drawn {x, y, w, h} (y up). {@code slotX} / {@code slotTop}: the visual
     * panel's left edge and top (the picture column's top-left corner); {@code textW}: the text
     * panel's width; {@code bottom}: the dialog's bottom ({@link #dialogBottom}); {@code w}/{@code h}:
     * the visual's own size (0 = the format's); {@code align}: center, outer or inner for pictures
     * narrower than the column. Pictures hang from the column's top. A banner sits above the column
     * (the text and the column have moved down to make room, {@link LayoutMath#banner}) and spans the
     * text and the column.
     */
    public static float[] rect(String format, float slotX, float slotTop, float textW, float bottom, float w, float h, String align) {
        String place = place(format);
        if ("banner".equals(place)) {
            float bh = h > 0 ? h : size("banner")[1];
            float left = slotX - GAP - textW, right = slotX + COLUMN;
            float bw = w > 0 ? Math.min(w, right - left) : right - left;
            return new float[]{left + (right - left - bw) / 2f, slotTop + GAP, bw, bh};
        }
        if ("column".equals(place)) {
            float cw = w > 0 ? w : COLUMN, ch = h > 0 ? h : Math.max(100f, slotTop - (bottom + MARGIN));
            return new float[]{alignX(slotX, cw, align), slotTop - ch, cw, ch};
        }
        float[] own = size(format);
        float fw = w > 0 ? w : own[0], fh = h > 0 ? h : own[1];
        return new float[]{alignX(slotX, fw, align), slotTop - fh, fw, fh};
    }

    private static float alignX(float slotX, float w, String align) {
        if (w >= COLUMN || "inner".equals(align)) return slotX;
        if ("outer".equals(align)) return slotX + COLUMN - w;
        return slotX + (COLUMN - w) / 2f;
    }

    /**
     * A layer's rectangle {x0, y0, x1, y1} (screen, y up) in the box {x, y, w, h}: the layer's
     * {@code anchor} point sits at ({@code fx}, {@code fy}), fractions of the box from its top-left;
     * {@code lw}×{@code lh} is the layer's drawn size and ({@code dx}, {@code dy}) a shift in pixels
     * (parallax; y up).
     */
    public static float[] layerRect(String anchor, float fx, float fy, float lw, float lh, float[] box, float dx, float dy) {
        float ax = 0.5f, ay = 0.5f; // the anchor's place in the layer, from its top-left
        if (anchor != null) {
            if (anchor.contains("left")) ax = 0f;
            else if (anchor.contains("right")) ax = 1f;
            if (anchor.startsWith("top")) ay = 0f;
            else if (anchor.startsWith("bottom")) ay = 1f;
        }
        return layerRectAt(ax, ay, fx, fy, lw, lh, box, dx, dy);
    }

    /** As {@link #layerRect}, with the point of the layer placed at fx, fy given as fractions of it from its top-left (an origin, #97). */
    public static float[] layerRectAt(float ax, float ay, float fx, float fy, float lw, float lh, float[] box, float dx, float dy) {
        float px = box[0] + fx * box[2] + dx;
        float py = box[1] + box[3] - fy * box[3] + dy; // fy from the top
        float x0 = px - ax * lw;
        float y1 = py + ay * lh; // the layer's top
        return new float[]{x0, y1 - lh, x0 + lw, y1};
    }

    /** Eases {@code now} towards {@code target} (parallax follows the mouse smoothly, about a fifth of a second). */
    public static float ease(float now, float target, float amount) {
        float k = Math.min(1f, Math.max(0f, amount) * 6f);
        return now + (target - now) * k;
    }

    /** What the parallax follows: the mouse around the options, the mouse around the window's middle, or the mouse's movement. */
    public static final List<String> PARALLAX_MODES = Collections.unmodifiableList(Arrays.asList("options", "window", "motion"));

    /**
     * How the background moves against the layers: "camera" (default: the same way as the layers,
     * so the nearer a layer and the larger its {@code parallax}, the more it moves, as when the
     * viewer moves) or "pivot" (the other way, as if the eye turned around a point in the scene).
     */
    public static final List<String> PARALLAX_STYLES = Collections.unmodifiableList(Arrays.asList("camera", "pivot"));

    /**
     * The background's pan {x, y} (−1..1 of its parallax; see {@link Shapes#region}: a pan of +1
     * shows the image's right side, so the picture moves left) for the mouse's −1..1 position
     * (y up). Layers move with the mouse; "camera" moves the background with them, "pivot" against.
     */
    public static float[] backgroundPan(String style, float mouseX, float mouseY) {
        if ("pivot".equals(style)) return new float[]{mouseX, -mouseY};
        return new float[]{-mouseX, mouseY};
    }

    /**
     * Depth of field (experimental, task #96): the blur in pixels of something at {@code depth} (its
     * parallax: the larger, the nearer) with the focus at {@code focus}: {@code perUnit} pixels for
     * each unit away from it, at most {@code max}, times {@code weight} (0..1: the depth of field
     * fading in or out), plus the thing's own {@code extra} blur. No focus (NaN): only the extra.
     */
    public static float depthBlur(float focus, float depth, float perUnit, float max, float weight, float extra) {
        float b = Math.max(0f, extra);
        if (Float.isNaN(focus) || weight <= 0) return b;
        return b + Math.min(1f, weight) * Math.min(Math.max(0f, max), Math.max(0f, perUnit) * Math.abs(depth - focus));
    }

    /**
     * Depth of field following the mouse (task #96, the user's idea 2026-11-29): focus points at
     * mouse positions {@code xs} (−1..1, sorted) with their focus depths; at mouse position
     * {@code m} the blur of something at {@code depth} is cross-faded between the two neighbouring
     * points' blurs (not a focus sweeping through the depths between them: from the dock to the
     * officer the bar in between doesn't come into focus half-way). Outside the points: the nearest.
     */
    public static float followBlur(float m, float[] xs, float[] depths, float depth, float perUnit, float max) {
        int n = xs.length;
        if (n == 0) return 0f;
        if (n == 1 || m <= xs[0]) return depthBlur(depths[0], depth, perUnit, max, 1f, 0f);
        if (m >= xs[n - 1]) return depthBlur(depths[n - 1], depth, perUnit, max, 1f, 0f);
        for (int i = 0; i < n - 1; i++) {
            if (m > xs[i + 1]) continue;
            float span = xs[i + 1] - xs[i];
            float t = span <= 0 ? 1f : (m - xs[i]) / span;
            float a = depthBlur(depths[i], depth, perUnit, max, 1f, 0f), b = depthBlur(depths[i + 1], depth, perUnit, max, 1f, 0f);
            return a + (b - a) * t;
        }
        return depthBlur(depths[n - 1], depth, perUnit, max, 1f, 0f);
    }

    /** A value moving from {@code from} to {@code to} over {@code seconds}, eased in and out (smoothstep); {@code elapsed} since it started. */
    public static float glide(float from, float to, float elapsed, float seconds) {
        if (seconds <= 0 || elapsed >= seconds) return to;
        if (elapsed <= 0) return from;
        float t = elapsed / seconds;
        return from + (to - from) * t * t * (3f - 2f * t);
    }

    /** How far the options reach below {@link #dialogBottom} (measured in game: the window's bottom is about 90 below it) and where their middle is. */
    public static final float WINDOW_BELOW = 90f, OPTIONS_MID = 35f;

    /**
     * The parallax's zone in the dialog window {restX, restY, reachLeft, reachRight, reachUp,
     * reachDown} (UI pixels, y up): with the mouse on the rest point the scene sits centred; at the
     * reach in a direction it is shifted fully that way. {@code left}/{@code right}: the text's left
     * edge and the picture column's outer edge; {@code top}: the picture's top; {@code bottom}:
     * {@link #dialogBottom}. Mode "options" rests on the middle of the options (under the text,
     * where the player's mouse mostly is) and reaches each edge of the window; "window" rests on the
     * window's middle (found in game 2026-11-28: measured from the picture's centre, the zone sat
     * off to the right, away from the options).
     */
    public static float[] parallaxZone(String mode, float left, float right, float top, float bottom, float textW) {
        float floor = bottom - WINDOW_BELOW;
        float rx, ry;
        if ("window".equals(mode)) {
            rx = (left + right) / 2f;
            ry = (top + floor) / 2f;
        } else {
            rx = left + textW / 2f;
            ry = bottom + OPTIONS_MID;
        }
        return new float[]{rx, ry, Math.max(100f, rx - left), Math.max(100f, right - rx),
                Math.max(100f, top - ry), Math.max(100f, ry - floor)};
    }

    /** The mouse's position −1..1 on one axis from {@code rest}: −1 at {@code reachNeg} below/left, +1 at {@code reachPos} above/right, capped beyond. */
    public static float mouseAxis(float mouse, float rest, float reachNeg, float reachPos) {
        float d = mouse - rest;
        float r = d < 0 ? reachNeg : reachPos;
        if (r <= 0) return 0;
        return Shapes.clamp(d / r, -1f, 1f);
    }

    /** How strongly mouse movement pushes the scene in mode "motion": moving the mouse {@code reach} / this pixels shifts it fully. */
    public static final float MOTION_GAIN = 2f;

    /**
     * Mode "motion": the scene's shift −1..1 on one axis after the mouse moved {@code delta} UI
     * pixels; it drifts back to the middle, halving every {@code returnSeconds} (0 = no drift).
     */
    public static float motion(float now, float delta, float reach, float amount, float returnSeconds) {
        float v = now + (reach > 0 ? MOTION_GAIN * delta / reach : 0f);
        if (returnSeconds > 0) v *= (float) Math.pow(0.5, Math.max(0f, amount) / returnSeconds);
        return Shapes.clamp(v, -1f, 1f);
    }
}
