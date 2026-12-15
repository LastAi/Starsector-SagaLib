package lastai.sagalib.ui;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.graphics.SpriteAPI;
import lastai.sagalib.SagaLog;
import lastai.sagalib.core.Formats;
import lastai.sagalib.game.Textures;
import lastai.sagalib.game.Saga;
import lastai.sagalib.model.VisualsDef;
import org.lwjgl.input.Mouse;

/**
 * A visual on screen (SagaLib 1.5): its loaded images (background and each layer), the layers'
 * current looks (SF_Layer swaps one, cross-faded) and the mouse position the parallax follows.
 * Shared by the visual panel, cards and menus; drawn by {@link VisualDraw}.
 */
public final class VisualState {
    public final VisualsDef.Visual visual;
    final SpriteAPI[] base;
    /** Each base image's view ({@link Images#view}; null entries = the whole image). */
    final float[][] baseViews;
    final LayerState[] layers;
    /** The eased mouse position, −1..1 on each axis (y up). */
    float mouseX, mouseY;
    float time;
    /** The parallax's zone {@link Formats#parallaxZone}, set by the visual panel; inline copies use the last one seen. */
    float[] zone;
    private static float[] lastZone;
    /** Mode "motion": the shift before easing, and the mouse's last position (NaN = none yet). */
    private float pushX, pushY, lastMx = Float.NaN, lastMy = Float.NaN;
    /** Depth of field: the focus and its weight (0..1) gliding from → to since {@code focusSince} over {@code focusSeconds}. */
    private float focusFrom, focusTo, weightFrom, weightTo, focusSince, focusSeconds;
    /** Depth of field: how much the focus follows the mouse (0 = a fixed focus, 1 = the follow points), gliding the same way. */
    private float followFrom, followTo;

    /** The blur in the visual's pixels of something at {@code depth} with its own {@code extra} blur, now. */
    float blurAt(float depth, float extra) {
        float e = time - focusSince;
        float w = Formats.glide(weightFrom, weightTo, e, focusSeconds);
        if (w <= 0) return Math.max(0f, extra);
        float f = Formats.glide(focusFrom, focusTo, e, focusSeconds);
        float mix = Formats.glide(followFrom, followTo, e, focusSeconds);
        float fixed = mix >= 1f ? 0f : Formats.depthBlur(f, depth, visual.focusBlur, visual.focusMaxBlur, 1f, 0f);
        float follow = mix <= 0f ? 0f : Formats.followBlur("y".equals(visual.followAxis) ? mouseY : mouseX,
                visual.followX, visual.followDepth, depth, visual.focusBlur, visual.focusMaxBlur);
        return Math.max(0f, extra) + w * (fixed + (follow - fixed) * mix);
    }

    /**
     * Moves the focus to {@code target} (a depth, "background" or a layer's id; "mouse" follows the
     * mouse by the visual's follow points; "off" fades the depth of field out) over {@code seconds}.
     * Returns an error message, or null.
     */
    public String focus(String target, float seconds) {
        float e = time - focusSince;
        float nowF = Formats.glide(focusFrom, focusTo, e, focusSeconds), nowW = Formats.glide(weightFrom, weightTo, e, focusSeconds);
        float nowM = Formats.glide(followFrom, followTo, e, focusSeconds);
        focusSince = time;
        focusSeconds = Math.max(0f, seconds);
        focusFrom = nowF;
        weightFrom = nowW;
        followFrom = nowM;
        focusTo = nowF;
        weightTo = nowW;
        followTo = nowM;
        if ("off".equals(target)) {
            weightTo = 0f;
            return null;
        }
        if ("mouse".equals(target)) {
            if (visual.followX.length == 0) {
                focusSeconds = 0;
                return "visual \"" + visual.id + "\" has no depthOfField follow points for the focus to follow the mouse";
            }
            if (nowW <= 0) followFrom = 1f; // fading in: start already following
            followTo = 1f;
            weightTo = 1f;
            return null;
        }
        float d = visual.depthOf(target);
        if (Float.isNaN(d)) {
            focusSeconds = 0;
            return "visual \"" + visual.id + "\": the focus should be a depth, \"background\", \"mouse\", \"off\" or a layer's id, not \"" + target + "\"";
        }
        if (nowW <= 0 || nowM >= 1f) focusFrom = d; // fading in, or leaving the mouse: the fixed focus starts where it ends
        if (nowW <= 0) followFrom = 0f;
        focusTo = d;
        followTo = 0f;
        weightTo = 1f;
        return null;
    }

