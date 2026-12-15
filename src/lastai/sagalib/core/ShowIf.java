package lastai.sagalib.core;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A layer's {@code show} conditions (SagaLib 1.5 dynamic visuals): every one must hold for the layer
 * to show. The forms of rules.csv's memory conditions, nothing more: {@code $key} (set and true),
 * {@code !$key} (unset or false), {@code $key <op> value} with == != &lt; &gt; &lt;= &gt;= (value: a
 * literal, or another {@code $key}). No "or" and no brackets: a plugin or rule sets a flag for those.
 * Compared as {@link Values#compare} does, the same as Saga Forge's rules engine.
 */
public final class ShowIf {
    private ShowIf() {}

    private static final Pattern FORM = Pattern.compile("^\\s*(!?)\\s*(\\$[A-Za-z0-9_.]+)\\s*(?:(==|!=|>=|<=|>|<)\\s*(.+?))?\\s*$");

    /** Null when the condition is well formed, else what is wrong with it. */
    public static String problem(String c) {
        Matcher m = FORM.matcher(c == null ? "" : c);
        if (!m.matches()) return "should be $key, !$key or $key <op> value (op: == != < > <= >=), not \"" + c + "\"";
        if ("!".equals(m.group(1)) && m.group(3) != null) return "\"!\" goes only before a bare $key (write $key == false or use !=): \"" + c + "\"";
        return null;
    }

    /** True when every condition holds (an empty list: always). A malformed one counts as false. */
    public static boolean all(List<String> conds, Memory mem) {
        if (conds == null) return true;
        for (String c : conds) if (!one(c, mem)) return false;
        return true;
    }

    public static boolean one(String c, Memory mem) {
        Matcher m = FORM.matcher(c == null ? "" : c);
        if (!m.matches()) return false;
        Object a = mem == null ? null : mem.get(m.group(2));
        if (m.group(3) == null) return "!".equals(m.group(1)) != Values.truthy(a);
        String rhs = m.group(4).trim();
        Object b = rhs.startsWith("$") ? (mem == null ? null : mem.get(rhs)) : Values.literal(rhs);
        return Values.compare(a, m.group(3), b);
    }

    /** The memory keys the conditions read (to know when to look again). */
    public static java.util.List<String> keys(List<String> conds) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (conds == null) return out;
        for (String c : conds) {
            Matcher m = FORM.matcher(c == null ? "" : c);
            if (!m.matches()) continue;
            out.add(m.group(2));
            if (m.group(4) != null && m.group(4).trim().startsWith("$")) out.add(m.group(4).trim());
        }
        return out;
    }
}
