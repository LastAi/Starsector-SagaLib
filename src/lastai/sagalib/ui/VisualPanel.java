package lastai.sagalib.ui;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import lastai.sagalib.SagaLog;
import lastai.sagalib.core.Formats;
import lastai.sagalib.model.VisualsDef;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * A visual (SagaLib 1.5) as a custom panel: in the dialog's visual panel
 * (VisualPanelAPI.showCustomPanel, where vanilla shows illustrations; any later ShowImageVisual,
 * ShowPersonVisual etc. replaces it as usual) or inline (in the text, a card, a menu).
 * <p>
 * In the visual panel the panel stands in the picture column's slot and the visual is drawn where
 * its format goes ({@link Formats#rect}): hanging from the slot's top (A–D, portrait), across the
 * dialog's top (banner), or the column's whole height (the mock-up's backdrop H doesn't work: see Formats). Inline,
 * it fills its panel. Live panels are listed per dialog so SF_Layer can swap one of their layers.
 */
public final class VisualPanel implements CustomUIPanelPlugin {
    private static final List<WeakReference<VisualPanel>> LIVE = new ArrayList<WeakReference<VisualPanel>>();
    /** Visuals whose placement was logged (dev mode, once each per session: the in-game check reads these). */
    private static final java.util.Set<String> MEASURED = new java.util.HashSet<String>();

    public final VisualState state;
    private final InteractionDialogAPI dialog;
    private final boolean inPanel;
    private PositionAPI pos;

    /** {@code inPanel}: shown in the dialog's visual panel (formats placed by the slot); else it fills its own panel. */
    public VisualPanel(VisualsDef.Visual visual, InteractionDialogAPI dialog, boolean inPanel) {
        this.state = new VisualState(visual, dialog);
        this.dialog = dialog;
        this.inPanel = inPanel;
        if (dialog != null) {
            synchronized (LIVE) {
                for (Iterator<WeakReference<VisualPanel>> it = LIVE.iterator(); it.hasNext(); ) if (it.next().get() == null) it.remove();
                LIVE.add(new WeakReference<VisualPanel>(this));
            }
        }
    }

    public VisualPanel(VisualsDef.Visual visual) { this(visual, null, false); }

    /** False when no image of the visual could be found (nothing would be drawn). */
    public boolean hasImage() { return state.hasImage(); }

    /** The panels of {@code dialog} showing visual {@code visualId}, newest first. */
    public static List<VisualPanel> live(InteractionDialogAPI dialog, String visualId) {
        List<VisualPanel> out = new ArrayList<VisualPanel>();
        synchronized (LIVE) {
            for (int i = LIVE.size() - 1; i >= 0; i--) {
                VisualPanel p = LIVE.get(i).get();
                if (p != null && p.dialog == dialog && p.state.visual.id.equals(visualId)) out.add(p);
            }
        }
        return out;
    }

    /** The custom panel this visual was shown in (the visual panel's), so SF_Cards can add cards beside a banner. */
    private com.fs.starfarer.api.ui.CustomPanelAPI panel;

    public void attach(com.fs.starfarer.api.ui.CustomPanelAPI panel) { this.panel = panel; }

    public com.fs.starfarer.api.ui.CustomPanelAPI panel() { return panel; }

    public InteractionDialogAPI dialog() { return dialog; }

    /** When render() last ran (System.nanoTime), 0 = never: a panel replaced by another picture stops rendering. */
    private volatile long lastRender;

    /** A visual counts as on screen when it rendered this recently: one frame is ~16 ms, a player's next pick is far later. */
    private static final long ON_SCREEN_NS = 150000000L;

    /**
     * Task #98: the panel showing visual {@code visualId} in {@code dialog}'s visual panel now, or
     * null: it must be the newest visual placed there, and drawn within the last 150 ms (a later
     * ShowImageVisual, ShowPersonVisual etc. replaces the custom panel and it stops rendering; the
     * API has no getter for what the visual panel shows). Hidden (SF_Layout wide) counts as not on
     * screen, so the visual is built afresh: the safe side.
     */
    public static VisualPanel onScreen(InteractionDialogAPI dialog, String visualId) {
        synchronized (LIVE) {
            for (int i = LIVE.size() - 1; i >= 0; i--) {
                VisualPanel p = LIVE.get(i).get();
                if (p == null || p.dialog != dialog || !p.inPanel || p.panel == null) continue;
                if (!p.state.visual.id.equals(visualId)) return null;
                long since = System.nanoTime() - p.lastRender;
                return p.lastRender != 0 && since >= 0 && since < ON_SCREEN_NS ? p : null;
            }
        }
        return null;
    }

    /** The banner in {@code dialog}'s visual panel: the newest visual shown there, if it is a banner; else null. */
    public static VisualPanel liveBanner(InteractionDialogAPI dialog) {
        synchronized (LIVE) {
            for (int i = LIVE.size() - 1; i >= 0; i--) {
                VisualPanel p = LIVE.get(i).get();
                if (p == null || p.dialog != dialog || !p.inPanel || p.panel == null) continue;
                return "banner".equals(p.state.visual.format) ? p : null;
            }
        }
        return null;
    }

    @Override
    public void positionChanged(PositionAPI position) { pos = position; }

    /** Where the visual is drawn {x, y, w, h}. */
    private float[] target() {
        float[] slot = {pos.getX(), pos.getY(), pos.getWidth(), pos.getHeight()};
        if (!inPanel) return slot;
        VisualsDef.Visual v = state.visual;
        // only the panel's left edge and top count: after a layout change the game may resize it
        float slotTop = slot[1] + slot[3];
        float slotX = slot[0];
        float textW = dialog != null ? dialog.getTextWidth() : 500f;
        if ("banner".equals(Formats.place(v.format)) && dialog != null) {
            // a banner keeps the dialog's own width and place when the text under it is widened or
            // moved (bannerText): the x offset moves the picture column too, so undo it here
            float[] d = lastai.sagalib.rulecmd.SF_Layout.knownDefaults(dialog);
            if (d != null) {
                slotX -= dialog.getXOffset() - d[2];
                textW = d[0];
            }
        }
        float bottom = Formats.dialogBottom(Global.getSettings().getScreenHeight(), slotTop);
        String align = v.widenText ? "inner" : v.align;
        float[] r = Formats.rect(v.format, slotX, slotTop, textW, bottom, v.width, v.height, align);
        // the parallax's zone: the dialog window, from the text's left edge to the column's outer
        // edge, up to the picture's top (a banner's sits above the column)
        state.setZone(slotX - Formats.GAP - textW, slotX + Formats.COLUMN, Math.max(slotTop, r[1] + r[3]), bottom, textW);
        if (Global.getSettings().isDevMode() && MEASURED.add(v.id)) {
            SagaLog.info("SF_Visual (dev): screen " + Global.getSettings().getScreenWidth() + " x " + Global.getSettings().getScreenHeight()
                    + ", picture slot at " + slot[0] + ", " + slot[1] + " size " + slot[2] + " x " + slot[3]
                    + ", text panel " + (dialog != null ? dialog.getTextWidth() + " x " + dialog.getTextHeight() + " at offset " + dialog.getXOffset() + ", " + dialog.getYOffset() : textW + " wide")
                    + "; " + v.id + " (" + v.format + ", " + align + ") drawn at "
                    + r[0] + ", " + r[1] + " size " + r[2] + " x " + r[3]);
        }
        return r;
    }

    @Override
    public void renderBelow(float alphaMult) {}

    @Override
    public void render(float alphaMult) {
        if (pos == null) return;
        lastRender = System.nanoTime();
        float[] r = target();
        VisualDraw.draw(state, r[0], r[1], r[2], r[3], alphaMult);
    }

    @Override
    public void advance(float amount) { state.advance(amount); }

    @Override
    public void processInput(List<InputEventAPI> events) {}

    @Override
    public void buttonPressed(Object buttonId) {}
}