    /** Sets the parallax zone from where the dialog window is (UI pixels; see {@link Formats#parallaxZone}). */
    void setZone(float left, float right, float top, float bottom, float textW) {
        zone = Formats.parallaxZone(visual.parallaxMode, left, right, top, bottom, textW);
        lastZone = Formats.parallaxZone("window", left, right, top, bottom, textW);
    }

    private float[] zone() {
        if (zone != null) return zone;
        // inline (in the text, a card, a menu): the dialog window last measured, around its middle
        if (lastZone != null) return lastZone;
        // no dialog measured yet: the screen's middle
        float w = Global.getSettings().getScreenWidth(), h = Global.getSettings().getScreenHeight();
        return new float[]{w / 2f, h / 2f, w * 0.4f, w * 0.4f, h * 0.4f, h * 0.4f};
    }

    /** One layer: what it shows now and, during a swap, what it showed before. */
    static final class LayerState {
        final VisualsDef.Layer def;
        VisualsDef.Look look;
        SpriteAPI[] sprites;
        float[][] views;
        boolean hidden;
        VisualsDef.Look prevLook;
        SpriteAPI[] prevSprites;
        float[][] prevViews;
        boolean prevHidden;
        float since = -1f, fade;
        /** How the current swap or change runs ({@link lastai.sagalib.core.Anim#CHANGES}); SF_Layer swaps fade. */
        String kind = "fade";
        /** Dynamic visuals: the image references as last filled from memory, and whether the show conditions hold. */
        String[] refs;
        boolean shown = true;
        /** Text layers: the text now and before a change, drawn by {@link #renderer} at {@link #textScale}. */
        String text = "", prevText;
        TextRenderer.Handle handle, prevHandle;
        TextRenderer renderer;
        float textScale = 1f;
        String fontPath;
        /** Nested visuals: the visual inside this layer (null when it can't be shown). */
        VisualState child;
        /** Gauges: the value shown gliding from → to since {@code gaugeSince}; the max; the fill and empty images. */
        float gaugeFrom, gaugeTo, gaugeSince = -1f, gaugeMax = 1f;
        SpriteAPI fillSprite, emptySprite;
        float[] fillView, emptyView;
        /** Posed layers ({@link lastai.sagalib.core.Pose}): the angle (degrees counter-clockwise) and the grow gliding from → to since their times; the goals as last read. */
        float angFrom, angTo, angSince = -1f, angGoal = Float.NaN;
        float growFrom = 1f, growTo = 1f, growSince = -1f, growGoal = Float.NaN;

        /** Reactions: the value each last saw, and when each started (−1: not playing; may be in the future: a delay). */
        final String[] reactLast;
        final float[] reactSince;

        LayerState(VisualsDef.Layer def, SpriteAPI[] sprites) {
            this.reactLast = new String[def.reacts.size()];
            this.reactSince = new float[def.reacts.size()];
            java.util.Arrays.fill(reactSince, -1f);
            this.def = def;
            this.look = def;
            this.sprites = sprites;
            this.views = views(def, sprites);
            this.hidden = def.hidden;
        }
    }

    // ---------------------------------------------------------------- dynamic visuals (memory)

