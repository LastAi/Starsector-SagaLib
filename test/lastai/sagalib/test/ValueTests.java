package lastai.sagalib.test;

import lastai.sagalib.core.Values;

/** Values: the literal/truthy/compare/print rules shared with Saga Forge's engine. */
public final class ValueTests {
    public static void literals() {
        T.eq(Boolean.TRUE, Values.literal("true"), "true");
        T.eq(Boolean.FALSE, Values.literal(" false "), "false");
        T.eq(2f, Values.literal("2"), "number");
        T.eq(-1.5f, Values.literal("-1.5"), "negative");
        T.eq("abc", Values.literal("\"abc\""), "quotes removed");
        T.eq("1e3", Values.literal("1e3"), "only plain numbers are numbers");
        T.eq("", Values.literal(""), "empty");
    }

    public static void truthy() {
        T.no(Values.truthy(null), "unset");
        T.no(Values.truthy(false), "false");
        T.no(Values.truthy(0f), "0");
        T.no(Values.truthy(""), "empty");
        T.no(Values.truthy("false"), "\"false\"");
        T.yes(Values.truthy("x"), "text");
        T.yes(Values.truthy(2f), "2");
        T.yes(Values.truthy(true), "true");
    }

    public static void printing() {
        T.eq("1", Values.str(1f), "1.0 prints as 1");
        T.eq("1.5", Values.str(1.5f), "1.5");
        T.eq("true", Values.str(true), "bool");
        T.eq("undefined", Values.str(null), "unset prints as JS does");
        T.eq("abc", Values.str("abc"), "text");
    }

    public static void comparing() {
        T.yes(Values.compare(2f, "==", "2"), "number vs numeric text");
        T.yes(Values.compare("2.0", "==", 2f), "2.0 == 2");
        T.yes(Values.compare("abc", "==", "abc"), "text");
        T.no(Values.compare("abc", "==", "abd"), "text differs");
        T.yes(Values.compare(null, "==", false), "unset == false");
        T.yes(Values.compare(null, "==", "false"), "unset == \"false\"");
        T.yes(Values.compare(null, "!=", "x"), "unset != x");
        T.yes(Values.compare(true, "==", "true"), "bool == \"true\"");
        T.yes(Values.compare(5f, ">", 3f), ">");
        T.no(Values.compare("a", ">", 3f), "> needs numbers");
        T.yes(Values.compare(3f, ">=", "3"), ">=");
        T.yes(Values.compare(-1f, "<", 0f), "<");
        T.yes(Values.compare(0f, "<=", 0f), "<=");
        T.no(Values.compare(1f, "~", 1f), "unknown operator");
    }

    /** 1.5 SF_Add: add and keep between limits (the character card's hearts went past 5 and below 0). */
    public static void adding() {
        lastai.sagalib.core.MapMemory m = new lastai.sagalib.core.MapMemory();
        String[] why = new String[1];
        lastai.sagalib.core.AddOp.Call up = lastai.sagalib.core.AddOp.parse(java.util.Arrays.asList("$global.hp", "2", "min", "0", "max", "$global.hp_max"), why);
        m.set("$global.hp_max", 5f);
        T.eq(2f, lastai.sagalib.core.AddOp.run(m, up), "unset counts as 0");
        lastai.sagalib.core.AddOp.run(m, up);
        T.eq(5f, lastai.sagalib.core.AddOp.run(m, up), "capped by a key's max");
        T.eq(5f, m.get("$global.hp"), "written as a number");
        lastai.sagalib.core.AddOp.Call down = lastai.sagalib.core.AddOp.parse(java.util.Arrays.asList("$global.hp", "-9", "min", "0"), why);
        T.eq(0f, lastai.sagalib.core.AddOp.run(m, down), "kept at min");
        lastai.sagalib.core.AddOp.Call free = lastai.sagalib.core.AddOp.parse(java.util.Arrays.asList("$x", "-1.5"), why);
        T.eq(-1.5f, lastai.sagalib.core.AddOp.run(m, free), "no limits");
        T.yes(lastai.sagalib.core.AddOp.parse(java.util.Arrays.asList("x", "1"), why) == null, "not a key");
        T.yes(lastai.sagalib.core.AddOp.parse(java.util.Arrays.asList("$x", "1", "top", "3"), why) == null && why[0].contains("top"), "unknown word");
    }

    /** In game 2026-12-01: "Hearts: 2.0". A whole number in memory reads "2" in exported texts. */
    public static void wholeNumbers() {
        lastai.sagalib.core.MapMemory m = new lastai.sagalib.core.MapMemory();
        m.set("$global.edi_97_hearts", 2f);
        m.set("$global.half", 2.5f);
        m.set("$player.title", "Captain");
        String in = "Hearts: $global.edi_97_hearts. Half: $global.half, $player.title $playerName, unset $global.none.";
        T.eq("Hearts: 2. Half: $global.half, $player.title $playerName, unset $global.none.", lastai.sagalib.core.WholeNumbers.fill(in, m), "only whole floats; the sentence's dot stays");
        T.eq("no tokens", lastai.sagalib.core.WholeNumbers.fill("no tokens", m), "no $ in the text");
        m.set("$global.neg", -3f);
        T.eq("-3 left", lastai.sagalib.core.WholeNumbers.fill("$global.neg left", m), "negative");
    }
}
