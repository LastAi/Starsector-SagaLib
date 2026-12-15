package lastai.sagalib.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc.Token;
import lastai.sagalib.SagaLog;
import lastai.sagalib.game.SagaCommand;
import lastai.sagalib.game.TextBack;

import java.util.List;
import java.util.Map;

/**
 * SF_ClearText [all] (SagaLib 1.5): clears the dialog's text, keeping the rule's own text.
 * <p>
 * Vanilla's ClearText clears everything, and the game adds a rule's text before it runs the rule's
 * script, so ClearText in a rule also wipes that rule's text. SF_ClearText reads the text back,
 * clears it and puts the last paragraph (the rule's text) back, in plain colours. Use it in a rule
 * that has text; in one without, it keeps whatever came last, so use {@code SF_ClearText all}
 * (the same as vanilla's ClearText). Put it first in the script: anything the script adds to the
 * text before it is cleared too. A visual's {@code clearText} runs the same before the visual.
 */
public class SF_ClearText extends SagaCommand {
    @Override
    protected int minArgs() { return 0; }

    @Override
    protected String usage() { return "[all]"; }

    @Override
    protected boolean run(String ruleId, InteractionDialogAPI dialog, List<String> args, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        String what = args.isEmpty() ? "" : args.get(0);
        if (!what.isEmpty() && !"all".equals(what)) {
            SagaLog.error("SF_ClearText in rule " + ruleId + ": the only option is \"all\" (got \"" + what + "\")");
            return false;
        }
        clear(dialog, "all".equals(what));
        return true;
    }

    /** Clears the text; unless {@code all}, the last paragraph is put back. */
    public static void clear(InteractionDialogAPI dialog, boolean all) {
        TextPanelAPI text = dialog.getTextPanel();
        if (text == null) return;
        String keep = null;
        if (!all) {
            List<String> paras = TextBack.paragraphs(text);
            if (paras == null) SagaLog.info("SF_ClearText: the text can't be read back; it is all cleared");
            else if (!paras.isEmpty()) keep = paras.get(paras.size() - 1);
        }
        text.clear();
        // The game's clear builds a new scroller at the text panel's ORIGINAL size (500 x 400 and its
        // wrap width) and resizes the panel to it, whatever layout is in force (ui.newui.String's
        // clear, read 2026-11-29). Under a banner the text then sat outside the visible part (an
        // empty panel) and later text ran over the options. Vanilla's ClearText has the same
        // problem under any custom layout. So put the dialog's current layout back first (the
        // dialog's setters always resize; a banner's clearText worked only because its layout
        // change came right after).
        SF_Layout.set(dialog, dialog.getTextWidth(), dialog.getTextHeight(), dialog.getXOffset(), dialog.getYOffset());
        if (keep != null) text.addParagraph(keep);
        text.updateSize();
        lastai.sagalib.game.TextScroll.toEnd(text);
    }
}