    /** The dialog the visual is shown in (its memory, the game's tokens); null inline outside a dialog: sector and player memory. */
    private final com.fs.starfarer.api.campaign.InteractionDialogAPI dialog;
    private float sinceRefresh;
    /** Seconds between looks at memory (a change shows within this). */
    static final float REFRESH = 0.2f;

    private java.util.Map<String, com.fs.starfarer.api.campaign.rules.MemoryAPI> memoryMap() {
        try {
            if (dialog != null && dialog.getPlugin() != null && dialog.getPlugin().getMemoryMap() != null) return dialog.getPlugin().getMemoryMap();
        } catch (Throwable ignored) {
            // a dialog without a rules plugin: sector and player memory
        }
        return lastai.sagalib.game.GameMemory.defaultMap();
    }

    /** Fills a text layer's text: {$key[:format]} from memory, then the game's own tokens ($playerName, ...). */
    private String fillText(String raw, lastai.sagalib.core.Memory mem, java.util.Map<String, com.fs.starfarer.api.campaign.rules.MemoryAPI> map) {
        String t = lastai.sagalib.core.Tokens.fill(raw, mem);
        if (t.indexOf('$') < 0) return t;
        try {
            Object target = dialog != null ? dialog.getInteractionTarget() : null;
            return Global.getSector().getRules().performTokenReplacement(null, t, (com.fs.starfarer.api.campaign.SectorEntityToken) target, map);
        } catch (Throwable th) {
            SagaLog.errorOnce("visual-text:" + visual.id, "visual \"" + visual.id + "\": filling the game's tokens in a text layer failed", th);
            return t;
        }
    }

    /** An image reference filled from memory; null when there is nothing to show (an empty value, "set:deck/", "person:"). */
    private static String fillRef(String raw, lastai.sagalib.core.Memory mem) {
        String r = lastai.sagalib.core.Tokens.fill(raw, mem).trim();
        if (r.isEmpty() || r.endsWith("/") || r.endsWith(":") || r.endsWith("undefined")) return null;
        return r;
    }

    /**
     * Looks at memory for every dynamic layer: its show conditions, its text, its image references.
     * {@code first}: as the visual appears (no transition); later a change runs the layer's change.
     */
    void refresh(boolean first) {
        boolean any = false;
        for (LayerState l : layers) any |= l.def.dynamic();
        // the first look also sets up fixed texts and gauges
        if (!any && !first) return;
        java.util.Map<String, com.fs.starfarer.api.campaign.rules.MemoryAPI> map = memoryMap();
        refresh(first, new lastai.sagalib.game.GameMemory(map), map);
    }

    /** {@code mem}: the memory this visual reads (a nested visual's adds its args, {@link lastai.sagalib.core.ArgMemory}). */
    private void refresh(boolean first, lastai.sagalib.core.Memory mem, java.util.Map<String, com.fs.starfarer.api.campaign.rules.MemoryAPI> map) {
        for (LayerState l : layers) {
            try {
                refreshLayer(l, first, mem, map);
            } catch (Throwable t) {
                // one layer failing must not stop the others
                SagaLog.errorOnce("visual-refresh:" + visual.id + ":" + l.def.id, "visual \"" + visual.id + "\": layer \"" + l.def.id + "\" failed reading memory", t);
            }
        }
        nextDelay = 0f;
    }

