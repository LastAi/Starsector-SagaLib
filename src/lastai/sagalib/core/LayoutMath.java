package lastai.sagalib.core;

/**
 * Sizes of SF_Layout (SagaLib 1.5): a value is absolute ("600"), relative to the dialog's own
 * default ("more300", "less100" or "-100", "x1.5"), or "same" (leave it as it is now). The
 * defaults are what the dialog had before the first SF_Layout, so presets work at any screen size
 * and UI scale.
 * <p>
 * Words, not signs: the game's rule tokenizer (Misc.tokenize) makes every unquoted = &lt; &gt; ! +
 * an operator, and a command line with an operator fails while the rules load (a - right before a
 * digit is a negative number and is fine). Quoted, "+300" and "=" are read too.
 */
public final class LayoutMath {
    private LayoutMath() {}

    /** The new value for {@code spec}; null when the spec can't be read. */
    public static Float value(String spec, float now, float base) {
        if (spec == null) return null;
        String s = spec.trim().toLowerCase(java.util.Locale.ROOT);
        if (s.isEmpty() || "=".equals(s) || "same".equals(s)) return now;
        if ("base".equals(s)) return base;
        try {
            if (s.startsWith("more")) return base + Float.parseFloat(s.substring(4));
            if (s.startsWith("less")) return base - Float.parseFloat(s.substring(4));
            if (s.startsWith("+")) return base + Float.parseFloat(s.substring(1));
            if (s.startsWith("-")) return base - Float.parseFloat(s.substring(1));
            if (s.startsWith("x") || s.startsWith("*")) return base * Float.parseFloat(s.substring(1));
            return Float.parseFloat(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * The presets as {width, height, xOffset, yOffset} specs, and whether the visual panel shows:
     * "wide" (no picture, the text takes its room), "focus" (no picture, the text in the middle, for
     * a letter or a log), "tall" (more lines of text above the options), "cinema" (the picture in
     * front, a short band of text). Null for an unknown preset.
     * <p>
     * A preset is a whole layout: every part is relative to the default ("base", not "same"), so
     * presets can follow each other (run 15: "same" kept the last preset's offset and picture). A
     * wider text panel grows to the left (see {@link #widen}), so "wide" moves the x offset by the
     * same amount and the text keeps its left edge, running into the picture's room (run 15: it
     * grew 500 off the left of the screen).
     */
    public static String[] preset(String name) { return preset(name, 1080f); }

    /**
     * {@link #preset(String)} for a screen {@code screenH} high. "tall" (task #98, in game 2026-12-03)
     * grows upward only, into the room above the dialog: the panel grows by u (its top up u / 2 and
     * the options down u / 2, as the game keeps it centred) and the y offset moves everything up u / 2,
     * so the options stay where the game puts them. u is 150 where there is room (900 high and up) and
     * less on smaller screens ({@link #tallGrowth}); centred +150 pushed a 7-option list off a
     * 1280 x 800 screen.
     */
    public static String[] preset(String name, float screenH) {
        int d = Math.round(Formats.COLUMN + Formats.GAP);
        if ("wide".equals(name)) return new String[]{"more" + d, "base", "more" + d, "base", "hide"};
        if ("focus".equals(name)) return new String[]{"x1.1", "base", "more250", "base", "hide"};
        if ("tall".equals(name)) {
            int u = tallGrowth(screenH);
            return new String[]{"base", "more" + u, "base", "more" + Math.round(u / 2f), "show"};
        }
        if ("cinema".equals(name)) return new String[]{"base", "x0.6", "base", "base", "show"};
        return null;
    }

    /**
     * The x offset that keeps a text panel of width {@code w} centred where the default one was
     * (it grows by half on each side): SF_Layout text without an x. In game a wider panel grows to
     * the left, so the offset moves right by half the extra width.
     */
    public static float centredX(float w, float baseW, float baseX) {
        return baseX + (w - baseW) / 2f;
    }

    /**
     * Room above the text for a banner {@code bannerH} high (format banner). In game (2026-11-28)
     * the text panel and the options are centred vertically and the picture column moves with the
     * text: a text panel d shorter moves its top down by d / 2, and a y offset of -d / 2 moves
     * everything down by d / 2 more. So the text's top (and the picture column) go down by d = the
     * banner plus a gap, and the options stay where they were.
     */
    /**
     * The room between the screen's top and the default text panel's top: the dialog (the picture
     * column's 300 and the room around it, 560 in all) is centred vertically. Logged in game
     * (2026-12-03): 104 at 768 high, 120 at 800, 170 at 900, 260 at 1080.
     */
    public static float roomAbove(float screenH) {
        return Math.max(0f, (screenH - 560f) / 2f);
    }

    /** How much taller "tall" makes the text: up to 150, keeping 20 clear below the screen's top. */
    public static int tallGrowth(float screenH) {
        return Math.round(Math.max(0f, Math.min(150f, roomAbove(screenH) - 20f)));
    }

    public static String[] banner(float bannerH) {
        int d = Math.round(bannerH + 10f);
        return new String[]{"same", "less" + d, "same", "less" + Math.round(d / 2f), "show"};
    }

    /**
     * The text panel {@code by} wider for {@code widenText}, keeping its left edge. In game
     * (2026-11-28) a wider text panel keeps its right edge and the picture column where they are and
     * grows to the left, so the x offset moves everything right by the same amount: the text keeps
     * its left edge and the picture column moves out by {@code by}.
     */
    /**
     * The text under a banner ({@link Formats#BANNER_TEXTS}): "wide" = the text across the banner's
     * whole width (the picture column's width and gap more, keeping its left edge, see {@link #widen});
     * "right" = the text moved over to the picture column's side; "column" = no change (null).
     */
    public static String[] bannerText(String where) {
        int d = Math.round(Formats.COLUMN + Formats.GAP);
        if ("wide".equals(where)) return widen(d);
        if ("right".equals(where)) return new String[]{"same", "same", "more" + d, "same", null};
        return null;
    }

    public static String[] widen(float by) {
        int d = Math.round(by);
        return new String[]{"more" + d, "same", "more" + d, "same", null};
    }
}
