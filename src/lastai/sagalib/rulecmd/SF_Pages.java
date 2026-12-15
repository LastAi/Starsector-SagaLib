package lastai.sagalib.rulecmd;

import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.rulecmd.PaginatedOptions;
import com.fs.starfarer.api.util.Misc.Token;
import lastai.sagalib.SagaLog;
import org.lwjgl.input.Keyboard;

import java.util.List;
import java.util.Map;

/**
 * SF_Pages [&lt;per page&gt;] &lt;text&gt; &lt;id&gt; ... [always &lt;text&gt; &lt;id&gt; ...] [escape &lt;id&gt;]
 * (SagaLib 1.5; the words "always" and "escape" can't be option texts): vanilla's PaginatedOptions (a long option list in pages with "Previous page" /
 * "Next page") with what plain rules can't set: how many options a page has (vanilla: 5), options
 * shown on every page (after "always": a Back or Leave), and the option Escape picks on every page.
 * <p>
 * Like vanilla's command, it replaces the step's options (put them all in the command, none in the
 * rule's options column) and takes over the dialog's plugin while the pages show; picking an option
 * hands the dialog back and fires DialogOptionSelected with $option, as any option. Plain
 * {@code PaginatedOptions "text" id ...} works from rules too, with 5 a page and nothing on every
 * page.
 */
public class SF_Pages extends PaginatedOptions {
    private String escapeId;

    @Override
    public boolean execute(String ruleId, InteractionDialogAPI dialog, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        try {
            this.dialog = dialog;
            this.memoryMap = memoryMap;
            int i = 0;
            if (params.size() > 0 && isNumber(params.get(0).getString(memoryMap))) {
                optionsPerPage = Math.max(1, Integer.parseInt(params.get(0).getString(memoryMap)));
                i = 1;
            }
            boolean always = false;
            while (i < params.size()) {
                String a = params.get(i).getString(memoryMap);
                if ("always".equals(a)) {
                    always = true;
                    i++;
                    continue;
                }
                if ("escape".equals(a) && i + 1 < params.size()) {
                    escapeId = params.get(i + 1).getString(memoryMap);
                    i += 2;
                    continue;
                }
                if (i + 1 >= params.size()) {
                    SagaLog.error("SF_Pages in rule " + ruleId + ": option text \"" + a + "\" has no id");
                    return false;
                }
                String id = params.get(i + 1).getString(memoryMap);
                if (always) addOptionAllPages(a, id);
                else addOption(a, id);
                i += 2;
            }
            if (options.isEmpty()) {
                SagaLog.error("SF_Pages in rule " + ruleId + ": no options to page through");
                return false;
            }
            originalPlugin = dialog.getPlugin();
            dialog.setPlugin(this);
            init(dialog);
            showOptions();
            return true;
        } catch (Throwable t) {
            SagaLog.error("SF_Pages in rule " + ruleId + " failed", t);
            return false;
        }
    }

    @Override
    public void showOptions() {
        super.showOptions();
        if (escapeId != null && dialog.getOptionPanel().hasOption(escapeId))
            dialog.getOptionPanel().setShortcut(escapeId, Keyboard.KEY_ESCAPE, false, false, false, true);
    }

    private static boolean isNumber(String s) {
        return s != null && s.matches("\\d{1,3}");
    }
}