    private void refreshLayer(LayerState l, boolean first, lastai.sagalib.core.Memory mem, java.util.Map<String, com.fs.starfarer.api.campaign.rules.MemoryAPI> map) {
        if (l.def.posed() && (first || l.def.dynamic())) refreshPose(l, first, mem);
        {
            if (!l.def.dynamic()) {
                if (first && l.def.isText()) setText(l, l.def.text, true);
                if (first && l.def.isGauge()) {
                    float v = gaugeNumber(l.def.value, mem), m = gaugeNumber(l.def.max, mem);
                    l.gaugeFrom = l.gaugeTo = Float.isNaN(v) ? 0f : v;
                    l.gaugeMax = Float.isNaN(m) ? 0f : m;
                }
                return;
            }
            boolean show = lastai.sagalib.core.ShowIf.all(l.def.show, mem);
            // a change waits its delay (read now: it may come from memory or an arg)
            float cd = gaugeNumber(l.def.changeDelay, mem);
            nextDelay = Float.isNaN(cd) ? 0f : Math.max(0f, cd);
            for (int i = 0; i < l.def.reacts.size(); i++) {
                VisualsDef.React x = l.def.reacts.get(i);
                String v = x.to == null ? "" : reactValue(x.to, mem);
                float d = gaugeNumber(x.delay, mem);
                float at = time + (Float.isNaN(d) ? 0f : Math.max(0f, d));
                if (first) {
                    l.reactLast[i] = v;
                    if (x.first) l.reactSince[i] = at;
                } else if (!v.equals(l.reactLast[i])) {
                    l.reactLast[i] = v;
                    l.reactSince[i] = at;
                }
            }
            if (l.def.isVisual()) {
                if (l.child != null) l.child.refresh(first, new lastai.sagalib.core.ArgMemory(mem, l.def.args), map);
            } else if (l.def.isGauge()) {
                float v = gaugeNumber(l.def.value, mem), m = gaugeNumber(l.def.max, mem);
                l.gaugeMax = Float.isNaN(m) ? 0f : m;
                if (Float.isNaN(v)) v = 0f;
                if (first || "none".equals(l.def.change)) {
                    l.gaugeFrom = l.gaugeTo = v;
                    l.gaugeSince = -1f;
                } else if (v != l.gaugeTo) {
                    // glides from what shows now to the new value
                    l.gaugeFrom = gaugeNow(l);
                    l.gaugeTo = v;
                    l.gaugeSince = time + nextDelay;
                }
            } else if (l.def.isText()) {
                String t = fillText(l.def.text, mem, map);
                if (first || !t.equals(l.text)) setText(l, t, first);
            } else if (l.look == l.def) {
                String[] refs = new String[l.def.images.size()];
                for (int i = 0; i < refs.length; i++) refs[i] = fillRef(l.def.images.get(i), mem);
                if (first || !java.util.Arrays.equals(refs, l.refs)) setImages(l, refs, first);
            }
            if (first) {
                l.shown = show;
                l.hidden = l.def.hidden || !show;
            } else if (show != l.shown) {
                l.shown = show;
                begin(l);
                l.prevHidden = l.hidden;
                l.hidden = l.def.hidden || !show;
            }
        }
    }

    /**
     * A posed layer's angle (its rotation, turn and hand) and grow from memory: at once the first time
     * (or with no ease), else gliding from where it is now, the layer's turn way round.
     */
    private void refreshPose(LayerState l, boolean first, lastai.sagalib.core.Memory mem) {
        VisualsDef.Layer d = l.def;
        float turn = d.turn == null ? 0f : gaugeNumber(d.turn, mem);
        float angle = d.rotation + (Float.isNaN(turn) ? 0f : turn);
        if (d.isHand()) angle += lastai.sagalib.core.Pose.handTurn(gaugeNumber(d.value, mem), gaugeNumber(d.max, mem), d.start, d.sweep, d.points);
        if (first || d.ease <= 0) {
            l.angFrom = l.angTo = angle;
            l.angSince = -1f;
        } else if (angle != l.angGoal) {
            float now = angleNow(l);
            l.angFrom = now;
            l.angTo = lastai.sagalib.core.Pose.aim(now, angle, d.turnWay);
            l.angSince = time;
        }
        l.angGoal = angle;
        float g = d.grow == null ? 1f : gaugeNumber(d.grow, mem);
        if (Float.isNaN(g)) g = 1f;
        g = Math.max(0f, g);
        if (first || d.ease <= 0) {
            l.growFrom = l.growTo = g;
            l.growSince = -1f;
        } else if (g != l.growGoal) {
            l.growFrom = growNow(l);
            l.growTo = g;
            l.growSince = time;
        }
        l.growGoal = g;
    }

