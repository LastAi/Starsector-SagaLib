package lastai.sagalib.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc.Token;
import lastai.sagalib.SagaLog;
import lastai.sagalib.game.SagaCommand;
import lastai.sagalib.ui.VisualPanel;

import java.util.List;
import java.util.Map;

/**
 * SF_Layer &lt;visual&gt; &lt;layer&gt; &lt;image|visual|hide|show|reset&gt; [&lt;seconds&gt;] (SagaLib 1.5):
 * swaps one layer of a layered visual on screen, mid-scene (an expression, a light coming on),
 * cross-faded over the seconds given (default 0.3). The new look is an image reference, or a
 * visual's id (the layer takes its images and animation); "hide" and "show" fade the layer out or
 * in, "reset" goes back to the layer as defined. Works on the visual as it is shown in this dialog
 * right now (in the visual panel or the text); showing the visual again starts from its definition.
 */
public class SF_Layer extends SagaCommand {
    @Override
    protected int minArgs() { return 3; }

    @Override
    protected String usage() { return "<visual> <layer> <image|visual|hide|show|reset> [<seconds>]"; }

    @Override
    protected boolean run(String ruleId, InteractionDialogAPI dialog, List<String> args, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        float fade = 0.3f;
        if (args.size() > 3) {
            try {
                fade = Float.parseFloat(args.get(3));
            } catch (NumberFormatException e) {
                SagaLog.error("SF_Layer in rule " + ruleId + ": the fade is seconds, not \"" + args.get(3) + "\"");
                return false;
            }
        }
        List<VisualPanel> panels = VisualPanel.live(dialog, args.get(0));
        if (panels.isEmpty()) {
            SagaLog.error("SF_Layer in rule " + ruleId + ": visual \"" + args.get(0) + "\" isn't shown in this dialog (show it with SF_Visual first)");
            return false;
        }
        String problem = null;
        for (VisualPanel p : panels) {
            String e = p.state.swap(args.get(1), args.get(2), fade);
            if (e != null) problem = e;
        }
        if (problem != null) {
            SagaLog.error("SF_Layer in rule " + ruleId + ": " + problem);
            return false;
        }
        return true;
    }
}
