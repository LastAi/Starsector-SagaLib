package lastai.sagalib.ui;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Where SagaLib 1.5's custom panels go: the dialog's visual panel (where vanilla puts
 * illustrations; the next vanilla visual replaces it) or inline in the text panel, like
 * SF_Show's widgets (it scrolls away with the text).
 */
public final class Placement {
    private Placement() {}

    /** Dialogs whose own picture SagaLib saved (VisualPanelAPI.saveCurrentVisual) before its first panel there. */
    private static final Map<InteractionDialogAPI, Boolean> SAVED = new WeakHashMap<InteractionDialogAPI, Boolean>();
    /**
     * Dialogs whose picture SagaLib hid (SF_Layout novisual / a layout without the picture). The game's
     * showVisualPanel doesn't only show the panel: it resizes the picture on screen to a fixed size
     * (javap 0.98a-RC8: setSize with the panel's stored width and height), which turns a 480 x 300
     * illustration nearly 4:3 (in game, Test 101). So SagaLib calls it only to undo its own hide.
     */
    private static final Map<InteractionDialogAPI, Boolean> HIDDEN = new WeakHashMap<InteractionDialogAPI, Boolean>();

    /** Hides the picture (SF_Layout), remembered so that only this is undone by {@link #showIfHidden}. */
    public static void hide(InteractionDialogAPI dialog) {
        dialog.hideVisualPanel();
        HIDDEN.put(dialog, Boolean.TRUE);
    }

    /** Shows the picture again if SagaLib hid it; otherwise leaves it (and its size) alone. */
    public static void showIfHidden(InteractionDialogAPI dialog) {
        if (HIDDEN.remove(dialog) != null) dialog.showVisualPanel();
    }

    /**
     * In the visual panel. Returns the panel (for plugins that add UI elements to it). The first time
     * in a dialog (or the first since {@link #restore}), the picture there is saved first, as vanilla's
     * bar events do with SaveCurrentVisual, so {@code SF_Visual restore} can put it back.
     */
    public static CustomPanelAPI visual(InteractionDialogAPI dialog, float w, float h, CustomUIPanelPlugin plugin) {
        save(dialog);
        // the panel is a new picture, shown whatever hid the old one: no showVisualPanel (it would
        // resize the picture just saved, Test 101)
        HIDDEN.remove(dialog);
        return dialog.getVisualPanel().showCustomPanel(w, h, plugin);
    }

    /**
     * Saves the dialog's picture for {@link #restore}, unless it is saved already (SF_Visual save, before
     * a conversation shows its own picture; or SagaLib's first panel). Saving a picture again would
     * keep the conversation's own picture instead of the place's (in game, Test 101).
     */
    public static void save(InteractionDialogAPI dialog) {
        if (SAVED.containsKey(dialog)) return;
        dialog.getVisualPanel().saveCurrentVisual();
        // whether the saved picture is a hidden one (restore then shows it)
        SAVED.put(dialog, HIDDEN.containsKey(dialog));
    }

    /**
     * The picture the dialog had before SagaLib's first panel in it (Saga Forge #99, in game: leaving
     * a card table left its banner over the station's menu). False if SagaLib showed nothing there
     * (or restored it already); the panel is left as it is then.
     */
    public static boolean restore(InteractionDialogAPI dialog) {
        Boolean hidden = SAVED.remove(dialog);
        if (hidden == null) return false;
        dialog.getVisualPanel().restoreSavedVisual();
        HIDDEN.remove(dialog);
        // a picture SagaLib had hidden comes back hidden: show it (at the game's panel size; the best there is)
        if (hidden) dialog.showVisualPanel();
        return true;
    }

    /** Inline in the text, scaled down (aspect kept) to fit the text's width. */
    public static CustomPanelAPI text(InteractionDialogAPI dialog, float w, float h, CustomUIPanelPlugin plugin) {
        float max = Math.max(100f, dialog.getTextWidth() - 20f);
        if (w > max) {
            h *= max / w;
            w = max;
        }
        TextPanelAPI text = dialog.getTextPanel();
        CustomPanelAPI panel = Global.getSettings().createCustom(w, h, plugin);
        TooltipMakerAPI t = text.beginTooltip();
        t.addCustom(panel, 0f);
        text.addTooltip();
        return panel;
    }
}