    /** A posed layer's angle now (degrees counter-clockwise). */
    float angleNow(LayerState l) {
        if (l.angSince < 0) return l.angTo;
        return Formats.glide(l.angFrom, l.angTo, time - l.angSince, l.def.ease);
    }

    /** A posed layer's grow now. */
    float growNow(LayerState l) {
        if (l.growSince < 0) return l.growTo;
        return Formats.glide(l.growFrom, l.growTo, time - l.growSince, l.def.ease);
    }

    /** The delay of the change being looked at (set per layer by refresh; 0 for SF_Layer swaps). */
    private float nextDelay;

    /** What a reaction watches, as text: a $key's value or a {$key} text filled. */
    private static String reactValue(String raw, lastai.sagalib.core.Memory mem) {
        String t = raw.trim();
        if (t.startsWith("$") && !lastai.sagalib.core.Tokens.has(t)) {
            Object v = mem == null ? null : mem.get(t);
            return v == null ? "" : lastai.sagalib.core.Values.str(v);
        }
        return lastai.sagalib.core.Tokens.fill(t, mem);
    }

    /** A gauge's value or max now:a number, a $key read from memory, or a text with {$key} tokens; NaN when it isn't a number. */
    static float gaugeNumber(String raw, lastai.sagalib.core.Memory mem) {
        if (raw == null) return Float.NaN;
        String t = raw.trim();
        Object v;
        if (t.startsWith("$")) v = mem == null ? null : mem.get(t);
        else v = lastai.sagalib.core.Tokens.fill(t, mem);
        Double d = v == null ? null : lastai.sagalib.core.Values.number(v);
        return d == null ? Float.NaN : d.floatValue();
    }

    /** The value a gauge shows now (gliding to a new one over the layer's change seconds). */
    float gaugeNow(LayerState l) {
        if (l.gaugeSince < 0) return l.gaugeTo;
        return Formats.glide(l.gaugeFrom, l.gaugeTo, time - l.gaugeSince, l.def.changeSeconds);
    }

    /** Starts a change of layer {@code l}: what it shows now becomes the "before" of the transition. */
    private void begin(LayerState l) {
        l.prevLook = l.look;
        l.prevSprites = l.sprites;
        l.prevViews = l.views;
        l.prevHidden = l.hidden;
        l.prevText = l.text;
        l.prevHandle = l.handle;
        l.since = time + nextDelay;
        l.fade = l.def.changeSeconds;
        l.kind = l.def.change;
    }

    private void setImages(LayerState l, String[] refs, boolean first) {
        if (!first) begin(l);
        l.refs = refs;
        SpriteAPI[] s = new SpriteAPI[refs.length];
        float[][] v = new float[refs.length][];
        for (int i = 0; i < refs.length; i++) {
            s[i] = refs[i] == null ? null : Images.sprite(refs[i]);
            v[i] = refs[i] == null ? null : Images.view(refs[i], s[i]);
        }
        l.sprites = s;
        l.views = v;
    }

