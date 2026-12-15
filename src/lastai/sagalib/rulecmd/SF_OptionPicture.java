package lastai.sagalib.rulecmd;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.OptionPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc.Token;
import lastai.sagalib.SagaLog;
import lastai.sagalib.core.Formats;
import lastai.sagalib.game.Saga;
import lastai.sagalib.game.SagaCommand;
import lastai.sagalib.model.VisualsDef;
import lastai.sagalib.ui.Images;
import lastai.sagalib.ui.VisualPanel;

import java.util.List;
import java.util.Map;

/**
 * SF_OptionPicture &lt;option&gt; &lt;image|visual&gt; [&lt;width&gt; [&lt;height&gt;]] (SagaLib 1.5): a
 * picture in an option's tooltip, shown when the player hovers the option (vanilla's
 * OptionPanelAPI.addOptionTooltipAppender, after the tooltip's text if SetTooltip gave one). The
 * picture is an image reference (also person:&lt;id&gt;, item:&lt;id&gt;, ship:&lt;id&gt;) or a visual
 * (animated, layered). Width default: the image's own, at most 300; the height keeps the aspect. Put
 * it in the rule that adds the option (vanilla runs a rule's script after its options are added, as
 * SetTooltip and SetOptionColor rely on).
 */
public class SF_OptionPicture extends SagaCommand {
    @Override
    protected int minArgs() { return 2; }

    @Override
    protected String usage() { return "<option> <image|visual> [<width> [<height>]]"; }

    @Override
    protected boolean run(String ruleId, InteractionDialogAPI dialog, List<String> args, List<Token> params, Map<String, MemoryAPI> memoryMap) {
        if (dialog == null) return false;
        final String option = args.get(0), ref = args.get(1);
        OptionPanelAPI options = dialog.getOptionPanel();
        if (!options.hasOption(option)) {
            SagaLog.error("SF_OptionPicture in rule " + ruleId + ": the dialog has no option \"" + option + "\" (add it in this rule or before)");
            return false;
        }
        float w = 0, h = 0;
        try {
            if (args.size() > 2) w = Float.parseFloat(args.get(2));
            if (args.size() > 3) h = Float.parseFloat(args.get(3));
        } catch (NumberFormatException e) {
            SagaLog.error("SF_OptionPicture in rule " + ruleId + ": width and height are numbers (got " + args + ")");
            return false;
        }
        final VisualsDef.Visual visual = Saga.content() == null ? null : Saga.content().visuals.get(ref);
        final float[] size;
        if (visual != null) {
            float[] s = Formats.inlineSize(visual.format, visual.width, visual.height, 300f);
            float fw = w > 0 ? w : Math.min(300f, s[0]);
            size = new float[]{fw, h > 0 ? h : s[1] * fw / s[0]};
        } else {
            SpriteAPI s = Images.sprite(ref);
            if (s == null) return false; // logged by Images
            float iw = Math.max(1f, s.getWidth()), ih = Math.max(1f, s.getHeight());
            float fw = w > 0 ? w : Math.min(300f, iw);
            size = new float[]{fw, h > 0 ? h : ih * fw / iw};
        }
        options.addOptionTooltipAppender(option, new OptionPanelAPI.OptionTooltipCreator() {
            @Override
            public void createTooltip(TooltipMakerAPI tooltip, boolean hadOtherText) {
                float pad = hadOtherText ? 10f : 0f;
                try {
                    if (visual != null) {
                        CustomPanelAPI c = Global.getSettings().createCustom(size[0], size[1], new VisualPanel(visual));
                        tooltip.addCustom(c, pad);
                        return;
                    }
                    String path = Images.path(ref); // looked up when shown: a person's portrait as it is then
                    if (path != null) tooltip.addImage(path, size[0], size[1], pad);
                } catch (Throwable t) {
                    SagaLog.error("SF_OptionPicture: the tooltip picture of option " + option + " failed", t);
                }
            }
        });
        return true;
    }
}
