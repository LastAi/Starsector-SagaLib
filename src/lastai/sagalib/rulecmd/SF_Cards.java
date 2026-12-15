package lastai.sagalib.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.util.Misc.Token;
import lastai.sagalib.SagaLog;
import lastai.sagalib.game.Saga;
import lastai.sagalib.game.SagaCommand;
import lastai.sagalib.model.VisualsDef;
import lastai.sagalib.ui.CardsPanel;
import lastai.sagalib.ui.Placement;
import lastai.sagalib.ui.VisualPanel;
import lastai.sagalib.core.Formats;

import java.util.List;
import java.util.Map;

/**
 * SF_Cards &lt;set&gt; [visual|text] (SagaLib 1.5): shows the dialog's options as clickable cards or
 * an icon bar (docs/FORMAT.md "Visuals", card sets). Cards go to the visual panel by default, an
 * icon bar inline at the end of the text, just above the option list. The options stay in the
 * option list; only the options in the dialog get a card. "column": under a banner, in the side the
 * text left empty (the picture column's, or the text's own side with bannerText right); without a
 * banner showing, the visual panel as usual.
 */
public class SF_Cards extends SagaCommand {
    @Override
    protected int minArgs() { return 1; }

    @Override
    protected String usage() { return "<card set> [visual|text|column|stage]"; }

    @Override
    protected boolean run(String ruleId, InteractionDialogAPI dialog, List<String> args, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        VisualsDef.CardSet set = Saga.content() == null ? null : Saga.content().cardSets.get(args.get(0));
        if (set == null) {
            SagaLog.error("SF_Cards in rule " + ruleId + ": unknown card set \"" + args.get(0) + "\" (data/sagaforge/visuals)");
            return false;
        }
        if (com.fs.starfarer.api.Global.getSettings().isDevMode())
            SagaLog.info("SF_Cards " + set.id + " (dev) in rule " + ruleId + ": " + CardsPanel.describe(dialog, set));
        CardsPanel cards = new CardsPanel(set, dialog, memoryMap);
        cards.claimOptions(); // replace mode: the cards' options leave the list now (put SF_Cards after the rule's options)
        String where = args.size() > 1 ? args.get(1) : null;
        if (where != null && !"visual".equals(where) && !"text".equals(where) && !"column".equals(where) && !"stage".equals(where)) {
            SagaLog.error("SF_Cards in rule " + ruleId + ": the place is visual, text, column or stage, not \"" + where + "\"");
            return false;
        }
        if ("stage".equals(where)) {
            // a card stage: the cards across the banner's whole width under it, on an opaque backdrop
            // that covers the text (card games, 2026-11-30). Not hideTextPanel: hiding the text makes
            // the game re-centre the picture column, and the banner and cards moved off to the left
            // (in game); drawing over the text works because the visual panel draws after it.
            VisualPanel banner = VisualPanel.liveBanner(dialog);
            if (banner != null) {
                float[] d = SF_Layout.knownDefaults(dialog);
                float textW = d != null ? d[0] : dialog.getTextWidth();
                float moved = d != null ? dialog.getXOffset() - d[2] : 0f;
                float full = textW + Formats.GAP + Formats.COLUMN;
                float h = Math.max(set.height, dialog.getTextHeight());
                CustomPanelAPI host = banner.panel();
                CustomPanelAPI child = host.createCustomPanel(full, h, cards);
                // the slot is the picture column under the banner; the stage starts at the text's usual left edge
                host.addComponent(child).inTL(-(Formats.GAP + textW) - moved, 0f);
                cards.attach(child);
                cards.backdrop(Math.min(set.width, full), set.height);
                return true;
            }
            SagaLog.error("SF_Cards " + set.id + " in rule " + ruleId + ": a card stage needs a banner shown first (SF_Visual with format banner); cards go to the visual panel");
            where = "visual";
        }
        if ("column".equals(where)) {
            VisualPanel banner = VisualPanel.liveBanner(dialog);
            if (banner != null) {
                String side = banner.state.visual.bannerText;
                if ("wide".equals(side)) {
                    SagaLog.error("SF_Cards " + set.id + " in rule " + ruleId + ": the banner's text is wide, so there is no empty column; cards go to the visual panel");
                } else {
                    // the banner's panel is the picture slot under the banner; with the text on the
                    // right the slot moved over by the column and gap, and the empty side is the text's
                    // own: from its usual left edge to a gap before the moved text, a column wide
                    // (run 12: a first guess put the cards 20 px into the text)
                    float shift = "right".equals(side)
                            ? -(Formats.COLUMN + Formats.GAP) - Formats.GAP - dialog.getTextWidth() : 0f;
                    float w = Math.min(set.width, Formats.COLUMN);
                    CustomPanelAPI host = banner.panel();
                    CustomPanelAPI child = host.createCustomPanel(w, set.height, cards);
                    host.addComponent(child).inTL(shift + (Formats.COLUMN - w) / 2f, 0f);
                    cards.attach(child);
                    return true;
                }
            }
            where = "visual";
        }
        boolean inText = where != null ? "text".equals(where) : "icons".equals(set.style);
        // an icon bar keeps its icons' size in narrow text: it gets shorter, not smaller
        float w = "icons".equals(set.style) && inText ? Math.min(set.width, Math.max(100f, dialog.getTextWidth() - 20f)) : set.width;
        CustomPanelAPI panel = inText ? Placement.text(dialog, w, set.height, cards) : Placement.visual(dialog, w, set.height, cards);
        cards.attach(panel);
        return true;
    }
}