    private void setText(LayerState l, String t, boolean first) {
        if (l.renderer == null) {
            l.renderer = Texts.renderer(l.def.renderer);
            lastai.sagalib.core.FontPick.Pick p = lastai.sagalib.core.FontPick.isPath(l.def.font)
                    ? lastai.sagalib.core.FontPick.path(l.def.font, 0, l.def.size)
                    : lastai.sagalib.core.FontPick.pick(l.def.font, l.def.size, l.def.bold);
            if (p == null) p = lastai.sagalib.core.FontPick.pick("insignia", l.def.size, l.def.bold);
            l.fontPath = p.path;
            l.textScale = l.renderer.scales() ? 1f : p.scale;
            if (Global.getSettings().isDevMode())
                SagaLog.info("visuals (dev): " + visual.id + " text layer " + (l.def.id == null ? "" : l.def.id) + ": " + l.renderer.name() + " renderer, " + p.path
                        + (l.renderer.scales() ? " at " + l.def.size : " scaled " + Math.round(p.scale * 100) / 100f + " to " + l.def.size));
        }
        TextRenderer.Handle h = l.renderer.make(l.fontPath, l.renderer.scales() ? l.def.size : l.def.size / Math.max(0.01f, l.textScale));
        if (h == null) return;
        h.set(t, l.def.width > 0 ? l.def.width / Math.max(0.01f, l.textScale) : 0, l.def.align);
        if (!first && l.handle != null) begin(l);
        l.text = t;
        l.handle = h;
    }

    /** The views of a look's images, once loaded. */
    static float[][] views(VisualsDef.Look look, SpriteAPI[] sprites) {
        float[][] v = new float[sprites.length][];
        for (int i = 0; i < v.length; i++) v[i] = Images.view(look.images.get(i), sprites[i]);
        return v;
    }

    public VisualState(VisualsDef.Visual visual) { this(visual, null); }

    /** {@code dialog}: the dialog it is shown in (its memory map and target for dynamic layers); null = sector and player memory. */
    public VisualState(VisualsDef.Visual visual, com.fs.starfarer.api.campaign.InteractionDialogAPI dialog) {
        this(visual, dialog, 0, java.util.Collections.<String>emptyList());
        try {
            refresh(true);
        } catch (Throwable t) {
            SagaLog.errorOnce("visual-refresh:" + visual.id, "visual \"" + visual.id + "\": reading memory for its dynamic layers failed", t);
        }
        initFocus();
    }

    /** True for a visual shown inside another (a layer of type visual): it moves with its parent, not with the mouse on its own. */
    final boolean nested;

    /** {@code depth}: how deep inside other visuals this one is (0 = on its own); {@code outer}: the ids of the visuals around it. */
    private VisualState(VisualsDef.Visual visual, com.fs.starfarer.api.campaign.InteractionDialogAPI dialog, int depth, java.util.List<String> outer) {
        this.visual = visual;
        this.dialog = dialog;
        this.nested = depth > 0;
        startReport();
        this.base = load(visual);
        this.baseViews = views(visual, base);
        this.layers = new LayerState[visual.layers.size()];
        java.util.List<String> chain = new java.util.ArrayList<String>(outer);
        chain.add(visual.id);
        for (int i = 0; i < layers.length; i++) {
            VisualsDef.Layer d = visual.layers.get(i);
            // images read from memory are loaded by refresh, once filled
            layers[i] = new LayerState(d, hasTokens(d) ? new SpriteAPI[d.images.size()] : load(d));
            if (d.isVisual()) layers[i].child = nestedChild(d, depth, chain);
            if (d.isGauge()) {
                if (d.fillImage != null) {
                    layers[i].fillSprite = Images.sprite(d.fillImage);
                    layers[i].fillView = Images.view(d.fillImage, layers[i].fillSprite);
                }
                if (d.emptyImage != null) {
                    layers[i].emptySprite = Images.sprite(d.emptyImage);
                    layers[i].emptyView = Images.view(d.emptyImage, layers[i].emptySprite);
                }
            }
        }
        endReport(nested ? "shown inside " + outer.get(outer.size() - 1) : "shown");
    }

