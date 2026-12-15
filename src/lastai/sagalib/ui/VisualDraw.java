package lastai.sagalib.ui;

import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.util.Misc;
import lastai.sagalib.core.Anim;
import lastai.sagalib.core.Formats;
import lastai.sagalib.core.Shapes;
import lastai.sagalib.model.VisualsDef;
import org.lwjgl.opengl.GL11;

import java.awt.Color;

/**
 * Draws a visual (SagaLib 1.5) in a box on screen: the background in its frame (square or rounded
 * corners as one textured triangle fan, a soft edge as a ring fading to transparent), the layers on
 * top (each clipped to the box, normal or additive, with its own animation and parallax), then the
 * border. Animations: the frame, sheet cell, pan/zoom, cross-fade or pulse for the time since the
 * visual appeared. Plain OpenGL 1.1 calls, as vanilla's own custom renderers use; the GL state is
 * saved and restored around it.
 */
public final class VisualDraw {
    private VisualDraw() {}

    /** What an animation shows at a time: images a (and b mixed in), sheet cell, pan/zoom, brightness. */
    static final class Frame {
        int a, b = -1;
        float mix, bright = 1f, zoom = 1f, panX, panY;
        float[] cell;
    }

    static Frame frame(VisualsDef.Look v, int count, float t) {
        Frame f = new Frame();
        String anim = v.animation;
        if ("frames".equals(anim)) f.a = Anim.frame(t, v.fps, count, v.loop);
        else if ("sheet".equals(anim)) f.cell = Anim.sheetCell(Anim.frame(t, v.fps, v.frameCount(), v.loop), v.columns, v.rows);
        else if ("pan".equals(anim)) {
            float p = Anim.pingPong(t, v.seconds);
            f.zoom = 1f + (v.zoom - 1f) * p;
            f.panX = v.panX * p;
            f.panY = v.panY * p;
        } else if ("slideshow".equals(anim)) {
            float[] s = Anim.slide(t, v.hold, v.fade, count, "once".equals(v.loop));
            f.a = (int) s[0];
            f.b = (int) s[1];
            f.mix = s[2];
        } else if ("pulse".equals(anim)) {
            f.bright = 1f - v.depth * (0.5f - 0.5f * (float) Math.cos(Math.PI * 2 * t / v.seconds));
        }
        return f;
    }

    /** Draws the visual of {@code s} in x,y,w,h (bottom-left origin, UI pixels). */
    private static boolean probed;

    /**
     * Dev mode, once: whether the game's screen has a stencil buffer (it would let a whole visual fill a
     * curved gauge shape; without one only square-cornered clipping works). The answer goes to the log.
     */
    private static void probeStencil() {
        probed = true;
        try {
            if (!com.fs.starfarer.api.Global.getSettings().isDevMode()) return;
            int bits = GL11.glGetInteger(GL11.GL_STENCIL_BITS);
            lastai.sagalib.SagaLog.info("visuals (dev): the screen has " + bits + " stencil bits" + (bits > 0 ? " (masks into curved shapes are possible)" : " (no stencil: only square clipping)"));
        } catch (Throwable t) {
            lastai.sagalib.SagaLog.info("visuals (dev): stencil bits unknown: " + t);
        }
    }

