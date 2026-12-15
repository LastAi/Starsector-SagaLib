package lastai.sagalib.core;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * The memory a nested visual reads (SagaLib 1.5, docs/FORMAT.md "Nested visuals"): its parent's,
 * plus the args the parent's layer passes, read as {@code $arg.<name>}. An arg's value is
 * <ul>
 * <li>a memory key ({@code "$global.ctl_n1_chips"}): read through, so it follows memory;</li>
 * <li>a text with {@code {$key}} tokens: filled from the parent's memory;</li>
 * <li>anything else: a literal (a number, true/false, a text).</li>
 * </ul>
 * Every other key is the parent's. A nested visual only reads memory: writes go to the parent's.
 */
public final class ArgMemory implements Memory {
    private static final Pattern KEY = Pattern.compile("^\\$[A-Za-z0-9_.]+$");
    public static final String PREFIX = "$arg.";

    private final Memory parent;
    private final Map<String, String> args;

    public ArgMemory(Memory parent, Map<String, String> args) {
        this.parent = parent;
        this.args = args;
    }

    @Override
    public Object get(String key) {
        if (key == null || !key.startsWith(PREFIX)) return parent == null ? null : parent.get(key);
        String raw = args == null ? null : args.get(key.substring(PREFIX.length()));
        if (raw == null) return null;
        String t = raw.trim();
        if (KEY.matcher(t).matches()) return parent == null ? null : parent.get(t);
        if (Tokens.has(t)) return Values.literal(Tokens.fill(t, parent));
        return Values.literal(t);
    }

    @Override
    public void set(String key, Object value) {
        if (parent != null && (key == null || !key.startsWith(PREFIX))) parent.set(key, value);
    }

    @Override
    public void unset(String key) {
        if (parent != null && (key == null || !key.startsWith(PREFIX))) parent.unset(key);
    }
}