    /** The visual inside layer {@code d}, or null (unknown, inside itself, or too deep: logged once). */
    private VisualState nestedChild(VisualsDef.Layer d, int depth, java.util.List<String> chain) {
        VisualsDef.Visual v = Saga.content() == null ? null : Saga.content().visuals.get(d.visual);
        String why = v == null ? "doesn't exist"
                : chain.contains(v.id) ? "would be inside itself"
                : depth + 1 > VisualsDef.MAX_NESTING ? "is nested deeper than " + VisualsDef.MAX_NESTING : null;
        if (why != null) {
            SagaLog.warnOnce("visual-nest:" + visual.id + ":" + d.visual,"visual \"" + visual.id + "\": the visual \"" + d.visual + "\" in layer " + (d.id == null ? "" : d.id) + " " + why + "; the layer draws nothing");
            return null;
        }
        return new VisualState(v, dialog, depth + 1, chain);
    }

    private void initFocus() {
        // a fixed focus if one is given; else, with follow points, the focus follows the mouse from the start
        boolean fixed = !Float.isNaN(visual.focus), follows = !fixed && visual.followX.length > 0;
        focusFrom = focusTo = fixed ? visual.focus : 0f;
        weightFrom = weightTo = fixed || follows ? 1f : 0f;
        followFrom = followTo = follows ? 1f : 0f;
    }

    /** Dev report of the images loaded for one showing or swap (null outside dev mode). */
    private StringBuilder report;
    private int reportCount;
    private double reportMs;

    /** The look's images (loaded once, kept for the session; dev mode reports each). */
    SpriteAPI[] load(VisualsDef.Look look) {
        SpriteAPI[] s = new SpriteAPI[look.images.size()];
        for (int i = 0; i < s.length; i++) {
            String ref = look.images.get(i);
            Textures.takeNote();
            long t0 = System.nanoTime();
            s[i] = Images.sprite(ref);
            double ms = (System.nanoTime() - t0) / 1e6;
            String n = Textures.takeNote();
            if (report != null) {
                reportCount++;
                reportMs += ms;
                report.append(report.length() > 0 ? "; " : "").append(ref).append(": ").append(n == null ? "?" : n);
            }
        }
        return s;
    }

    private void startReport() {
        boolean dev;
        try {
            dev = Global.getSettings().isDevMode();
        } catch (Throwable t) {
            dev = false;
        }
        report = dev ? new StringBuilder() : null;
        reportCount = 0;
        reportMs = 0;
    }

    private void endReport(String what) {
        if (report != null && reportCount > 0)
            SagaLog.info("visuals (dev): " + visual.id + " " + what + ": " + reportCount + " image(s), "
                    + Math.round(reportMs * 10.0) / 10.0 + " ms in total: " + report);
        report = null;
    }

    private static boolean hasTokens(VisualsDef.Look look) {
        for (String r : look.images) if (lastai.sagalib.core.Tokens.has(r)) return true;
        return false;
    }

    /** False when nothing of the visual could be found (nothing would be drawn). Text and memory-driven layers count. */
    public boolean hasImage() {
        for (LayerState l : layers) if (l.def.isText() || l.def.isGauge() || (l.def.dynamic() && !l.def.isVisual()) || (l.child != null && l.child.hasImage())) return true;
        for (SpriteAPI s : base) if (s != null) return true;
        for (LayerState l : layers) for (SpriteAPI s : l.sprites) if (s != null) return true;
        return false;
    }

    /** True when the visual follows the mouse: parallax, or a focus that follows it. */
    boolean usesParallax() {
        if (visual.parallax > 0 || visual.followX.length > 0) return true;
        for (VisualsDef.Layer l : visual.layers) if (l.parallax > 0) return true;
        return false;
    }

    /** A nested visual's clock (its parent looks at memory for it and moves it with the mouse). */
    private void tick(float amount) {
        time += amount;
        for (LayerState l : layers) if (l.child != null) l.child.tick(amount);
    }

