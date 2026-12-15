package lastai.sagalib.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc.Token;
import lastai.sagalib.SagaLog;
import lastai.sagalib.core.LayoutMath;
import lastai.sagalib.game.SagaCommand;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * SF_Layout (SagaLib 1.5): the dialog's stage layout, through the dialog's own setters
 * (setTextWidth/Height, setXOffset/YOffset, hide/showVisualPanel) as other mods use them. Changes
 * last until {@code SF_Layout default} or the end of the dialog (each dialog starts with the
 * game's layout).
 * <pre>
 *   SF_Layout default                      the game's layout again (as before the first SF_Layout)
 *   SF_Layout wide|focus|tall|cinema       presets (docs/FORMAT.md "Layouts")
 *   SF_Layout banner [&lt;height&gt;]           room above the text for a banner picture (SF_Visual does this for format banner)
 *   SF_Layout text &lt;w&gt; &lt;h&gt; [&lt;x&gt; &lt;y&gt;]     size and offset; more300, less50 (or -50), x1.5 are relative to the default,
 *                                          same keeps the current value, base is the default's; without x the panel stays centred
 *   SF_Layout novisual|visual|notext|showtext
 *   SF_Layout font insignia|orbitron|victor|small|large   the font of the text that follows
 *   SF_Layout static                       the comm-link static flicker
 * </pre>
 */
public class SF_Layout extends SagaCommand {
    /** The game's layout of each open dialog, read before the first change. */
    private static final Map<InteractionDialogAPI, float[]> DEFAULTS = new WeakHashMap<InteractionDialogAPI, float[]>();

    @Override
    protected int minArgs() { return 1; }

    @Override
    protected String usage() { return "default|wide|focus|tall|cinema|banner [h]|text <w> <h> [<x> <y>]|novisual|visual|notext|showtext|font <name>|static"; }

    /** The dialog's default layout {text w, text h, x offset, y offset} if SF_Layout changed it, else null (it is the game's own). */
    public static float[] knownDefaults(InteractionDialogAPI d) {
        float[] f = DEFAULTS.get(d);
        return f == null ? null : f.clone();
    }

    static float[] defaults(InteractionDialogAPI d) {
        float[] f = DEFAULTS.get(d);
        if (f == null) {
            f = new float[]{d.getTextWidth(), d.getTextHeight(), d.getXOffset(), d.getYOffset()};
            DEFAULTS.put(d, f);
            SagaLog.info("SF_Layout: the dialog's default text panel is " + f[0] + " x " + f[1] + " at offset " + f[2] + ", " + f[3]);
        }
        return f;
    }

    @Override
    protected boolean run(String ruleId, InteractionDialogAPI dialog, List<String> args, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        String what = args.get(0);
        if ("default".equals(what)) {
            float[] f = DEFAULTS.get(dialog);
            if (f != null) set(dialog, f[0], f[1], f[2], f[3]);
            // only if SagaLib hid it: showVisualPanel resizes the picture on screen (Test 101)
            lastai.sagalib.ui.Placement.showIfHidden(dialog);
            dialog.showTextPanel();
            dialog.getTextPanel().setFontInsignia();
            return true;
        }
        if ("novisual".equals(what)) { lastai.sagalib.ui.Placement.hide(dialog); return true; }
        if ("visual".equals(what)) { lastai.sagalib.ui.Placement.showIfHidden(dialog); return true; }
        if ("notext".equals(what)) { dialog.hideTextPanel(); return true; }
        if ("showtext".equals(what)) { dialog.showTextPanel(); return true; }
        if ("static".equals(what)) { dialog.flickerStatic(0.1f, 0.1f); return true; }
        if ("font".equals(what)) return font(ruleId, dialog.getTextPanel(), args.size() > 1 ? args.get(1) : "");
        String[] spec;
        if ("text".equals(what)) {
            if (args.size() < 3) {
                SagaLog.error("SF_Layout text in rule " + ruleId + ": needs <width> <height> [<x> <y>]");
                return false;
            }
            // without an x the panel stays centred where the default one was (run 15: a wider
            // panel grew 300 to the left, off the screen); without a y, the default's
            spec = new String[]{args.get(1), args.get(2), args.size() > 3 ? args.get(3) : "centre", args.size() > 4 ? args.get(4) : "base", null};
        } else if ("banner".equals(what)) {
            Float bh = LayoutMath.value(args.size() > 1 ? args.get(1) : "300", 300, 300);
            if (bh == null) {
                SagaLog.error("SF_Layout banner in rule " + ruleId + ": the height is a number (got " + args.get(1) + ")");
                return false;
            }
            spec = LayoutMath.banner(bh);
        } else spec = LayoutMath.preset(what, com.fs.starfarer.api.Global.getSettings().getScreenHeight());
        if (spec == null) {
            SagaLog.error("SF_Layout in rule " + ruleId + ": unknown layout \"" + what + "\" (" + usage() + ")");
            return false;
        }
        return apply(ruleId, dialog, spec);
    }

    /** Applies a layout spec {w, h, x, y, visual panel "hide"/"show"/null} (LayoutMath values). */
    public static boolean apply(String ruleId, InteractionDialogAPI dialog, String[] spec) {
        float[] base = defaults(dialog);
        Float w = LayoutMath.value(spec[0], dialog.getTextWidth(), base[0]);
        Float h = LayoutMath.value(spec[1], dialog.getTextHeight(), base[1]);
        Float x = "centre".equals(spec[2]) && w != null ? (Float) LayoutMath.centredX(Math.max(200f, w), base[0], base[2])
                : LayoutMath.value(spec[2], dialog.getXOffset(), base[2]);
        Float y = LayoutMath.value(spec[3], dialog.getYOffset(), base[3]);
        if (w == null || h == null || x == null || y == null) {
            SagaLog.error("SF_Layout in rule " + ruleId + ": sizes are numbers, +n, -n, xn or = (got " + java.util.Arrays.toString(spec) + ")");
            return false;
        }
        set(dialog, Math.max(200f, w), Math.max(100f, h), x, y);
        if ("hide".equals(spec[4])) lastai.sagalib.ui.Placement.hide(dialog);
        else if ("show".equals(spec[4])) lastai.sagalib.ui.Placement.showIfHidden(dialog);
        return true;
    }

    static void set(InteractionDialogAPI d, float w, float h, float x, float y) {
        d.setTextWidth(w);
        d.setTextHeight(h);
        d.setXOffset(x);
        d.setYOffset(y);
        d.getTextPanel().updateSize();
        // the rule's text came before this resize: scroll to its end at the new size
        lastai.sagalib.game.TextScroll.toEnd(d.getTextPanel());
    }

    private boolean font(String ruleId, TextPanelAPI text, String name) {
        if ("insignia".equals(name)) text.setFontInsignia();
        else if ("orbitron".equals(name)) text.setFontOrbitron();
        else if ("victor".equals(name)) text.setFontVictor();
        else if ("small".equals(name)) text.setFontSmallInsignia();
        else if ("large".equals(name)) text.setFontOrbitronUnnecessarilyLarge();
        else {
            SagaLog.error("SF_Layout font in rule " + ruleId + ": unknown font \"" + name + "\" (insignia, orbitron, victor, small, large)");
            return false;
        }
        return true;
    }
}
