package lastai.sagalib.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc.Token;
import lastai.sagalib.SagaLog;
import lastai.sagalib.core.Formats;
import lastai.sagalib.core.LayoutMath;
import lastai.sagalib.game.Saga;
import lastai.sagalib.game.SagaCommand;
import lastai.sagalib.model.VisualsDef;
import lastai.sagalib.ui.Placement;
import lastai.sagalib.ui.VisualPanel;

import java.util.List;
import java.util.Map;

/**
 * SF_Visual &lt;visual&gt; [visual|text] (SagaLib 1.5): shows a named visual of the visuals files
 * (docs/FORMAT.md "Visuals"): an illustration in a format (standard, square, portrait, letterbox,
 * banner, column, strip), with its frame, layers and animations. Where it goes follows the
 * format (strip: in the text; the others: the visual panel); "text" puts any format inline in the
 * text (the same as SF_Show visual &lt;visual&gt;), "visual" in the visual panel. In the visual
 * panel, vanilla's ShowImageVisual, ShowPersonVisual and the like replace it as usual. A banner
 * moves the text down (SF_Layout banner), and {@code widenText} widens the text into the room a
 * narrower picture leaves; SF_Layout default puts either back.
 * <p>
 * {@code SF_Visual restore} (Saga Forge #99): the picture the dialog had before SagaLib's first
 * visual or cards in the visual panel (saved then with saveCurrentVisual, as vanilla's bar events
 * do), for the way out to the place's menu. "restore" is not a visual's id.
 * <p>
 * {@code SF_Visual save} (shared plugins, Test 101): saves the place's picture now, before the
 * conversation first shows a picture of its own (a vanilla ShowImageVisual), so restore puts the
 * place's back rather than the conversation's. Does nothing once saved (until restore).
 */
public class SF_Visual extends SagaCommand {
    @Override
    protected int minArgs() { return 1; }

    @Override
    protected String usage() { return "<visual> [visual|text] [restart] | save | restore"; }

    @Override
    protected boolean run(String ruleId, InteractionDialogAPI dialog, List<String> args, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        if (args.size() == 1 && "save".equals(args.get(0))) {
            Placement.save(dialog);
            return true;
        }
        if (args.size() == 1 && "restore".equals(args.get(0))) {
            // the picture the dialog had before SagaLib's first visual (or cards) in its visual panel
            if (!Placement.restore(dialog) && com.fs.starfarer.api.Global.getSettings().isDevMode())
                SagaLog.info("SF_Visual restore in rule " + ruleId + ": SagaLib showed nothing in the visual panel; left as it is");
            return true;
        }
        String where = null;
        boolean restart = false;
        for (int i = 1; i < args.size(); i++) {
            String a = args.get(i);
            if ("restart".equals(a)) restart = true;
            else if (where == null && ("text".equals(a) || "visual".equals(a))) where = a;
            else {
                SagaLog.error("SF_Visual in rule " + ruleId + ": after the visual come visual or text, and restart; not \"" + a + "\"");
                return false;
            }
        }
        return show(ruleId, dialog, args.get(0), where, restart);
    }

    static boolean show(String ruleId, InteractionDialogAPI dialog, String id, String where) { return show(ruleId, dialog, id, where, true); }

    /**
     * {@code where}: "text", "visual" or null (the format's own place). Task #98: in the visual
     * panel, a visual already on screen there is kept (its clock, layer swaps, focus and gliding
     * hands go on; no clearText, it doesn't appear again) unless {@code restart}; its layout (banner,
     * bannerText, widenText) is set again, so an SF_Layout default before it can't leave the text
     * misplaced. In the text a visual is always a new one.
     */
    static boolean show(String ruleId, InteractionDialogAPI dialog, String id, String where, boolean restart) {
        VisualsDef.Visual v = Saga.content() == null ? null : Saga.content().visuals.get(id);
        if (v == null) {
            SagaLog.error("SF_Visual in rule " + ruleId + ": unknown visual \"" + id + "\" (data/sagaforge/visuals)");
            return false;
        }
        if (Formats.FREE.equals(v.format)) {
            SagaLog.error("SF_Visual in rule " + ruleId + ": visual \"" + id + "\" has format free: it goes inside another visual (a layer of type visual), a card or a menu, not on its own");
            return false;
        }
        boolean inText = where == null ? "text".equals(Formats.place(v.format)) : "text".equals(where);
        if (!inText && !restart && VisualPanel.onScreen(dialog, id) != null) {
            if (com.fs.starfarer.api.Global.getSettings().isDevMode()) SagaLog.info("SF_Visual (dev): " + id + " is on screen already: kept (SF_Visual " + id + " restart builds it afresh)");
            applyLayout(ruleId, dialog, v);
            return true;
        }
        VisualPanel p = new VisualPanel(v, dialog, !inText);
        if (!p.hasImage()) return false;
        // before the visual, so a picture in the text isn't cleared with the rest
        if (v.clearText != null) SF_ClearText.clear(dialog, "all".equals(v.clearText));
        if (inText) {
            float[] s = Formats.inlineSize(v.format, v.width, v.height, dialog.getTextWidth() - 20f);
            Placement.text(dialog, s[0], s[1], p);
            return true;
        }
        float[] s = Formats.panelSize(v.format, v.width, v.height);
        p.attach(Placement.visual(dialog, s[0], s[1], p));
        applyLayout(ruleId, dialog, v);
        return true;
    }

    /** The text's layout a visual in the visual panel sets: a banner's room and bannerText, widenText. */
    private static void applyLayout(String ruleId, InteractionDialogAPI dialog, VisualsDef.Visual v) {
        if ("banner".equals(v.format)) {
            SF_Layout.apply(ruleId, dialog, LayoutMath.banner(v.height > 0 ? v.height : Formats.size("banner")[1]));
            String[] under = LayoutMath.bannerText(v.bannerText);
            if (under != null) SF_Layout.apply(ruleId, dialog, under);
        }
        float freed = v.widenText ? Formats.freedWidth(v.format, v.width) : 0f;
        if (freed > 0) SF_Layout.apply(ruleId, dialog, LayoutMath.widen(freed));
    }
}
