package lastai.sagalib.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.util.Misc.Token;
import lastai.sagalib.SagaLog;
import lastai.sagalib.core.AddOp;
import lastai.sagalib.game.GameMemory;
import lastai.sagalib.game.SagaCommand;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * SF_Add &lt;key&gt; &lt;amount&gt; [min &lt;n&gt;] [max &lt;n&gt;] (SagaLib 1.5): adds to a memory value and keeps
 * it between the limits (core.AddOp). Amount and limits: numbers or memory keys.
 */
public class SF_Add extends SagaCommand {
    @Override
    protected int minArgs() { return 2; }

    @Override
    protected String usage() { return "<key> <amount> [min <n>] [max <n>]"; }

    @Override
    protected boolean run(String ruleId, InteractionDialogAPI dialog, List<String> args, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        // the words as written: SagaCommand's args read each $key from memory, which turned the key to
        // write into its value ("" while unset: in game 2026-12-01 "\"\" isn't a memory key"). AddOp
        // reads the amount and limits from memory itself.
        List<String> raw = new ArrayList<String>();
        for (Token t : params) raw.add(t.string == null ? "" : t.string);
        String[] why = new String[1];
        AddOp.Call c = AddOp.parse(raw, why);
        if (c == null) {
            SagaLog.warn("SF_Add in rule " + ruleId + ": " + why[0]);
            return false;
        }
        AddOp.run(new GameMemory(memoryMap), c);
        return true;
    }
}
