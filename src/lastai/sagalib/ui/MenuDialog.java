package lastai.sagalib.ui;

import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.CustomVisualDialogDelegate;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemKeys;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.impl.campaign.rulecmd.FireBest;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import lastai.sagalib.SagaLog;
import lastai.sagalib.model.MenuDef;

import java.util.Map;

/**
 * Opens a special menu over the dialog (SagaLib 1.5), the way vanilla's Eventide duel does
 * (InteractionDialogAPI.showCustomVisualDialog + a delegate). When it closes, the dialog's local
 * memory gets $sagaforge_menu (the menu's id) and $sagaforge_menu_taken (offers taken this visit),
 * both for this step only, and the rule trigger of the menu (default &lt;id&gt;_closed) is fired.
 * Without a rule for that trigger the dialog simply shows the options it had.
 */
public final class MenuDialog implements CustomVisualDialogDelegate {
    private final MenuDef menu;
    private final InteractionDialogAPI dialog;
    private final Map<String, MemoryAPI> memoryMap;
    private final MenuPanel content;
    /** The trigger fired on closing: SF_Menu's second argument, else the menu's closeTrigger. */
    private final String trigger;

    private MenuDialog(MenuDef menu, InteractionDialogAPI dialog, Map<String, MemoryAPI> memoryMap, String trigger) {
        this.menu = menu;
        this.trigger = trigger != null && !trigger.trim().isEmpty() ? trigger.trim() : menu.closeTrigger;
        this.dialog = dialog;
        this.memoryMap = memoryMap;
        this.content = new MenuPanel(menu, dialog, memoryMap);
    }

    public static void open(MenuDef menu, InteractionDialogAPI dialog, Map<String, MemoryAPI> memoryMap, String trigger) {
        dialog.showCustomVisualDialog(menu.width, menu.height, new MenuDialog(menu, dialog, memoryMap, trigger));
    }

    @Override
    public void init(CustomPanelAPI panel, DialogCallbacks callbacks) {
        callbacks.getPanelFader().setDurationOut(0.25f);
        content.init(panel, callbacks);
    }

    @Override
    public CustomUIPanelPlugin getCustomPanelPlugin() { return content; }

    @Override
    public float getNoiseAlpha() { return 0f; }

    @Override
    public void advance(float amount) {}

    @Override
    public void reportDismissed(int option) {
        try {
            MemoryAPI local = memoryMap == null ? null : memoryMap.get(MemKeys.LOCAL);
            if (local != null) {
                local.set("$sagaforge_menu", menu.id, 0);
                local.set("$sagaforge_menu_taken", content.taken, 0);
            }
            if (trigger != null && !trigger.isEmpty() && memoryMap != null)
                FireBest.fire(null, dialog, memoryMap, trigger);
        } catch (Throwable t) {
            SagaLog.error("menu " + menu.id + ": closing failed", t);
        }
    }
}
