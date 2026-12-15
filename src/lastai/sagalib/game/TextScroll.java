package lastai.sagalib.game;

import com.fs.starfarer.api.campaign.TextPanelAPI;
import com.fs.starfarer.api.ui.ScrollPanelAPI;
import lastai.sagalib.SagaLog;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Scrolls a dialog's text to its end after the text panel was resized (SF_Layout, a banner). A
 * rule's text is added before its script runs, so the game's own scroll to the end aimed at the old
 * height: a shorter panel then stopped mid-text and a taller one showed an over-scrolled gap (in game
 * 2026-11-29). The text panel's scroller is a public ScrollPanelAPI among its children; its
 * scrollToBottom() isn't in the API, so it is called through MethodHandles (java.lang.reflect is
 * blocked for mods). If any of that is missing, nothing happens and one line is logged.
 */
public final class TextScroll {
    private TextScroll() {}

    private static final int PUBLIC = 0x0001;
    private static MethodHandle toBottom;
    private static Class<?> forClass;
    private static boolean warned;

    public static void toEnd(TextPanelAPI text) {
        if (text == null) return;
        ScrollPanelAPI scroller = UiLabels.find(text, ScrollPanelAPI.class);
        MethodHandle h = scroller == null ? null : handle(scroller.getClass());
        if (h == null) {
            if (!warned) SagaLog.info("SF_Layout: can't scroll the text to its end after a resize (no scroller found); the text may sit mid-way until the player scrolls");
            warned = true;
            return;
        }
        try {
            h.invoke(scroller);
        } catch (Throwable t) {
            if (!warned) SagaLog.info("SF_Layout: scrolling the text to its end failed: " + t);
            warned = true;
        }
    }

    private static synchronized MethodHandle handle(Class<?> cls) {
        if (cls == forClass) return toBottom;
        MethodHandle h = null;
        for (Class<?> c = cls; c != null && c != Object.class && h == null; c = c.getSuperclass()) {
            if ((c.getModifiers() & PUBLIC) == 0) continue;
            try {
                h = MethodHandles.publicLookup().findVirtual(c, "scrollToBottom", MethodType.methodType(void.class));
            } catch (NoSuchMethodException e) {
                // try the base class
            } catch (IllegalAccessException e) {
                // try the base class
            }
        }
        forClass = cls;
        toBottom = h;
        return h;
    }
}