    public static void draw(VisualState s, float x, float y, float w, float h, float alpha) {
        if (s == null || alpha <= 0 || w <= 0 || h <= 0) return;
        if (!probed) probeStencil();
        VisualsDef.Visual v = s.visual;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_SCISSOR_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            float dw = w, dh = h;
            int firstAt = firstOf(s.base);
            SpriteAPI first = firstAt < 0 ? null : s.base[firstAt];
            Frame f = frame(v, s.base.length, s.time);
            if (first != null && "contain".equals(v.fit)) {
                float[] fc = Shapes.inView(viewOf(s.baseViews, firstAt), f.cell);
                float[] c = Shapes.containBox(cellW(first, fc), cellH(first, fc), w, h);
                dw = c[0];
                dh = c[1];
            }
            float cx = x + w / 2f, cy = y + h / 2f;
            float[] outer = Shapes.outline(dw, dh, v.radius);
            float bright = f.bright;
            float[] tint = rgba(v.tint, null);
            float design = v.designWidth();
            float boxScale = design > 0 ? dw / design : 1f;
            // parallax of the background: zoomed in just enough to move without showing an edge,
            // then moved by exactly its parallax in pixels (scaled with the box, like the layers)
            float pz = 1f, pdx = 0, pdy = 0;
            if (v.parallax > 0) {
                float px = v.parallax * boxScale;
                pz = 1f + 2f * px / Math.max(1f, Math.min(dw, dh));
                float[] pan = Formats.backgroundPan(v.parallaxStyle, s.mouseX, s.mouseY);
                pdx = -pan[0] * px;
                pdy = pan[1] * px;
            }
            float bgBlur = s.blurAt(v.parallax, v.blur) * boxScale;
            // the soft edge scales with the box too, and never takes more than a quarter of a side
            // (run 15: a 220 visual with a 24 px soft edge shown as a 52 px icon was nearly all edge)
            float soft = Math.min(v.soft * boxScale, Math.min(dw, dh) / 4f);
            SpriteAPI sa = f.a < s.base.length ? s.base[f.a] : null;
            if (sa != null) {
                float[] ca = Shapes.inView(viewOf(s.baseViews, f.a), f.cell);
                picture(sa, Shapes.flip(Shapes.shiftRegion(region(v, sa, ca, dw, dh, f.zoom * pz, f.panX, f.panY), pdx, pdy, dw, dh, ca), v.flip),
                        outer, dw, dh, cx, cy, soft, tint, bright, alpha, bgBlur, ca);
            }
            if (f.b >= 0 && f.b != f.a && f.mix > 0 && f.b < s.base.length && s.base[f.b] != null) {
                float[] cb = viewOf(s.baseViews, f.b);
                picture(s.base[f.b], Shapes.flip(Shapes.shiftRegion(region(v, s.base[f.b], cb, dw, dh, pz, 0, 0), pdx, pdy, dw, dh, cb), v.flip),
                        outer, dw, dh, cx, cy, soft, tint, bright, alpha * f.mix, bgBlur, cb);
            }

            float[] box = {cx - dw / 2f, cy - dh / 2f, dw, dh};
            for (VisualState.LayerState l : s.layers) layer(s, l, box, boxScale, alpha);

            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            if (v.border > 0) {
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                float[] bc = rgba(v.borderColor, Misc.getBasePlayerColor());
                ring(outer, Shapes.inset(outer, dw, dh, v.border), cx, cy, bc, bc, alpha);
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    /**
     * One layer. During an SF_Layer swap or a dynamic change ({@link Anim#change}) the look before
     * is drawn going out (faded, or squeezed for a flip) and the new one coming in (faded, opened,
     * or sliding from its offset).
     */
    private static void layer(VisualState s, VisualState.LayerState l, float[] box, float boxScale, float alpha) {
        float t = s.time;
        // reactions: {dx, dy, alpha ×, flash, 1 = a pop layer not playing (hidden)}
        float[] fx = reactions(s, l, box, boxScale);
        if (fx[4] > 0) return;
        alpha *= fx[2];
        float[] ch = {0f, 1f, 1f, 1f, 0f};
        if (l.since >= 0) {
            // a delayed change waits at its start (p 0) until its time comes
            float p = l.fade <= 0 ? (t >= l.since ? 1f : 0f) : Math.max(0f, Math.min(1f, (t - l.since) / l.fade));
            if (p < 1f) {
                ch = Anim.change(l.kind, p);
                if (!l.prevHidden && ch[0] > 0 && ch[1] > 0) {
                    if (l.def.isVisual()) nestedLook(s, l, box, boxScale, alpha * ch[0], ch[1], 0, 0);
                    else if (l.def.isGauge()) gaugeLook(s, l, box, boxScale, alpha * ch[0], ch[1], 0, 0);
                    else if (l.def.isText()) textLook(s, l, l.prevHandle, box, boxScale, alpha * ch[0], ch[1], 0, 0);
                    else if (l.prevSprites != null) layerLook(s, l, l.prevLook, l.prevSprites, l.prevViews, t, box, boxScale, alpha * ch[0], ch[1], 0, 0);
                }
            } else {
                l.prevSprites = null;
                l.prevViews = null;
                l.prevLook = null;
                l.prevHandle = null;
                l.prevText = null;
            }
        }
        if (l.hidden || ch[2] <= 0 || ch[3] <= 0) return;
        // a slide comes in from its offset (fractions of the box; y from the top)
        float ox = l.def.fromX * box[2] * ch[4] + fx[0], oy = -l.def.fromY * box[3] * ch[4] + fx[1];
        if (l.def.isVisual()) {
            nestedLook(s, l, box, boxScale, alpha * ch[2], ch[3], ox, oy);
            return;
        }
        if (l.def.isGauge()) {
            gaugeLook(s, l, box, boxScale, alpha * ch[2], ch[3], ox, oy);
            return;
        }
        if (l.def.isText()) {
            textLook(s, l, l.handle, box, boxScale, alpha * ch[2], ch[3], ox, oy);
            return;
        }
        float lt = l.since >= 0 && l.look != l.def ? t - l.since : t;
        layerLook(s, l, l.look, l.sprites, l.views, lt, box, boxScale, alpha * ch[2], ch[3], ox, oy);
        if (fx[3] > 0) {
            // a flash: the same picture again, added on top (brightens towards white)
            flashing = true;
            try {
                layerLook(s, l, l.look, l.sprites, l.views, lt, box, boxScale, alpha * ch[2] * fx[3], ch[3], ox, oy);
            } finally {
                flashing = false;
            }
        }
    }

    /** True while a flash draws a layer's picture a second time, additively. */
    private static boolean flashing;

    /**
     * What a layer's reactions do now ({@link VisualsDef.React}): {dx, dy (UI pixels), alpha ×,
     * flash strength, 1 when the layer has a pop that isn't playing (so it isn't drawn)}.
     */
    static float[] reactions(VisualState s, VisualState.LayerState l, float[] box, float boxScale) {
        float[] out = {0f, 0f, 1f, 0f, 0f};
        boolean hasPop = false, popping = false;
        for (int i = 0; i < l.def.reacts.size(); i++) {
            VisualsDef.React x = l.def.reacts.get(i);
            boolean pop = "pop".equals(x.type);
            hasPop |= pop;
            float since = l.reactSince[i];
            if (since < 0) {
                continue;
            }
            float p = (s.time - since) / x.seconds;
            if (p >= 1f) continue;
            if (p < 0f) {
                // waiting for its delay: an entrance waits out of sight; the others haven't started
                if ("enter".equals(x.type)) {
                    out[0] += x.fromX * box[2];
                    out[1] += -x.fromY * box[3];
                    out[2] = 0f;
                }
                continue;
            }
            if ("shake".equals(x.type)) out[0] += x.amount * boxScale * (float) Math.sin(p * Math.PI * 8) * (1f - p);
            else if ("bump".equals(x.type)) {
                float k = (float) Math.sin(p * Math.PI);
                out[0] += x.fromX * box[2] * k;
                out[1] += -x.fromY * box[3] * k;
            } else if ("enter".equals(x.type)) {
                float e = p * p * (3f - 2f * p);
                out[0] += x.fromX * box[2] * (1f - e);
                out[1] += -x.fromY * box[3] * (1f - e);
                out[2] *= e;
            } else if ("flash".equals(x.type)) out[3] = Math.max(out[3], 1f - p);
            else if (pop) {
                popping = true;
                out[1] += x.amount * boxScale * (1f - (1f - p) * (1f - p));
                out[2] *= p < 0.1f ? p / 0.1f : p > 0.6f ? 1f - (p - 0.6f) / 0.4f : 1f;
            }
        }
        if (hasPop && !popping) out[4] = 1f;
        return out;
    }

    /** How many turned (rotated or flipping) nested visuals are being drawn: inside them, inner scissors are skipped. */
    private static int turnedDepth;

    /** The size a visual has when nothing else says: its own width × height, else its format's, else 480 × 300. */
    static float[] naturalSize(VisualsDef.Visual v) {
        float[] f = Formats.size(v.format);
        float w = v.width > 0 ? v.width : f[0] > 0 ? f[0] : 480f;
        float h = v.height > 0 ? v.height : f[1] > 0 ? f[1] : 300f;
        return new float[]{w, h};
    }

    /**
     * A nested visual (a layer of type visual): drawn whole in the layer's rectangle (its width or
     * height keeps the visual's ratio when only one is given), clipped to the outer box, turned and
     * squeezed with the layer. Its own layers move with it, not with the mouse.
     */
    private static void nestedLook(VisualState s, VisualState.LayerState l, float[] box, float boxScale, float alpha, float squeeze, float ox, float oy) {
        VisualState c = l.child;
        if (c == null || alpha <= 0) return;
        VisualsDef.Layer def = l.def;
        float[] nat = naturalSize(c.visual);
        float lw, lh;
        if (def.width > 0 && def.height > 0) {
            lw = def.width;
            lh = def.height;
        } else if (def.width > 0) {
            lw = def.width;
            lh = def.width * nat[1] / nat[0];
        } else if (def.height > 0) {
            lh = def.height;
            lw = def.height * nat[0] / nat[1];
        } else {
            lw = nat[0];
            lh = nat[1];
        }
        lw *= def.scale * boxScale;
        lh *= def.scale * boxScale;
        float dx = s.mouseX * def.parallax * boxScale + ox, dy = s.mouseY * def.parallax * boxScale + oy;
        float[] rect = Formats.layerRect(def.anchor, def.x, def.y, lw, lh, box, dx, dy);
        float a = alpha * def.opacity;
        boolean turned = def.rotation % 360f != 0f || squeeze != 1f;
        float cx = (rect[0] + rect[2]) / 2f, cy = (rect[1] + rect[3]) / 2f;
        int[] saved = scissor(box);
        if (turned) {
            GL11.glPushMatrix();
            GL11.glTranslatef(cx, cy, 0);
            if (def.rotation != 0) GL11.glRotatef(def.rotation, 0, 0, 1);
            if (squeeze != 1f) GL11.glScalef(squeeze, 1f, 1f);
            GL11.glTranslatef(-cx, -cy, 0);
            turnedDepth++;
        }
        try {
            draw(c, rect[0], rect[1], lw, lh, a);
        } finally {
            if (turned) {
                turnedDepth--;
                GL11.glPopMatrix();
            }
            unscissor(saved);
        }
        if (def.border > 0) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            layerBorder(rect, box, new float[]{(rect[0] + rect[2]) / 2f, (rect[1] + rect[3]) / 2f, def.rotation, squeeze, 1f}, null, def.border * boxScale, rgba(def.borderColor, Misc.getBasePlayerColor()), a);
        }
    }

    /** Gauge geometry for one shape and size: {outline, inner (inside the border), body triangles, smoothing ring, border ring}; reused frame to frame. */
    private static final java.util.Map<String, float[][]> GAUGES = new java.util.HashMap<String, float[][]>();

    private static float[][] gaugeGeometry(String shape, float w, float h, float radius, float border, float feather) {
        String key = shape + '|' + Math.round(w * 4) + '|' + Math.round(h * 4) + '|' + Math.round(radius * 4) + '|' + Math.round(border * 4) + '|' + Math.round(feather * 4);
        float[][] g = GAUGES.get(key);
        if (g != null) return g;
        float[] outline = lastai.sagalib.core.Gauge.outline(shape, w, h, radius);
        float b = Math.min(border, Math.min(w, h) / 4f);
        float[] inner = b > 0 ? lastai.sagalib.core.Gauge.offset(outline, -b) : outline;
        float[] edgeOf = b > 0 ? outline : inner;
        g = new float[][]{outline, inner, lastai.sagalib.core.Gauge.triangulate(inner, 1f),
                lastai.sagalib.core.Gauge.ring(edgeOf, 1f, lastai.sagalib.core.Gauge.offset(edgeOf, feather), 0f),
                b > 0 ? lastai.sagalib.core.Gauge.ring(inner, 1f, outline, 1f) : null};
        if (GAUGES.size() > 256) GAUGES.clear();
        GAUGES.put(key, g);
        return g;
    }

    /**
     * A gauge layer: a bar (one gauge, value / max) or a row of icons (max icons sharing the value,
     * in fill order along the direction). Each gauge: its shape filled up to its fraction (colour,
     * gradient or image), the rest empty (colour, image or nothing), a border along the outline, and a
     * one-pixel ring fading out around it so the edges are smooth. Turned and squeezed with the layer.
     */
    private static void gaugeLook(VisualState s, VisualState.LayerState l, float[] box, float boxScale, float alpha, float squeeze, float ox, float oy) {
        VisualsDef.Layer def = l.def;
        float a = alpha * def.opacity;
        if (a <= 0) return;
        boolean icons = "icons".equals(def.type);
        boolean vertical = "up".equals(def.direction) || "down".equals(def.direction);
        float iw = def.width * def.scale * boxScale, ih = def.height * def.scale * boxScale;
        int n = icons ? Math.max(0, Math.min(lastai.sagalib.core.Gauge.MAX_ICONS, (int) Math.ceil(l.gaugeMax - 1e-4f))) : 1;
        if (n == 0 || iw <= 0 || ih <= 0) return;
        float gap = def.gap * def.scale * boxScale;
        float lw = icons && !vertical ? n * iw + (n - 1) * gap : iw;
        float lh = icons && vertical ? n * ih + (n - 1) * gap : ih;
        float dx = s.mouseX * def.parallax * boxScale + ox, dy = s.mouseY * def.parallax * boxScale + oy;
        float[] rect = Formats.layerRect(def.anchor, def.x, def.y, lw, lh, box, dx, dy);
        float cx = (rect[0] + rect[2]) / 2f, cy = (rect[1] + rect[3]) / 2f;
        float value = s.gaugeNow(l);
        float[] fr = icons ? lastai.sagalib.core.Gauge.icons(value, n) : new float[]{lastai.sagalib.core.Gauge.fraction(value, l.gaugeMax)};
        float feather = 1f / Math.max(0.01f, com.fs.starfarer.api.Global.getSettings().getScreenScaleMult());
        float[][] g = gaugeGeometry(def.shape, iw, ih, def.radius * boxScale, def.border * boxScale, feather);
        float[] white = {1, 1, 1, 1};
        float[] fill = def.fillColor != null ? rgba(def.fillColor, null) : l.fillSprite != null ? white : rgba(null, Misc.getBasePlayerColor());
        float[] fill2 = def.fillColor2 != null ? rgba(def.fillColor2, null) : null;
        if (fill2 != null && "value".equals(def.gradient)) {
            // one colour for the whole fill: fillColor when full, fillColor2 when empty
            float k = lastai.sagalib.core.Gauge.fraction(value, icons ? n : l.gaugeMax);
            fill = new float[]{fill2[0] + (fill[0] - fill2[0]) * k, fill2[1] + (fill[1] - fill2[1]) * k, fill2[2] + (fill[2] - fill2[2]) * k, fill2[3] + (fill[3] - fill2[3]) * k};
            fill2 = null;
        }
        float[] empty = def.emptyColor != null ? rgba(def.emptyColor, null) : l.emptySprite != null ? white : null;
        float[] edge = rgba(def.borderColor, Misc.getBasePlayerColor());
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        int[] saved = scissor(box);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(cx, cy, 0);
            if (def.rotation != 0) GL11.glRotatef(def.rotation, 0, 0, 1);
            if (squeeze != 1f) GL11.glScalef(squeeze, 1f, 1f);
            for (int i = 0; i < n; i++) {
                float pos = i * ((vertical ? ih : iw) + gap) + (vertical ? ih : iw) / 2f;
                float gx = 0, gy = 0;
                if (!vertical) gx = "left".equals(def.direction) ? lw / 2f - pos : -lw / 2f + pos;
                else gy = "down".equals(def.direction) ? lh / 2f - pos : -lh / 2f + pos;
                float f = fr[i];
                float[] filled = lastai.sagalib.core.Gauge.cut(g[2], def.direction, iw, ih, f, true);
                float[] rest = lastai.sagalib.core.Gauge.cut(g[2], def.direction, iw, ih, f, false);
                tris(filled, gx, gy, iw, ih, def.direction, fill, fill2, l.fillSprite, l.fillView, a);
                tris(rest, gx, gy, iw, ih, def.direction, empty, null, l.emptySprite, l.emptyView, a);
                if (g[4] != null) {
                    tris(g[4], gx, gy, iw, ih, def.direction, edge, null, null, null, a);
                    tris(g[3], gx, gy, iw, ih, def.direction, edge, null, null, null, a);
                } else {
                    tris(lastai.sagalib.core.Gauge.cut(g[3], def.direction, iw, ih, f, true), gx, gy, iw, ih, def.direction, fill, fill2, l.fillSprite, l.fillView, a);
                    tris(lastai.sagalib.core.Gauge.cut(g[3], def.direction, iw, ih, f, false), gx, gy, iw, ih, def.direction, empty, null, l.emptySprite, l.emptyView, a);
                }
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            unscissor(saved);
        }
    }

    /**
     * Triangles x, y, k of one gauge centred at gx, gy: coloured (a gradient from {@code c} to
     * {@code c2} along the fill direction) and, with a sprite, textured with the image stretched
     * over the gauge's w × h (its view: a crop). Alpha × k. Nothing when there is neither colour nor image.
     */
    private static void tris(float[] t, float gx, float gy, float w, float h, String direction, float[] c, float[] c2,
                             SpriteAPI sprite, float[] view, float alpha) {
        if (t == null || t.length == 0 || (c == null && sprite == null)) return;
        float[] col = c != null ? c : new float[]{1, 1, 1, 1};
        float tw = 1, th = 1;
        if (sprite != null) {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            sprite.bindTexture();
            tw = sprite.getTextureWidth();
            th = sprite.getTextureHeight();
        } else GL11.glDisable(GL11.GL_TEXTURE_2D);
        float[] vw = view != null ? view : new float[]{0, 0, 1, 1};
        GL11.glBegin(GL11.GL_TRIANGLES);
        for (int i = 0; i + 3 <= t.length; i += 3) {
            float x = t[i], y = t[i + 1], k = t[i + 2];
            float r = col[0], g = col[1], b = col[2], al = col[3];
            if (c2 != null) {
                float p = Shapes.clamp(lastai.sagalib.core.Gauge.along(direction, x, y, w, h), 0f, 1f);
                r += (c2[0] - r) * p;
                g += (c2[1] - g) * p;
                b += (c2[2] - b) * p;
                al += (c2[3] - al) * p;
            }
            GL11.glColor4f(r, g, b, al * alpha * k);
            if (sprite != null) {
                float u = Shapes.clamp((x + w / 2f) / w, 0f, 1f), v = Shapes.clamp((h / 2f - y) / h, 0f, 1f);
                float uu = vw[0] + u * (vw[2] - vw[0]), vv = vw[1] + v * (vw[3] - vw[1]);
                GL11.glTexCoord2f(uu * tw, (1f - vv) * th);
            }
            GL11.glVertex2f(gx + x, gy + y);
        }
        GL11.glEnd();
    }

    /** An image layer; {@code squeeze} scales its width around its centre (a flip), {@code ox, oy} move it (a slide). */
    private static void layerLook(VisualState s, VisualState.LayerState ls, VisualsDef.Look look, SpriteAPI[] sprites, float[][] views, float t,
                                  float[] box, float boxScale, float alpha, float squeeze, float ox, float oy) {
        if (sprites == null || sprites.length == 0 || alpha <= 0) return;
        VisualsDef.Layer def = ls.def;
        Frame f = frame(look, sprites.length, t);
        SpriteAPI sa = f.a < sprites.length ? sprites[f.a] : null;
        if (sa == null) return;
        float[] ca = Shapes.inView(viewOf(views, f.a), f.cell);
        float lw = (def.width > 0 ? def.width : cellW(sa, ca)) * def.scale * boxScale;
        float lh = (def.height > 0 ? def.height : cellH(sa, ca)) * def.scale * boxScale;
        float dx = s.mouseX * def.parallax * boxScale + ox, dy = s.mouseY * def.parallax * boxScale + oy;
        float[] rect = def.origin != null ? Formats.layerRectAt(def.origin[0], def.origin[1], def.x, def.y, lw, lh, box, dx, dy)
                : Formats.layerRect(def.anchor, def.x, def.y, lw, lh, box, dx, dy);
        float[] clipBox = {box[0], box[1], box[0] + box[2], box[1] + box[3]};
        // the pose (#97): turned, grown and laid on its plane around its origin (else its centre)
        float angle = def.posed() ? s.angleNow(ls) : def.rotation;
        float grow = def.posed() ? s.growNow(ls) : 1f;
        float px = def.origin != null ? rect[0] + def.origin[0] * lw : (rect[0] + rect[2]) / 2f;
        float py = def.origin != null ? rect[3] - def.origin[1] * lh : (rect[1] + rect[3]) / 2f;
        float[] m = def.plane != null ? lastai.sagalib.core.Pose.yUp(lastai.sagalib.core.Pose.plane(def.plane[0], def.plane[1], def.plane[2], def.plane[3])) : null;
        float[] pose = {px, py, angle, squeeze * grow, grow};
        float[] tint = rgba(look.tint != null ? look.tint : def.tint, null);
        float a = alpha * def.opacity;
        float blur = s.blurAt(def.parallax, def.blur) * boxScale;
        String flip = look.flip != null && !look.flip.isEmpty() ? look.flip : def.flip;
        boolean turned = angle % 360f != 0f || squeeze != 1f || grow != 1f || m != null;
        if (flashing || "additive".equals(def.blend)) GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        else GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        float[] uv = Shapes.flip(region(look, sa, ca, lw, lh, f.zoom, f.panX, f.panY), flip);
        if (!turned) quad(sa, uv, rect, clipBox, tint, f.bright, a, blur, ca);
        else turnedQuad(sa, uv, rect, box, pose, m, tint, f.bright, a, blur, ca);
        if (f.b >= 0 && f.b != f.a && f.mix > 0 && f.b < sprites.length && sprites[f.b] != null) {
            float[] cb = viewOf(views, f.b);
            float[] uvb = Shapes.flip(region(look, sprites[f.b], cb, lw, lh, 1f, 0, 0), flip);
            if (!turned) quad(sprites[f.b], uvb, rect, clipBox, tint, f.bright, a * f.mix, blur, cb);
            else turnedQuad(sprites[f.b], uvb, rect, box, pose, m, tint, f.bright, a * f.mix, blur, cb);
        }
        if (def.border > 0) {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            layerBorder(rect, box, pose, m, def.border * boxScale, rgba(def.borderColor, Misc.getBasePlayerColor()), a);
        }
    }

    /**
     * An image layer's border: a band {@code width} wide inside the layer's edge, turned and squeezed
     * with it (a flipping card's border flips too), clipped to the box like the layer.
     */
    private static void layerBorder(float[] rect, float[] box, float[] pose, float[] plane, float width, float[] color, float alpha) {
        float x0 = Math.min(rect[0], rect[2]), y0 = Math.min(rect[1], rect[3]), x1 = Math.max(rect[0], rect[2]), y1 = Math.max(rect[1], rect[3]);
        float b = Math.min(width, Math.min(x1 - x0, y1 - y0) / 2f);
        if (b <= 0 || alpha <= 0) return;
        int[] saved = scissor(box);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        try {
            posed(pose, plane);
            GL11.glColor4f(color[0], color[1], color[2], color[3] * alpha);
            GL11.glBegin(GL11.GL_QUADS);
            band(x0, y1 - b, x1, y1);      // top
            band(x0, y0, x1, y0 + b);      // bottom
            band(x0, y0 + b, x0 + b, y1 - b); // left
            band(x1 - b, y0 + b, x1, y1 - b); // right
            GL11.glEnd();
        } finally {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glPopMatrix();
            unscissor(saved);
        }
    }

    private static void band(float x0, float y0, float x1, float y1) {
        GL11.glVertex2f(x0, y0);
        GL11.glVertex2f(x1, y0);
        GL11.glVertex2f(x1, y1);
        GL11.glVertex2f(x0, y1);
    }

    private static final java.nio.FloatBuffer PLANE = org.lwjgl.BufferUtils.createFloatBuffer(16);

    /**
     * The pose's transform (multiplied onto the current matrix): around the point {px, py}, laid on the
     * plane (y-up {a, b, c, d}, or null), turned {@code angle} degrees counter-clockwise, scaled {sx, sy}.
     * {@code pose}: {px, py, angle, sx, sy}.
     */
    private static void posed(float[] pose, float[] plane) {
        GL11.glTranslatef(pose[0], pose[1], 0);
        if (plane != null) {
            PLANE.clear();
            PLANE.put(new float[]{plane[0], plane[1], 0, 0, plane[2], plane[3], 0, 0, 0, 0, 1, 0, 0, 0, 0, 1});
            PLANE.flip();
            GL11.glMultMatrix(PLANE);
        }
        if (pose[2] != 0) GL11.glRotatef(pose[2], 0, 0, 1);
        if (pose[3] != 1f || pose[4] != 1f) GL11.glScalef(pose[3], pose[4], 1f);
        GL11.glTranslatef(-pose[0], -pose[1], 0);
    }

    /**
     * A rotated or squeezed layer: drawn whole under an OpenGL rotation around its centre and clipped
     * to the box with a scissor (a rotated rectangle can't be cut like a square one).
     */
    private static void turnedQuad(SpriteAPI s, float[] uv, float[] rect, float[] box, float[] pose, float[] plane,
                                   float[] tint, float bright, float alpha, float blur, float[] cell) {
        int[] saved = scissor(box);
        GL11.glPushMatrix();
        try {
            posed(pose, plane);
            s.bindTexture();
            boolean blurred = blurOn(s, blur, uv[2] - uv[0], uv[3] - uv[1], rect[2] - rect[0], rect[3] - rect[1], cell);
            try {
                if (pose[2] % 90f != 0f || plane != null) featheredVertices(s, rect, uv, tint, bright, alpha);
                else quadVertices(s, new float[]{rect[0], rect[1], rect[2], rect[3], uv[0], uv[1], uv[2], uv[3]}, tint, bright, alpha);
            } finally {
                if (blurred) BlurShader.end();
            }
        } finally {
            GL11.glPopMatrix();
            unscissor(saved);
        }
    }

    /**
     * A text layer ({@link TextRenderer}): its box is the text's size times the font's scale, the
     * layer's scale and the visual's; placed by its anchor like an image layer, then drawn under an
     * OpenGL translation, rotation and scale (the game's labels draw a font only at its own size), with
     * its shadow and outline, clipped to the box with a scissor. No blur (text stays sharp).
     */
    private static void textLook(VisualState s, VisualState.LayerState l, TextRenderer.Handle h, float[] box, float boxScale,
                                 float alpha, float squeeze, float ox, float oy) {
        if (h == null || alpha <= 0) return;
        VisualsDef.Layer def = l.def;
        float k = l.textScale * def.scale * boxScale;
        float w0 = h.width(), h0 = h.height();
        if (w0 <= 0 || h0 <= 0) return;
        float dx = s.mouseX * def.parallax * boxScale + ox, dy = s.mouseY * def.parallax * boxScale + oy;
        float[] rect = Formats.layerRect(def.anchor, def.x, def.y, w0 * k, h0 * k, box, dx, dy);
        float cx = (rect[0] + rect[2]) / 2f, cy = (rect[1] + rect[3]) / 2f;
        float a = alpha * def.opacity;
        float[] col = rgba(def.color, Misc.getTextColor());
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        int[] saved = scissor(box);
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(cx, cy, 0);
            if (def.rotation != 0) GL11.glRotatef(def.rotation, 0, 0, 1);
            GL11.glScalef(k * squeeze, k, 1f);
            float x = -w0 / 2f, top = h0 / 2f;
            // a pixel of the shadow and outline is a pixel on screen, whatever the scale
            float px = 1f / Math.max(0.01f, k);
            if (def.shadow != null) {
                float[] sc = rgba(def.shadow, null);
                h.draw(x + 1.5f * px, top - 1.5f * px, new float[]{sc[0], sc[1], sc[2], sc[3] * a});
            }
            if (def.outline != null) {
                float[] oc = rgba(def.outline, null);
                float[] c = {oc[0], oc[1], oc[2], oc[3] * a};
                for (int i = -1; i <= 1; i++)
                    for (int j = -1; j <= 1; j++) if (i != 0 || j != 0) h.draw(x + i * px, top + j * px, c);
            }
            h.draw(x, top, new float[]{col[0], col[1], col[2], col[3] * a});
        } finally {
            GL11.glPopMatrix();
            unscissor(saved);
            // the label may leave its own blend and texture state
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    /**
     * Clips drawing to {@code box} {x, y, w, h} (UI pixels) with the scissor test, inside any scissor
     * box already set; returns what to put back ({@link #unscissor}).
     */
    private static int[] scissor(float[] box) {
        // inside a turned nested visual the screen-square scissor can't follow its boxes: only the outer box clips
        if (turnedDepth > 0) return null;
        boolean was = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        java.nio.IntBuffer b = org.lwjgl.BufferUtils.createIntBuffer(16);
        GL11.glGetInteger(GL11.GL_SCISSOR_BOX, b);
        int[] old = {was ? 1 : 0, b.get(0), b.get(1), b.get(2), b.get(3)};
        float m = Math.max(0.01f, com.fs.starfarer.api.Global.getSettings().getScreenScaleMult());
        int x0 = (int) Math.floor(box[0] * m), y0 = (int) Math.floor(box[1] * m);
        int x1 = (int) Math.ceil((box[0] + box[2]) * m), y1 = (int) Math.ceil((box[1] + box[3]) * m);
        if (was) {
            x0 = Math.max(x0, old[1]);
            y0 = Math.max(y0, old[2]);
            x1 = Math.min(x1, old[1] + old[3]);
            y1 = Math.min(y1, old[2] + old[4]);
        }
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x0, y0, Math.max(0, x1 - x0), Math.max(0, y1 - y0));
        return old;
    }

    private static void unscissor(int[] old) {
        if (old == null) return;
        if (old[0] == 1) GL11.glScissor(old[1], old[2], old[3], old[4]);
        else GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    /** Image i's view (a rectangle of it, Saga Forge's crops), or null for the whole image. */
    private static float[] viewOf(float[][] views, int i) {
        return views == null || i < 0 || i >= views.length ? null : views[i];
    }

    /** Blurs below this many screen pixels aren't worth the shader. */
    static final float MIN_BLUR = 0.25f;

    /**
     * Starts the blur shader for sprite {@code s}: {@code blur} screen pixels over a region
     * {@code uw} × {@code vh} (fractions of the image) drawn {@code w} × {@code h} pixels; the
     * samples stay inside the image (or the sheet's {@code cell}). False: draw sharp.
     */
    private static boolean blurOn(SpriteAPI s, float blur, float uw, float vh, float w, float h, float[] cell) {
        if (blur < MIN_BLUR || w <= 0 || h <= 0) return false;
        float tw = s.getTextureWidth(), th = s.getTextureHeight();
        float hx = s.getWidth() > 0 ? 0.5f * tw / s.getWidth() : 0, hy = s.getHeight() > 0 ? 0.5f * th / s.getHeight() : 0;
        float[] c = cell == null ? new float[]{0, 0, 1, 1} : cell;
        float[] bounds = {c[0] * tw + hx, (1f - c[3]) * th + hy, c[2] * tw - hx, (1f - c[1]) * th - hy};
        return BlurShader.begin(blur * Math.abs(uw) * tw / w, blur * Math.abs(vh) * th / h, bounds);
    }

    private static int firstOf(SpriteAPI[] s) {
        for (int i = 0; i < s.length; i++) if (s[i] != null) return i;
        return -1;
    }

    /** The size in pixels of the part of {@code s} shown: a sheet's cell and/or a view (null = the whole image). */
    private static float cellW(SpriteAPI s, float[] cell) { return cell == null ? s.getWidth() : s.getWidth() * (cell[2] - cell[0]); }

    private static float cellH(SpriteAPI s, float[] cell) { return cell == null ? s.getHeight() : s.getHeight() * (cell[3] - cell[1]); }

    /** The image part shown (fractions of the image, y from the top). */
    private static float[] region(VisualsDef.Look v, SpriteAPI s, float[] cell, float dw, float dh, float zoom, float panX, float panY) {
        String fit = "cover".equals(v.fit) ? "cover" : "stretch";
        if (cell == null) return Shapes.region(fit, s.getWidth(), s.getHeight(), dw, dh, zoom, panX, panY);
        float cw = s.getWidth() * (cell[2] - cell[0]), ch = s.getHeight() * (cell[3] - cell[1]);
        float[] r = Shapes.region(fit, cw, ch, dw, dh, zoom, panX, panY);
        float sx = cell[2] - cell[0], sy = cell[3] - cell[1];
        return new float[]{cell[0] + r[0] * sx, cell[1] + r[1] * sy, cell[0] + r[2] * sx, cell[1] + r[3] * sy};
    }

    /** A layer's textured rectangle, clipped to the box. */
    private static void quad(SpriteAPI s, float[] uv, float[] rect, float[] box, float[] tint, float bright, float alpha,
                             float blur, float[] cell) {
        float[] c = Shapes.clip(rect, box, uv);
        if (c == null) return;
        s.bindTexture();
        boolean blurred = blurOn(s, blur, uv[2] - uv[0], uv[3] - uv[1], rect[2] - rect[0], rect[3] - rect[1], cell);
        try {
            quadVertices(s, c, tint, bright, alpha);
        } finally {
            if (blurred) BlurShader.end();
        }
    }

    private static void quadVertices(SpriteAPI s, float[] c, float[] tint, float bright, float alpha) {
        float tw = s.getTextureWidth(), th = s.getTextureHeight();
        float cr = (tint == null ? 1 : tint[0]) * bright, cg = (tint == null ? 1 : tint[1]) * bright, cb = (tint == null ? 1 : tint[2]) * bright;
        GL11.glColor4f(cr, cg, cb, (tint == null ? 1 : tint[3]) * alpha);
        GL11.glBegin(GL11.GL_QUADS);
        // texture y runs bottom-up (vanilla's sheet maths); v here runs from the top
        GL11.glTexCoord2f(c[4] * tw, (1f - c[7]) * th);
        GL11.glVertex2f(c[0], c[1]);
        GL11.glTexCoord2f(c[6] * tw, (1f - c[7]) * th);
        GL11.glVertex2f(c[2], c[1]);
        GL11.glTexCoord2f(c[6] * tw, (1f - c[5]) * th);
        GL11.glVertex2f(c[2], c[3]);
        GL11.glTexCoord2f(c[4] * tw, (1f - c[5]) * th);
        GL11.glVertex2f(c[0], c[3]);
        GL11.glEnd();
    }

    /**
     * A rotated quad with anti-aliased edges: the game draws without multisampling, so a tilted edge
     * of opaque pixels comes out as stairs. The quad is drawn with a ring one screen pixel wide along
     * its edge whose alpha fades from full (inside) to none (the edge): the same smoothing
     * multisampling would give, with no shader. The ring's texture coordinates stay on the image.
     */
    private static void featheredVertices(SpriteAPI s, float[] rect, float[] uv, float[] tint, float bright, float alpha) {
        float tw = s.getTextureWidth(), th = s.getTextureHeight();
        float cr = (tint == null ? 1 : tint[0]) * bright, cg = (tint == null ? 1 : tint[1]) * bright, cb = (tint == null ? 1 : tint[2]) * bright;
        float a = (tint == null ? 1 : tint[3]) * alpha;
        float w = rect[2] - rect[0], h = rect[3] - rect[1];
        // one screen pixel in UI units, at most a third of the quad
        float f = Math.min(1f / Math.max(0.01f, com.fs.starfarer.api.Global.getSettings().getScreenScaleMult()), Math.min(Math.abs(w), Math.abs(h)) / 3f);
        float fx = f * Math.signum(w), fy = f * Math.signum(h);
        float du = (uv[2] - uv[0]) * fx / w, dv = (uv[3] - uv[1]) * fy / h;
        // outer corners (on the edge, alpha 0) and inner ones (inset by the ring, full alpha), counter-clockwise
        float[][] outer = {{rect[0], rect[1], uv[0], uv[3]}, {rect[2], rect[1], uv[2], uv[3]}, {rect[2], rect[3], uv[2], uv[1]}, {rect[0], rect[3], uv[0], uv[1]}};
        float[][] inner = {
                {rect[0] + fx, rect[1] + fy, uv[0] + du, uv[3] - dv}, {rect[2] - fx, rect[1] + fy, uv[2] - du, uv[3] - dv},
                {rect[2] - fx, rect[3] - fy, uv[2] - du, uv[1] + dv}, {rect[0] + fx, rect[3] - fy, uv[0] + du, uv[1] + dv}};
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glColor4f(cr, cg, cb, a);
        for (float[] p : inner) {
            GL11.glTexCoord2f(p[2] * tw, (1f - p[3]) * th);
            GL11.glVertex2f(p[0], p[1]);
        }
        GL11.glEnd();
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= 4; i++) {
            float[] o = outer[i % 4], n = inner[i % 4];
            GL11.glColor4f(cr, cg, cb, 0f);
            GL11.glTexCoord2f(o[2] * tw, (1f - o[3]) * th);
            GL11.glVertex2f(o[0], o[1]);
            GL11.glColor4f(cr, cg, cb, a);
            GL11.glTexCoord2f(n[2] * tw, (1f - n[3]) * th);
            GL11.glVertex2f(n[0], n[1]);
        }
        GL11.glEnd();
    }

    private static void picture(SpriteAPI s, float[] r, float[] outer, float dw, float dh, float cx, float cy, float soft,
                                float[] tint, float bright, float alpha, float blur, float[] cell) {
        s.bindTexture();
        boolean blurred = blurOn(s, blur, r[2] - r[0], r[3] - r[1], dw, dh, cell);
        try {
            pictureVertices(s, r, outer, dw, dh, cx, cy, soft, tint, bright, alpha);
        } finally {
            if (blurred) BlurShader.end();
        }
    }

    private static void pictureVertices(SpriteAPI s, float[] r, float[] outer, float dw, float dh, float cx, float cy, float soft,
                                        float[] tint, float bright, float alpha) {
        float tw = s.getTextureWidth(), th = s.getTextureHeight();
        float cr = tint == null ? 1 : tint[0], cg = tint == null ? 1 : tint[1], cb = tint == null ? 1 : tint[2];
        float ca = (tint == null ? 1 : tint[3]) * alpha;
        cr *= bright;
        cg *= bright;
        cb *= bright;
        float[] inner = soft > 0 ? Shapes.inset(outer, dw, dh, soft) : outer;
        GL11.glColor4f(cr, cg, cb, ca);
        GL11.glBegin(GL11.GL_TRIANGLE_FAN);
        vertex(0, 0, r, dw, dh, tw, th, cx, cy);
        for (int i = 0; i <= inner.length; i += 2) {
            int k = i % inner.length;
            vertex(inner[k], inner[k + 1], r, dw, dh, tw, th, cx, cy);
        }
        GL11.glEnd();
        if (soft > 0) {
            GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= outer.length; i += 2) {
                int k = i % outer.length;
                GL11.glColor4f(cr, cg, cb, ca);
                vertex(inner[k], inner[k + 1], r, dw, dh, tw, th, cx, cy);
                GL11.glColor4f(cr, cg, cb, 0f);
                vertex(outer[k], outer[k + 1], r, dw, dh, tw, th, cx, cy);
            }
            GL11.glEnd();
        }
    }

