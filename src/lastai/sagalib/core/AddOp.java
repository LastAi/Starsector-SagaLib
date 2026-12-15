package lastai.sagalib.core;

import java.util.List;

/**
 * SagaLib 1.5 (Saga Forge #97, from the character card test: hearts went past 5 and below 0):
 * {@code SF_Add <key> <amount> [min <n>] [max <n>]} adds to a memory value and keeps it between the
 * limits. Rules alone have only {@code $x++} / {@code $x--} and no cap. An amount, min or max may be a
 * number or a memory key ({@code $global.hp_max}). Unset or not a number counts as 0. The value is
 * stored as a number the way rules.csv stores one (a float).
 */
public final class AddOp {
    private AddOp() {}

    /** The line, read: null when it can't be (a message in {@code why[0]}). */
    public static final class Call {
        public String key;
        public String amount;
        public String min;
        public String max;
    }

    public static Call parse(List<String> args, String[] why) {
        if (args.size() < 2) { why[0] = "needs a key and an amount"; return null; }
        Call c = new Call();
        c.key = args.get(0);
        if (!c.key.startsWith("$") || c.key.length() < 2) { why[0] = "\"" + c.key + "\" isn't a memory key"; return null; }
        c.amount = args.get(1);
        for (int i = 2; i < args.size(); i++) {
            String a = args.get(i);
            if (("min".equals(a) || "max".equals(a)) && i + 1 < args.size()) {
                if ("min".equals(a)) c.min = args.get(i + 1); else c.max = args.get(i + 1);
                i++;
            } else { why[0] = "\"" + a + "\" isn't min <n> or max <n>"; return null; }
        }
        return c;
    }

    /** A number, or a memory key's number; null when it is neither. */
    static Double read(Memory mem, String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.startsWith("$")) return Values.number(mem.get(t));
        return Values.number(t);
    }

    /** Runs it: the new value (also written). A limit that isn't a number is ignored. */
    public static float run(Memory mem, Call c) {
        Double now = Values.number(mem.get(c.key));
        Double by = read(mem, c.amount);
        double v = (now != null ? now : 0) + (by != null ? by : 0);
        Double lo = read(mem, c.min), hi = read(mem, c.max);
        if (hi != null && v > hi) v = hi;
        if (lo != null && v < lo) v = lo;
        float out = (float) v;
        mem.set(c.key, Float.valueOf(out));
        return out;
    }
}
