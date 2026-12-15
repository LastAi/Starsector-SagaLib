package lastai.sagalib.core;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dynamic visuals (SagaLib 1.5, docs/FORMAT.md "Dynamic visuals"): memory values in a text layer's
 * text and in image references, written {@code {$key}} or {@code {$key:format}}. A key is read as
 * rules.csv reads it ({@code $global.x}, {@code $player.x}, or a local {@code $x}); an unset key gives
 * an empty text. Formats: {@code number} (12,000), {@code credits} (12,000¢), {@code int} (rounded),
 * {@code percent} (0.25 → 25%), {@code upper}, {@code lower}. The game's own tokens ($playerName, ...)
 * are filled afterwards by the game (text layers only).
 */
public final class Tokens {
    private Tokens() {}

    public static final java.util.List<String> FORMATS = java.util.Arrays.asList("number", "credits", "int", "percent", "upper", "lower");
    private static final Pattern TOKEN = Pattern.compile("\\{(\\$[A-Za-z0-9_.]+)(?::([A-Za-z]+))?\\}");

    /** True when the text has a {$key} token (it changes with memory). */
    public static boolean has(String s) {
        return s != null && s.indexOf('{') >= 0 && TOKEN.matcher(s).find();
    }

    /** The memory keys a text reads. */
    public static java.util.List<String> keys(String s) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (s == null) return out;
        Matcher m = TOKEN.matcher(s);
        while (m.find()) out.add(m.group(1));
        return out;
    }

    /** Formats named in the text that aren't known (for the loader's errors). */
    public static java.util.List<String> badFormats(String s) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (s == null) return out;
        Matcher m = TOKEN.matcher(s);
        while (m.find()) if (m.group(2) != null && !FORMATS.contains(m.group(2))) out.add(m.group(2));
        return out;
    }

    /** The text with every {$key[:format]} filled from memory (unset: empty). */
    public static String fill(String s, Memory mem) {
        if (!has(s)) return s;
        Matcher m = TOKEN.matcher(s);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            Object v = mem == null ? null : mem.get(m.group(1));
            m.appendReplacement(out, Matcher.quoteReplacement(format(v, m.group(2))));
        }
        m.appendTail(out);
        return out.toString();
    }

    /** A value as text in a format (null format: as rules.csv prints it). */
    public static String format(Object v, String fmt) {
        if (v == null) return "";
        Double d = Values.number(v);
        if ("number".equals(fmt)) return d == null ? Values.str(v) : grouped(d);
        if ("credits".equals(fmt)) return d == null ? Values.str(v) : grouped(d) + "¢";
        if ("int".equals(fmt)) return d == null ? Values.str(v) : Long.toString(Math.round(d));
        if ("percent".equals(fmt)) return d == null ? Values.str(v) : Math.round(d * 100) + "%";
        if ("upper".equals(fmt)) return Values.str(v).toUpperCase(java.util.Locale.ROOT);
        if ("lower".equals(fmt)) return Values.str(v).toLowerCase(java.util.Locale.ROOT);
        return Values.str(v);
    }

    /** A whole number with thousands separators: 12345.6 → "12,346", -1500 → "-1,500". */
    public static String grouped(double d) {
        long n = Math.round(d);
        String s = Long.toString(Math.abs(n));
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i > 0 && (s.length() - i) % 3 == 0) b.append(',');
            b.append(s.charAt(i));
        }
        return (n < 0 ? "-" : "") + b;
    }
}