    public void advance(float amount) {
        for (LayerState l : layers) if (l.child != null) l.child.tick(amount);
        time += amount;
        sinceRefresh += amount;
        if (sinceRefresh >= REFRESH) {
            sinceRefresh = 0;
            try {
                refresh(false);
            } catch (Throwable t) {
                SagaLog.errorOnce("visual-refresh:" + visual.id, "visual \"" + visual.id + "\": reading memory for its dynamic layers failed", t);
            }
        }
        if (!usesParallax()) return;
        float tx = 0, ty = 0;
        try {
            // the mouse in UI pixels (Mouse gives screen pixels; the UI is scaled by the screen scale)
            float scale = Math.max(0.01f, Global.getSettings().getScreenScaleMult());
            float mx = Mouse.getX() / scale, my = Mouse.getY() / scale;
            float[] z = zone();
            if ("motion".equals(visual.parallaxMode)) {
                float dx = Float.isNaN(lastMx) ? 0 : mx - lastMx, dy = Float.isNaN(lastMy) ? 0 : my - lastMy;
                lastMx = mx;
                lastMy = my;
                pushX = Formats.motion(pushX, dx, (z[2] + z[3]) / 2f, amount, visual.parallaxReturn);
                pushY = Formats.motion(pushY, dy, (z[4] + z[5]) / 2f, amount, visual.parallaxReturn);
                tx = pushX;
                ty = pushY;
            } else {
                tx = Formats.mouseAxis(mx, z[0], z[2], z[3]);
                ty = Formats.mouseAxis(my, z[1], z[5], z[4]);
            }
        } catch (Throwable ignored) {
            // no mouse: no parallax
        }
        mouseX = Formats.ease(mouseX, tx, amount);
        mouseY = Formats.ease(mouseY, ty, amount);
    }

    /**
     * Swaps layer {@code layerId}: "hide", "show", an image reference or the id of a visual (the
     * layer takes that visual's images and animation), cross-faded over {@code fade} seconds.
     * Returns an error message, or null when it worked.
     */
    public String swap(String layerId, String what, float fade) {
        LayerState l = null;
        for (LayerState s : layers) if (layerId.equals(s.def.id)) l = s;
        if (l == null) return "visual \"" + visual.id + "\" has no layer \"" + layerId + "\"";
        if ((l.def.isVisual() || l.def.isGauge() || l.def.isText()) && !"hide".equals(what) && !"show".equals(what) && !"reset".equals(what))
            return "layer \"" + layerId + "\" of visual \"" + visual.id + "\" is a " + l.def.type + " layer: SF_Layer can only show, hide or reset it (it follows memory)";
        l.prevLook = l.look;
        l.prevSprites = l.sprites;
        l.prevViews = l.views;
        l.prevHidden = l.hidden;
        l.since = time;
        l.fade = Math.max(0f, fade);
        if ("hide".equals(what)) {
            l.hidden = true;
            return null;
        }
        if ("show".equals(what)) {
            l.hidden = false;
            return null;
        }
        if ("reset".equals(what)) {
            l.look = l.def;
            startReport();
            if (hasTokens(l.def)) {
                // memory-driven: the next look at memory loads what it says now
                l.sprites = new SpriteAPI[l.def.images.size()];
                l.refs = null;
            } else l.sprites = load(l.def);
            l.views = views(l.def, l.sprites);
            endReport("layer " + layerId + " reset");
            l.hidden = l.def.hidden;
            return null;
        }
        VisualsDef.Visual named = Saga.content() == null ? null : Saga.content().visuals.get(what);
        VisualsDef.Look look;
        if (named != null) look = named;
        else {
            VisualsDef.Look one = new VisualsDef.Look();
            one.images.add(what);
            one.fit = l.def.fit;
            one.tint = l.def.tint;
            look = one;
        }
        startReport();
        SpriteAPI[] s = load(look);
        endReport("layer " + layerId + " swapped to " + what);
        boolean any = false;
        for (SpriteAPI x : s) any |= x != null;
        if (!any) {
            l.since = -1f;
            return "image or visual \"" + what + "\" not found";
        }
        l.look = look;
        l.sprites = s;
        l.views = views(look, s);
        l.hidden = false;
        return null;
    }
}
