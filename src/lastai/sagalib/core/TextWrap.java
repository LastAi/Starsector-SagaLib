package lastai.sagalib.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Card text laid out by SagaLib itself (Saga Forge task #99, in game 2026-12-04): the game's labels
 * place a multi-line paragraph as one block ({@code setAlignment} moves the block within the label;
 * every line starts at the block's left edge), and a paragraph in a tooltip wraps about 10 px inside
 * each side. So card titles are wrapped here with the game's own font measure and drawn one label a
 * line, each aligned on its own. The lines always start at the top of their room (a title too long runs
 * down past it): the user dropped middle and bottom after in-game test 99 (e) run 3, so every title in
 * a row starts on the same line.
 */
public final class TextWrap {
    private TextWrap() {}

    /** A line's width in the font it is drawn in (LabelAPI.computeTextWidth in game). */
    public interface Measure { float width(String s); }

    public static final List<String> ALIGNS = java.util.Arrays.asList("left", "center", "right");

    /** Word-wraps at spaces to lines no wider than {@code width}; a word wider than that gets a line of its own; "\n" breaks. */
    public static List<String> wrap(String text, float width, Measure m) {
        List<String> out = new ArrayList<String>();
        if (text == null) return out;
        for (String hard : text.split("\n", -1)) {
            String line = "";
            for (String w : hard.trim().split(" +")) {
                if (w.isEmpty()) continue;
                String cand = line.isEmpty() ? w : line + " " + w;
                if (line.isEmpty() || m.width(cand) <= width) line = cand;
                else { out.add(line); line = w; }
            }
            out.add(line);
        }
        return out;
    }

    /** Where a line of width {@code lineW} starts in a box {@code boxW} wide: left, center or right. */
    public static float lineX(String align, float lineW, float boxW) {
        if ("left".equals(align)) return 0f;
        if ("right".equals(align)) return boxW - lineW;
        return (boxW - lineW) / 2f;
    }

}
