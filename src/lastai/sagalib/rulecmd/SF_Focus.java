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
 * SF_Focus &lt;visual&gt; &lt;layer|background|depth|off&gt; [&lt;seconds&gt;] (SagaLib 1.5, experimental):
 * a focus pull in a visual with depth of field: the focus glides to a layer (its parallax is its
 * depth), the background or a depth, over the seconds given (default 1); "off" fades the depth of
 * field out. Like SF_Layer it works on the visual as shown in this dialog right now.
 */
public class SF_Focus extends SagaCommand {
    @Override
    protected int minArgs() { return 2; }

    @Override
    protected String usage() { return "<visual> <layer|background|depth|off> [<seconds>]"; }

    @Override
    protected boolean run(String ruleId, InteractionDialogAPI dialog, List<String> args, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        float seconds = 1f;
        if (args.size() > 2) {
            try {
                seconds = Float.parseFloat(args.get(2));
            } catch (NumberFormatException e) {
                SagaLog.error("SF_Focus in rule " + ruleId + ": the time is seconds, not \"" + args.get(2) + "\"");
                return false;
            }
        }
        List<VisualPanel> panels = VisualPanel.live(dialog, args.get(0));
        if (panels.isEmpty()) {
            SagaLog.error("SF_Focus in rule " + ruleId + ": visual \"" + args.get(0) + "\" isn't shown in this dialog (show it with SF_Visual first)");
            return false;
        }
        String problem = null;
        for (VisualPanel p : panels) {
            String e = p.state.focus(args.get(1), seconds);
            if (e != null) problem = e;
        }
        if (problem != null) {
            SagaLog.error("SF_Focus in rule " + ruleId + ": " + problem);
            return false;
        }
        return true;
    }
}
