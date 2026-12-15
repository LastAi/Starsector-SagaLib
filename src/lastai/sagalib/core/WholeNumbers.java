package lastai.sagalib.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * SagaLib 1.5 (Saga Forge #97, in game 2026-12-01: "Hearts: 2.0"): rules.csv keeps numbers as floats,
 * so the game's own replacement prints a counter as "2.0". In the texts Saga Forge exports, a memory
 * key ({@code $global.x}, {@code $player.x}, ...) whose value is a whole number is written as the
 * number ("2") before the game fills the rest. Other values (2.5, text, unset) are left for the game.
 * Local keys without a memory prefix ($x) are left alone: they can't be told from vanilla's text tokens.
 */
public final class WholeNumbers {
    private WholeNumbers() {}

    /** $memory.key: a prefix, a dot, then a name; a dot ending a sentence isn't part of it. */
    private static final Pattern KEY = Pattern.compile("\\$[A-Za-z_][A-Za-z0-9_]*\\.[A-Za-z0-9_.]*[A-Za-z0-9_]");

    public static String fill(String text, Memory mem) {
        if (text == null || text.indexOf('$') < 0 || mem == null) return text;
        Matcher m = KEY.matcher(text);
        StringBuffer out = new StringBuffer();
        boolean any = false;
        while (m.find()) {
            String key = m.group();
            String whole = wholeOf(mem.get(key));
            m.appendReplacement(out, Matcher.quoteReplacement(whole != null ? whole : key));
            any |= whole != null;
        }
        if (!any) return text;
        m.appendTail(out);
        return out.toString();
    }

    /** "2" for 2.0f; null for anything that isn't a whole float or double. */
    static String wholeOf(Object v) {
        if (!(v instanceof Float) && !(v instanceof Double)) return null;
        double d = ((Number) v).doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d) || d != Math.rint(d) || Math.abs(d) >= 1e15) return null;
        return Long.toString((long) d);
    }
}