    private static void vertex(float px, float py, float[] r, float dw, float dh, float tw, float th, float cx, float cy) {
        float fx = (px + dw / 2f) / dw;
        float fyUp = (py + dh / 2f) / dh;
        float ix = r[0] + fx * (r[2] - r[0]);
        float iyTop = r[3] - fyUp * (r[3] - r[1]);
        // the game's textures run bottom-up (vanilla's sheet math measures texY from the bottom)
        GL11.glTexCoord2f(ix * tw, (1f - iyTop) * th);
        GL11.glVertex2f(cx + px, cy + py);
    }

    /** An untextured ring between two outlines of the same point count. */
    static void ring(float[] outer, float[] inner, float cx, float cy, float[] cOut, float[] cIn, float alpha) {
        GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= outer.length; i += 2) {
            int k = i % outer.length;
            GL11.glColor4f(cIn[0], cIn[1], cIn[2], cIn[3] * alpha);
            GL11.glVertex2f(cx + inner[k], cy + inner[k + 1]);
            GL11.glColor4f(cOut[0], cOut[1], cOut[2], cOut[3] * alpha);
            GL11.glVertex2f(cx + outer[k], cy + outer[k + 1]);
        }
        GL11.glEnd();
    }

    /** A filled, untextured box with corner radius {@code radius} (card backgrounds, menus). */
    static void fill(float x, float y, float w, float h, float radius, Color c, float alpha) {
        float[] pts = Shapes.outline(w, h, radius);
        float cx = x + w / 2f, cy = y + h / 2f;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(c.getRed() / 255f, c.getGreen() / 255f, c.getBlue() / 255f, c.getAlpha() / 255f * alpha);
            GL11.glBegin(GL11.GL_TRIANGLE_FAN);
            GL11.glVertex2f(cx, cy);
            for (int i = 0; i <= pts.length; i += 2) {
                int k = i % pts.length;
                GL11.glVertex2f(cx + pts[k], cy + pts[k + 1]);
            }
            GL11.glEnd();
        } finally {
            GL11.glPopAttrib();
        }
    }

    /** An outline ring of {@code width} pixels. */
    static void outline(float x, float y, float w, float h, float radius, float width, Color c, float alpha) {
        float[] outer = Shapes.outline(w, h, radius);
        float[] col = rgba(null, c);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            ring(outer, Shapes.inset(outer, w, h, width), x + w / 2f, y + h / 2f, col, col, alpha);
        } finally {
            GL11.glPopAttrib();
        }
    }

    static float[] rgba(int[] c, Color def) {
        if (c != null) return new float[]{c[0] / 255f, c[1] / 255f, c[2] / 255f, c[3] / 255f};
        if (def == null) return null;
        return new float[]{def.getRed() / 255f, def.getGreen() / 255f, def.getBlue() / 255f, def.getAlpha() / 255f};
    }
}
