package lastai.sagalib.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc.Token;
import lastai.sagalib.SagaLog;
import lastai.sagalib.game.Saga;
import lastai.sagalib.game.SagaCommand;
import lastai.sagalib.model.MenuDef;
import lastai.sagalib.ui.MenuDialog;

import java.util.List;
import java.util.Map;

/**
 * SF_Menu &lt;menu&gt; (SagaLib 1.5): opens a special menu (docs/FORMAT.md "Menus") over the dialog:
 * an exchange or a document. When it closes, the rule trigger &lt;menu&gt;_closed fires (or the
 * menu's closeTrigger), with $sagaforge_menu_taken = the offers taken. A second argument (task #100)
 * names the trigger for this opening instead, so one menu opened from several places goes on from
 * each of them (Saga Forge's "Open menu" node: &lt;quest&gt;_&lt;node&gt;_closed).
 */
public class SF_Menu extends SagaCommand {
    @Override
    protected int minArgs() { return 1; }

    @Override
    protected String usage() { return "<menu> [trigger]"; }

    @Override
    protected boolean run(String ruleId, InteractionDialogAPI dialog, List<String> args, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        MenuDef m = Saga.content() == null ? null : Saga.content().menus.get(args.get(0));
        if (m == null) {
            SagaLog.error("SF_Menu in rule " + ruleId + ": unknown menu \"" + args.get(0) + "\" (data/sagaforge/menus)");
            return false;
        }
        MenuDialog.open(m, dialog, memoryMap, args.size() > 1 ? args.get(1) : null);
        return true;
    }
}
