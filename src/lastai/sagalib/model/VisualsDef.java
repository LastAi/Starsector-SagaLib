package lastai.sagalib.model;

import lastai.sagalib.core.Formats;
import lastai.sagalib.core.JsonReader;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A visuals file (SagaLib 1.5, docs/FORMAT.md "Visuals"): data/sagaforge/visuals/&lt;name&gt;.json
 * with named visuals (illustrations in a format, with an optional frame, layers and animations,
 * shown by {@code SF_Visual} or {@code SF_Show visual}) and card sets (options shown as clickable
 * cards or an icon bar, {@code SF_Cards}).
 */
public final class VisualsDef {
    public static final List<String> FITS = Arrays.asList("cover", "contain", "stretch");
    public static final List<String> ANIMATIONS = Arrays.asList("none", "frames", "sheet", "pan", "slideshow", "pulse");
    public static final List<String> LOOPS = Arrays.asList("loop", "once", "pingpong");
    public static final List<String> FRAMES = Arrays.asList("plain", "rounded", "soft", "border", "tint");
    public static final List<String> BLENDS = Arrays.asList("normal", "additive");
    public static final List<String> STYLES = Arrays.asList("cards", "icons");
    /** What frame "tint" alone gives: a warm, faded look (a memory, an old log). */
    public static final int[] MEMORY_TINT = {225, 205, 165, 255};

    /** Images and their animation: what a visual's background and each of its layers have. */
    public static class Look {
        /** Image references: "category:key" (settings.json graphics), a file path, or person:&lt;id&gt; (the person's portrait). */
        public final List<String> images = new ArrayList<String>();
        public String fit = "cover";
        /** RGBA tint of the picture; null = none. */
        public int[] tint;
        public String animation = "none";
        public float fps = 8;
        public String loop = "loop";
        public int columns = 1, rows = 1, frames;
        /** pan: seconds one way, zoom at the far end, pan direction (−1..1). */
        public float seconds = 12, zoom = 1.15f, panX = 0.5f, panY;
        /** slideshow: seconds each image is held, seconds of the cross-fade. */
        public float hold = 4, fade = 1;
        /** pulse: how far the brightness dips (0..1) and the seconds of one pulse. */
        public float depth = 0.25f;
        /** Mirrored: "x" (left-right), "y" (upside down), "xy"; "" = as it is. The same texture: no memory. */
        public String flip = "";
        public String source;

        /** The number of frames the animation has. */
        public int frameCount() {
            if ("sheet".equals(animation)) return frames > 0 ? frames : columns * rows;
            if ("frames".equals(animation) || "slideshow".equals(animation)) return images.size();
            return 1;
        }
    }

    /**
     * A one-off effect on a layer (SagaLib 1.5, docs/FORMAT.md "Reactions"), played when the value
     * of {@code to} changes (a counter the plugin raises on each hit, say) and, with {@code first},
     * when the visual appears: shake (side to side, {@code amount} pixels), flash (a white flash),
     * bump (out to {@code from} and back: a lunge), pop (the layer shows only while it plays: rises
     * {@code amount} pixels and fades; damage numbers), enter (slides in from {@code from} and fades in).
     */
    public static final class React {
        public String to;
        public String type = "shake";
        public float seconds = 0.4f, amount = 6f;
        /** bump / enter: the offset, as fractions of the box (x right, y down). */
        public float fromX, fromY;
        public boolean first;
        /** Seconds before it plays (a number, a memory key or a {$key} text). */
        public String delay = "0";
    }

    public static final List<String> REACTS = Arrays.asList("shake", "flash", "bump", "pop", "enter");

    /** A layer of a layered visual, drawn over the background in the order listed. */
    public static final class Layer extends Look {
        /** Names the layer for SF_Layer (optional). */
        public String id;
        /** Where the layer's anchor sits, as fractions of the visual's box from its top-left. */
        public float x = 0.5f, y = 0.5f;
        public String anchor = "center";
        public float scale = 1f;
        /** The layer's size in the visual's own pixels; 0 = the image's own size. */
        public float width, height;
        public float opacity = 1f;
        public String blend = "normal";
        /** Pixels the layer moves with the mouse (the far edge of the screen = this many); 0 = still. */
        public float parallax;
        /** Blur in the visual's pixels on top of the depth of field's (a shader; sharp where shaders don't work). */
        public float blur;
        public boolean hidden;
        /** Degrees, counter-clockwise, around the layer's centre (drawn clipped to the box). */
        public float rotation;
        /** Dynamic visuals: every condition must hold for the layer to show ({@link lastai.sagalib.core.ShowIf}); empty = always. */
        public final List<String> show = new ArrayList<String>();
        /** How the layer changes when its memory does: none, fade, flip or slide ({@link lastai.sagalib.core.Anim#CHANGES}). */
        public String change = "fade";
        public float changeSeconds = 0.4f;
        /** Seconds before a change starts (a number, a memory key or a {$key} text, as gauge values): to play one side's reaction after the other's. */
        public String changeDelay = "0";
        /** One-off effects when a memory value changes (a hit, an attack): {@link React}. */
        public final List<React> reacts = new ArrayList<React>();
        /** slide: where the new look comes from, as fractions of the box from its place (−1..1 each). */
        public float fromX, fromY = -0.6f;
        /** Image layers: a border inside the layer's edge, in the visual's pixels (0 = none); RGBA 0..255, null = the player's UI colour. Turns and flips with the layer. */
        public float border;
        public int[] borderColor;
        /** Image and hand layers (#97): the point of the layer that sits at x, y (fractions of its rectangle from the top-left); it turns, scales and lies on its plane around it. Null: its anchor places it and it turns around its centre. */
        public float[] origin;
        /** Image and hand layers: degrees counter-clockwise added to the rotation, and a scale it is multiplied by (a number, a $memory key or a text with {$key}); null = none. */
        public String turn, grow;
        /** Seconds a change of turn, grow or a hand's value glides over (0 = at once); which way a turn goes ({@link lastai.sagalib.core.Pose#WAYS}). */
        public float ease = 0.4f;
        public String turnWay = "short";
        /** Hands: dial degrees (clockwise from 12 o'clock) at value 0, for value = max, and where the picture points as drawn (down = 180). */
        public float start, sweep = 360f, points;
        /** Image and hand layers: the surface they lie on ({@link lastai.sagalib.core.Pose#plane}): {upX, upY, rightX, rightY} in the visual's pixels, y down; null = flat. */
        public float[] plane;

        /** "image" (default), "text", "visual" (another visual inside this one), "bar" or "icons" (gauges). */
        public String type = "image";
        /** Nested visuals: the visual shown, and its args (read inside it as $arg.&lt;name&gt;; a memory key, a text with {$key} tokens, or a literal). */
        public String visual;
        public final java.util.Map<String, String> args = new java.util.LinkedHashMap<String, String>();
        /** Gauges: the value and its maximum (a number, a memory key or a text with {$key} tokens); icons: max is the number of icons. */
        public String value = "0", max = "100";
        /** Gauges: the cut-out shape ({@link lastai.sagalib.core.Gauge#SHAPES}), its corner radius (rounded), the fill direction. */
        public String shape = "rect", direction = "right";
        public float radius;
        /** Gauges: the fill (a colour, a second colour for a gradient along the fill, an image revealed as it fills) and the empty part (colour or image; none = see-through). */
        public int[] fillColor, fillColor2, emptyColor;
        public String fillImage, emptyImage;
        /** Icons: the gap between icons, in the visual's pixels. */
        public float gap = 4;
        /** How fillColor2 is used: "along" (a gradient along the fill) or "value" (one colour: fillColor when full, fillColor2 when empty, mixed by the fill). */
        public String gradient = "along";
        /** Text layers: the text ({$key[:format]} from memory, then the game's own tokens such as $playerName). */
        public String text = "";
        /** A font key ({@link lastai.sagalib.core.FontPick#KEYS}) or a .fnt path; its size in the visual's pixels; bold. */
        public String font = "insignia";
        public float size = 21;
        public boolean bold;
        /** RGBA 0..255; null = the game's text colour. */
        public int[] color;
        /** Text alignment in its box: left, center, right. */
        public String align = "center";
        /** RGBA of a drop shadow / an outline around the letters; null = none. */
        public int[] shadow, outline;
        /** Who draws the text: "game" (its own labels, no other mod needed) or "lazylib" (LazyLib's fonts, any size; only when LazyLib is enabled, else the game's). */
        public String renderer = "game";

        public Layer() { fit = "stretch"; }

        public boolean isText() { return "text".equals(type); }

        public boolean isVisual() { return "visual".equals(type); }

        public boolean isGauge() { return "bar".equals(type) || "icons".equals(type); }

        public boolean isHand() { return "hand".equals(type); }

        /** Turned, scaled or laid on a plane beyond a fixed rotation (an origin, turn, grow, a hand or a plane). */
        public boolean posed() { return origin != null || turn != null || grow != null || plane != null || isHand(); }

        /** True when anything of the layer follows memory (tokens in its text or images, or show conditions); nested visuals always look. */
        public boolean dynamic() {
            if (!show.isEmpty() || !reacts.isEmpty()) return true;
            if (isVisual()) return true;
            if (reads(turn) || reads(grow)) return true;
            if (isGauge()) return reads(value) || reads(max);
            if (isHand() && (reads(value) || reads(max))) return true;
            if (isText()) return lastai.sagalib.core.Tokens.has(text) || text.indexOf('$') >= 0;
            for (String i : images) if (lastai.sagalib.core.Tokens.has(i)) return true;
            return false;
        }

        /** A gauge value that reads memory: a $key or a text with {$key} tokens. */
        public static boolean reads(String v) {
            return v != null && (v.trim().startsWith("$") || lastai.sagalib.core.Tokens.has(v));
        }
    }

    /** One named visual. */
    public static final class Visual extends Look {
        public String id;
        /** Shared plugins: modsWith / modsWithout / modsAny; a visual whose conditions don't hold isn't loaded (Content.skippedVisuals). */
        public lastai.sagalib.core.ModGate gate = lastai.sagalib.core.ModGate.NONE;
        public String format = "standard";
        /** The visual's size; 0 = the format's own (some are worked out in game). */
        public float width, height;
        /** Frame: corner radius (0 = square corners), soft edge (pixels fading out), border width and colour. */
        public float radius, soft, border;
        /** RGBA 0..255, or null for the player's UI colour. */
        public int[] borderColor;
        /** A picture narrower than the picture column: "center", "outer" (the dialog's outer edge) or "inner" (next to the text). */
        public String align = "center";
        /** The text panel widens into the room a narrower picture leaves (the picture then sits at the outer edge). */
        public boolean widenText;
        /** Banners only ({@link Formats#BANNER_TEXTS}): where the text goes under the banner: "column" (as usual), "wide" (the banner's whole width) or "right" (the picture column's side). */
        public String bannerText = "column";
        /** Clears the text before the visual is shown: null (no), "keep" (all but the rule's own text) or "all". */
        public String clearText;
        /** Pixels the background moves with the mouse (parallax); 0 = still. */
        public float parallax;
        /** What the parallax follows ({@link Formats#PARALLAX_MODES}): "options" (default), "window" or "motion". */
        public String parallaxMode = "options";
        /** How the background moves against the layers ({@link Formats#PARALLAX_STYLES}): "camera" (default) or "pivot". */
        public String parallaxStyle = "camera";
        /** Mode "motion": seconds in which the scene drifts half-way back to the middle. */
        public float parallaxReturn = 1f;
        /** Blur of the background in the visual's pixels (a shader; drawn sharp where shaders don't work). */
        public float blur;
        /** Depth of field: the depth (a parallax value) in focus; NaN = none. Blur grows with the distance from it. */
        public float focus = Float.NaN;
        /** Depth of field: blur pixels per unit of parallax away from the focus, and the most blur. */
        public float focusBlur = 0.5f, focusMaxBlur = 6f;
        /** Depth of field following the mouse: mouse positions (−1..1, sorted) and their focus depths; empty = none. */
        public float[] followX = new float[0], followDepth = new float[0];
        /** Which mouse axis the focus follows: "x" (default) or "y". */
        public String followAxis = "x";
        public final List<Layer> layers = new ArrayList<Layer>();

        /** The width the layers' sizes are measured against (the visual's own width, or 0 = whatever it is drawn at). */
        public float designWidth() {
            if (width > 0) return width;
            return Formats.size(format)[0];
        }

        public Layer layer(String layerId) {
            for (Layer l : layers) if (layerId.equals(l.id)) return l;
            return null;
        }

        /** A depth for the focus: a number, "background" (the visual's parallax) or a layer's id (its parallax); NaN if none. */
        public float depthOf(String target) {
            if (target == null) return Float.NaN;
            if ("background".equals(target)) return parallax;
            Layer l = layer(target);
            if (l != null) return l.parallax;
            try {
                return Float.parseFloat(target);
            } catch (NumberFormatException e) {
                return Float.NaN;
            }
        }
    }

    /** One card of a set: an option of the dialog shown as a picture with a title and a line of text. */
    public static final class Card {
        public String option;
        public String title;
        public String text;
        /** An image reference or the id of a visual; null = text only. */
        public String image;
        /** Shown in the set's detail line while the card is hovered. */
        public String detail = "";
        /** A memory key that must be set (true, a number other than 0, a non-empty text) or the card is locked; null = never locked. */
        public String requires;
        /** Why a locked card is locked (the detail line shows it). */
        public String locked = "";
        /** Hovering swaps a layer of a visual shown in the dialog (as SF_Layer): visual, layer and what to (image, visual, show, hide); leaving resets it. */
        public String hoverVisual, hoverLayer, hoverTo;
        /** Dealt face down from the set's reveal deck. */
        public boolean faceDown;
        /** A face-up card's value in a reveal set (NaN = none). */
        public float value = Float.NaN;
    }

    /** A card of a reveal deck: its face, name and value. */
    public static final class DeckCard {
        public String image;
        public String title = "";
        public float value;
    }

    /** Face-down cards (SagaLib 1.5 card games): dealt from a shuffled deck, turned over when picked. */
    public static final class Reveal {
        /** The back of the cards. */
        public String back;
        public final List<DeckCard> deck = new ArrayList<DeckCard>();
        /** Where the outcome goes: &lt;key&gt;_value, _title, _result (win, lose, tie). */
        public String memory = "$global.sagaforge_cards";
        /** Turn the other face-down cards over after the pick. */
        public boolean showAll = true;
        /** Seconds from the pick until its option fires (time to see the cards). */
        public float hold = 1.8f;
        /** Lines added to the text after the reveal; %s = the card(s); empty = none. */
        public String say = "You turn over the %s.", sayOthers = "The other cards: %s.";
    }

    /** A set of cards, shown by SF_Cards &lt;id&gt; [visual|text]. */
    public static final class CardSet {
        public String id;
        /** "cards" (pictures with a title and a line) or "icons" (a bar of small pictures; the title shows on hover). */
        public String style = "cards";
        public float width = 480, height = 300;
        /** icons: the size of each icon. */
        public float size = 64;
        /** Corner radius of the pictures. */
        public float radius = 10;
        /** The cards' options leave the option list (the cards stand in for them; the list keeps the rest). */
        public boolean replace;
        /** A card's width (0 = the set's width shared out); fixed-width cards are centred as a row. */
        public float cardWidth;
        /** Room under each card's picture for its title and line. */
        public float textHeight = 64;
        /** Seconds between cards as they are dealt in (0 = all at once). */
        public float deal;
        /** A line under the cards with the hovered card's detail (or why it is locked). */
        public boolean detailLine;
        /**
         * How a card's title and its line sit in their room (Saga Forge #99): each line left, center or right
         * (titleAlign), the lines from the top of the room (a title too long for it runs down past the card),
         * titlePad px kept clear on each side; the detail line left, center or right.
         */
        public String titleAlign = "center", detailAlign = "center";
        public float titlePad = 4;
        /** How pictures fill a card: cover (default), contain or stretch (playing cards: stretch, so they can turn over). */
        public String fit = "cover";
        /** Face-down cards and their deck, or null. */
        public Reveal reveal;
        public final List<Card> cards = new ArrayList<Card>();
        public String source;
    }

    public final List<Visual> visuals = new ArrayList<Visual>();
    public final List<CardSet> cardSets = new ArrayList<CardSet>();
    /** Image sets (dynamic visuals): id → (key → image reference), shown by "set:&lt;id&gt;/&lt;key&gt;" (the key often {$memory}). */
    public final java.util.Map<String, java.util.Map<String, String>> imageSets = new java.util.LinkedHashMap<String, java.util.Map<String, String>>();

    public static VisualsDef parse(JSONObject o, JsonReader r) {
        if (!r.checkFormat(o)) return null;
        VisualsDef d = new VisualsDef();
        for (JsonReader.Indexed e : r.objects(o, "imageSets", "$")) {
            String id = r.str(e.json, "id", e.path, true, null);
            JSONObject imgs = r.obj(e.json, "images", e.path, true);
            if (id == null || imgs == null) continue;
            java.util.Map<String, String> m = new java.util.LinkedHashMap<String, String>();
            for (java.util.Iterator<?> it = imgs.keys(); it.hasNext(); ) {
                String k = String.valueOf(it.next());
                String v = imgs.optString(k, "");
                if (v.isEmpty() || v.startsWith("set:")) r.error(JsonReader.at(JsonReader.at(e.path, "images"), k), "should be an image reference (not empty, not another set)");
                else m.put(k, v);
            }
            if (d.imageSets.containsKey(id)) r.error(JsonReader.at(e.path, "id"), "image set \"" + id + "\" is defined twice; the first is used");
            else d.imageSets.put(id, m);
        }
        for (JsonReader.Indexed e : r.objects(o, "visuals", "$")) {
            Visual v = visual(e.json, e.path, r);
            if (v != null) d.visuals.add(v);
        }
        for (JsonReader.Indexed e : r.objects(o, "cards", "$")) {
            CardSet s = cardSet(e.json, e.path, r);
            if (s != null) d.cardSets.add(s);
        }
        return d;
    }

    static Visual visual(JSONObject o, String path, JsonReader r) {
        Visual v = new Visual();
        v.source = r.file;
        v.id = r.str(o, "id", path, true, null);
        if (v.id == null) return null;
        v.gate = lastai.sagalib.core.ModGate.parse(o, path, r);
        if (o.has("shape"))
            r.error(JsonReader.at(path, "shape"), "cut-out shapes were dropped in SagaLib 1.5 (docs/parked/cutout-shapes); use \"format\" and \"frame\" (rounded corners: \"radius\")");
        look(v, o, path, r, "cover");
        if ("backdrop".equals(o.optString("format"))) {
            r.error(JsonReader.at(path, "format"), "format backdrop doesn't work in game (the picture panel is drawn over the text and options; docs/PRESENTATION.md); standard is used");
            v.format = "standard";
        } else v.format = oneOf(o, "format", path, r, Formats.NAMES, "standard");
        v.align = oneOf(o, "align", path, r, Formats.ALIGNS, "center");
        v.widenText = r.bool(o, "widenText", path, false);
        v.bannerText = oneOf(o, "bannerText", path, r, Formats.BANNER_TEXTS, "column");
        if (o.has("bannerText") && !"banner".equals(v.format))
            r.error(JsonReader.at(path, "bannerText"), "bannerText only works with format banner; ignored");
        if (o.opt("clearText") instanceof Boolean) v.clearText = o.optBoolean("clearText") ? "keep" : null;
        else if (o.has("clearText")) v.clearText = oneOf(o, "clearText", path, r, Formats.CLEAR_TEXTS, "keep");
        v.width = o.has("width") ? size(o, "width", path, r, 480) : 0;
        v.height = o.has("height") ? size(o, "height", path, r, 300) : 0;
        if (Formats.FREE.equals(v.format) && (v.width <= 0 || v.height <= 0)) {
            r.error(JsonReader.at(path, v.width <= 0 ? "width" : "height"), "format free needs a width and a height; 300 × 300 is used for what is missing");
            if (v.width <= 0) v.width = 300;
            if (v.height <= 0) v.height = 300;
        }
        frame(v, o, path, r);
        v.parallax = num(o, "parallax", path, r, 0, 0);
        v.parallaxMode = oneOf(o, "parallaxMode", path, r, Formats.PARALLAX_MODES, "options");
        v.parallaxReturn = num(o, "parallaxReturn", path, r, 1, 0);
        v.parallaxStyle = oneOf(o, "parallaxStyle", path, r, Formats.PARALLAX_STYLES, "camera");
        for (JsonReader.Indexed e : r.objects(o, "layers", path)) {
            Layer l = layer(e.json, e.path, r);
            if (l == null) continue;
            if (l.id != null && v.layer(l.id) != null) {
                r.error(JsonReader.at(e.path, "id"), "visual \"" + v.id + "\" has two layers \"" + l.id + "\"; SF_Layer finds the first");
            }
            v.layers.add(l);
        }
        if (v.images.isEmpty() && v.layers.isEmpty()) {
            r.error(JsonReader.at(path, "image"), "visual \"" + v.id + "\" has no image (image, images or layers); it is skipped");
            return null;
        }
        for (String parked : new String[]{"unload", "keepLoaded"})
            if (o.has(parked))
                r.error(JsonReader.at(path, parked), "unloading images was parked (docs/parked/unloading): images stay loaded for the session, as the game's own do; \"" + parked + "\" is ignored");
        v.blur = num(o, "blur", path, r, 0, 0);
        JSONObject dof = r.obj(o, "depthOfField", path, false);
        if (dof != null) {
            String dp = JsonReader.at(path, "depthOfField");
            List<float[]> points = new ArrayList<float[]>();
            for (JsonReader.Indexed e : r.objects(dof, "follow", dp)) {
                Object pf = e.json.opt("focus");
                float d = pf == null ? Float.NaN : v.depthOf(String.valueOf(pf));
                if (Float.isNaN(d)) {
                    r.error(JsonReader.at(e.path, "focus"), "should be a depth (a parallax value), \"background\" or a layer's id; this point is skipped");
                    continue;
                }
                points.add(new float[]{Math.max(-1f, Math.min(1f, num(e.json, "x", e.path, r, 0f, -1f))), d});
            }
            java.util.Collections.sort(points, new java.util.Comparator<float[]>() {
                public int compare(float[] a, float[] b) { return Float.compare(a[0], b[0]); }
            });
            v.followX = new float[points.size()];
            v.followDepth = new float[points.size()];
            for (int i = 0; i < points.size(); i++) {
                v.followX[i] = points.get(i)[0];
                v.followDepth[i] = points.get(i)[1];
            }
            v.followAxis = oneOf(dof, "axis", dp, r, Arrays.asList("x", "y"), "x");
            Object f = dof.opt("focus");
            float depth = f == null ? Float.NaN : v.depthOf(String.valueOf(f));
            if (Float.isNaN(depth) && (f != null || points.isEmpty()))
                r.error(JsonReader.at(dp, "focus"), "should be a depth (a parallax value), \"background\" or a layer's id; no depth of field");
            v.focus = depth;
            v.focusBlur = num(dof, "blur", dp, r, 0.5f, 0);
            v.focusMaxBlur = num(dof, "max", dp, r, 6f, 0);
        }
        return v;
    }

    /** "frame": a name or a list of names giving defaults (rounded, soft, border, tint; plain = none); radius, soft, border, borderColor and tint set them exactly. */
    static void frame(Visual v, JSONObject o, String path, JsonReader r) {
        List<String> names = new ArrayList<String>();
        Object f = o.opt("frame");
        if (f instanceof String) names.add((String) f);
        else if (f instanceof JSONArray) names.addAll(r.strings(o, "frame", path));
        else if (f != null && f != JSONObject.NULL) r.error(JsonReader.at(path, "frame"), "should be a frame name or a list of them " + FRAMES);
        for (String n : names) {
            if (!FRAMES.contains(n)) {
                r.error(JsonReader.at(path, "frame"), "unknown frame \"" + n + "\" " + FRAMES);
                continue;
            }
            if ("rounded".equals(n)) v.radius = 16;
            else if ("soft".equals(n)) v.soft = 24;
            else if ("border".equals(n)) v.border = 2;
            else if ("tint".equals(n) && v.tint == null) v.tint = MEMORY_TINT.clone();
        }
        v.radius = num(o, "radius", path, r, v.radius, 0);
        v.soft = num(o, "soft", path, r, v.soft, 0);
        v.border = num(o, "border", path, r, v.border, 0);
        v.borderColor = color(o, "borderColor", path, r);
    }

    static Layer layer(JSONObject o, String path, JsonReader r) {
        Layer l = new Layer();
        l.source = r.file;
        l.id = r.str(o, "id", path, false, null);
        look(l, o, path, r, "stretch");
        l.type = oneOf(o, "type", path, r, LAYER_TYPES, "image");
        String what = "layer " + (l.id == null ? path : "\"" + l.id + "\"");
        if (l.isVisual()) {
            l.visual = r.str(o, "visual", path, true, null);
            if (l.visual == null) return null;
            JSONObject args = r.obj(o, "args", path, false);
            if (args != null)
                for (java.util.Iterator<?> it = args.keys(); it.hasNext(); ) {
                    String k = String.valueOf(it.next());
                    Object val = args.opt(k);
                    if (val instanceof JSONObject || val instanceof JSONArray) r.error(JsonReader.at(JsonReader.at(path, "args"), k), "an arg is a text, a number, true/false or a $memory key");
                    else l.args.put(k, val == null || val == JSONObject.NULL ? "" : String.valueOf(val));
                }
            if (!l.images.isEmpty()) r.warn(JsonReader.at(path, "image"), what + " shows visual \"" + l.visual + "\": its image is ignored");
            l.images.clear();
        } else if (l.isGauge()) {
            boolean icons = "icons".equals(l.type);
            l.value = gaugeValue(o, "value", path, r, "0");
            l.max = gaugeValue(o, "max", path, r, icons ? "5" : "100");
            l.shape = oneOf(o, "shape", path, r, lastai.sagalib.core.Gauge.SHAPES, "rect");
            l.radius = num(o, "radius", path, r, 0, 0);
            l.direction = oneOf(o, "direction", path, r, lastai.sagalib.core.Gauge.DIRECTIONS, "right");
            l.fillColor = color(o, "fillColor", path, r);
            l.fillColor2 = color(o, "fillColor2", path, r);
            l.emptyColor = color(o, "emptyColor", path, r);
            l.fillImage = emptyToNull(r.str(o, "fillImage", path, false, null));
            l.emptyImage = emptyToNull(r.str(o, "emptyImage", path, false, null));
            l.gap = num(o, "gap", path, r, 4, 0);
            l.gradient = oneOf(o, "gradient", path, r, Arrays.asList("along", "value"), "along");
            if (l.fillColor2 != null && l.fillColor == null) r.warn(JsonReader.at(path, "fillColor2"), what + ": a gradient runs from fillColor to fillColor2; fillColor is missing (the UI colour is used)");
            if (!icons && o.has("gap")) r.warn(JsonReader.at(path, "gap"), what + ": gap is for icon rows");
            if (!l.images.isEmpty()) r.warn(JsonReader.at(path, "image"), what + " is a " + l.type + ": use fillImage / emptyImage; image is ignored");
            l.images.clear();
            if (!Float.isNaN(constant(l.max)) && icons && constant(l.max) > lastai.sagalib.core.Gauge.MAX_ICONS)
                r.error(JsonReader.at(path, "max"), "an icon row draws at most " + lastai.sagalib.core.Gauge.MAX_ICONS + " icons");
        } else if (l.isText()) {
            l.text = r.str(o, "text", path, false, "");
            if (l.text.isEmpty()) r.warn(JsonReader.at(path, "text"), what + " is a text layer with no text: it shows nothing until its tokens fill it");
            for (String f : lastai.sagalib.core.Tokens.badFormats(l.text))
                r.error(JsonReader.at(path, "text"), "unknown format \"" + f + "\" " + lastai.sagalib.core.Tokens.FORMATS + "; the value is shown as it is");
            l.font = r.str(o, "font", path, false, "insignia");
            if (!lastai.sagalib.core.FontPick.isPath(l.font) && !lastai.sagalib.core.FontPick.KEYS.contains(l.font)) {
                r.error(JsonReader.at(path, "font"), "should be a font key " + lastai.sagalib.core.FontPick.KEYS + " or a .fnt path, not \"" + l.font + "\"; insignia is used");
                l.font = "insignia";
            }
            l.size = num(o, "size", path, r, 21, 4);
            l.bold = r.bool(o, "bold", path, false);
            l.color = color(o, "color", path, r);
            l.align = oneOf(o, "align", path, r, Arrays.asList("left", "center", "right"), "center");
            l.shadow = shade(o, "shadow", path, r, new int[]{0, 0, 0, 200});
            l.outline = shade(o, "outline", path, r, new int[]{0, 0, 0, 255});
            l.renderer = oneOf(o, "renderer", path, r, Arrays.asList("game", "lazylib"), "game");
            if (!l.images.isEmpty()) r.warn(JsonReader.at(path, "image"), what + " is a text layer: its image is ignored");
            l.images.clear();
        } else if (l.images.isEmpty()) {
            r.error(JsonReader.at(path, "image"), what + " has no image; it is skipped");
            return null;
        }
        if (l.isHand()) {
            l.value = gaugeValue(o, "value", path, r, "0");
            l.max = gaugeValue(o, "max", path, r, "12");
            l.start = num(o, "start", path, r, 0, -100000);
            l.sweep = num(o, "sweep", path, r, 360, -100000);
            l.points = num(o, "points", path, r, 0, -100000);
        }
        if (!l.isText() && !l.isVisual() && !l.isGauge()) pose(l, o, path, r, what);
        else for (String k : new String[]{"origin", "turn", "grow", "plane", "turnWay", "ease"})
            if (o.has(k)) r.warn(JsonReader.at(path, k), what + ": " + k + " is for image and hand layers; it is ignored");
        l.x = num(o, "x", path, r, 0.5f, -10f);
        l.y = num(o, "y", path, r, 0.5f, -10f);
        // a text layer's anchor follows its alignment unless given (left text hangs from its left edge)
        String defAnchor = l.isText() && !"center".equals(l.align) ? l.align : "center";
        l.anchor = oneOf(o, "anchor", path, r, Formats.ANCHORS, defAnchor);
        l.rotation = num(o, "rotation", path, r, 0, -100000);
        for (String c : r.strings(o, "show", path)) {
            String p = lastai.sagalib.core.ShowIf.problem(c);
            if (p != null) r.error(JsonReader.at(path, "show"), p + "; the layer is hidden while it can't be read");
            l.show.add(c);
        }
        // "change": {type, seconds, delay, from}, or just the type ("none")
        JSONObject ch = o.opt("change") instanceof String ? null : r.obj(o, "change", path, false);
        if (ch != null) {
            String cp = JsonReader.at(path, "change");
            l.change = oneOf(ch, "type", cp, r, lastai.sagalib.core.Anim.CHANGES, "fade");
            l.changeSeconds = num(ch, "seconds", cp, r, 0.4f, 0);
            l.changeDelay = gaugeValue(ch, "delay", cp, r, "0");
            JSONArray from = ch.optJSONArray("from");
            if (from != null && from.length() == 2) {
                l.fromX = (float) Math.max(-1, Math.min(1, from.optDouble(0, 0)));
                l.fromY = (float) Math.max(-1, Math.min(1, from.optDouble(1, -0.6)));
            } else if (ch.has("from")) r.error(JsonReader.at(cp, "from"), "should be [x, y], fractions of the box (−1..1)");
        } else if (o.has("change")) l.change = oneOf(o, "change", path, r, lastai.sagalib.core.Anim.CHANGES, "fade");
        List<JSONObject> rs = new ArrayList<JSONObject>();
        if (o.optJSONObject("react") != null) rs.add(o.optJSONObject("react"));
        else if (o.optJSONArray("react") != null)
            for (int i = 0; i < o.optJSONArray("react").length(); i++) {
                JSONObject one = o.optJSONArray("react").optJSONObject(i);
                if (one != null) rs.add(one);
                else r.error(JsonReader.at(path, "react"), "each reaction is an object {to, type, ...}");
            }
        else if (o.has("react")) r.error(JsonReader.at(path, "react"), "should be a reaction {to, type, ...} or a list of them");
        for (int i = 0; i < rs.size(); i++) {
            JSONObject ro = rs.get(i);
            String rp = JsonReader.at(path, "react");
            React x = new React();
            x.type = oneOf(ro, "type", rp, r, REACTS, "shake");
            boolean enter = "enter".equals(x.type), pop = "pop".equals(x.type);
            x.to = emptyToNull(r.str(ro, "to", rp, false, null));
            x.first = r.bool(ro, "first", rp, enter);
            if (x.to != null && !x.to.startsWith("$") && !lastai.sagalib.core.Tokens.has(x.to))
                r.error(JsonReader.at(rp, "to"), "should be a $memory key or a text with {$key} (it plays when that changes), not \"" + x.to + "\"");
            if (x.to == null && !x.first) r.error(JsonReader.at(rp, "to"), what + ": a reaction needs \"to\" (the memory it watches) or \"first\": true; it never plays");
            float defSeconds = "shake".equals(x.type) ? 0.4f : "flash".equals(x.type) ? 0.35f : "bump".equals(x.type) ? 0.35f : pop ? 0.9f : 0.6f;
            x.seconds = num(ro, "seconds", rp, r, defSeconds, 0.01f);
            x.amount = num(ro, "amount", rp, r, pop ? 30f : 6f, 0);
            JSONArray from = ro.optJSONArray("from");
            if (from != null && from.length() == 2) {
                x.fromX = (float) Math.max(-1, Math.min(1, from.optDouble(0, 0)));
                x.fromY = (float) Math.max(-1, Math.min(1, from.optDouble(1, 0)));
            } else {
                if (ro.has("from")) r.error(JsonReader.at(rp, "from"), "should be [x, y], fractions of the box (−1..1)");
                x.fromX = enter ? 0.5f : 0.05f;
            }
            x.delay = gaugeValue(ro, "delay", rp, r, "0");
            l.reacts.add(x);
        }
        l.scale = num(o, "scale", path, r, 1f, 0.01f);
        // a layer may be small (a thin bar, a pip): at least 1 pixel, unlike a visual's 16
        l.width = o.has("width") ? Math.min(4000f, num(o, "width", path, r, 0, 1)) : 0;
        l.height = o.has("height") ? Math.min(4000f, num(o, "height", path, r, 0, 1)) : 0;
        l.opacity = Math.min(1f, num(o, "opacity", path, r, 1f, 0));
        l.blend = oneOf(o, "blend", path, r, BLENDS, "normal");
        l.parallax = num(o, "parallax", path, r, 0, 0);
        l.blur = num(o, "blur", path, r, 0, 0);
        l.hidden = r.bool(o, "hidden", path, false);
        if (l.isGauge() && !o.has("width")) l.width = "icons".equals(l.type) ? 24 : 200;
        if (l.isGauge() && !o.has("height")) l.height = "icons".equals(l.type) ? 24 : 16;
        if (!l.isText()) {
            l.border = num(o, "border", path, r, 0, 0);
            l.borderColor = color(o, "borderColor", path, r);
            if (o.has("borderColor") && l.border <= 0) r.warn(JsonReader.at(path, "borderColor"), what + " has a borderColor but no border width: no border is drawn");
        } else if (o.has("border")) r.warn(JsonReader.at(path, "border"), what + " is a text layer: borders are for image layers (text has \"outline\")");
        return l;
    }

    /** An image or hand layer's origin, turn, grow, ease, turn way and plane ({@link lastai.sagalib.core.Pose}). */
    private static void pose(Layer l, JSONObject o, String path, JsonReader r, String what) {
        JSONArray or = o.optJSONArray("origin");
        if (or != null && or.length() == 2) l.origin = new float[]{(float) or.optDouble(0, 0.5), (float) or.optDouble(1, 0.5)};
        else if (o.has("origin")) r.error(JsonReader.at(path, "origin"), "should be [x, y]: a point of the layer, fractions of it from its top-left (the hand's pivot: [0.5, 0.9])");
        if (o.has("turn")) l.turn = gaugeValue(o, "turn", path, r, "0");
        if (o.has("grow")) l.grow = gaugeValue(o, "grow", path, r, "1");
        l.ease = num(o, "ease", path, r, 0.4f, 0);
        l.turnWay = oneOf(o, "turnWay", path, r, lastai.sagalib.core.Pose.WAYS, "short");
        JSONObject pl = r.obj(o, "plane", path, false);
        if (pl != null) {
            String pp = JsonReader.at(path, "plane");
            JSONArray up = pl.optJSONArray("up"), right = pl.optJSONArray("right");
            if (up == null || right == null || up.length() != 2 || right.length() != 2)
                r.error(pp, "should be {up: [x, y], right: [x, y]}: from the layer's origin to the face's 12 and its 3 o'clock, in the visual's pixels; drawn flat");
            else {
                float[] p = {(float) up.optDouble(0, 0), (float) up.optDouble(1, 0), (float) right.optDouble(0, 0), (float) right.optDouble(1, 0)};
                if (lastai.sagalib.core.Pose.plane(p[0], p[1], p[2], p[3]) == null) r.error(pp, "up and right don't make a surface (one is zero, or both lie along one line); drawn flat");
                else l.plane = p;
            }
        }
        if (l.plane != null && l.origin == null) r.warn(JsonReader.at(path, "plane"), what + " lies on a plane with no origin: it turns around its centre");
    }

    /** How deep visuals nest: a visual, one inside it, and one inside that. */
    public static final int MAX_NESTING = 2;

    /**
     * Problems of nested visuals across all files, each {file, path, message}: a layer showing a
     * visual that doesn't exist, a visual that ends up inside itself, nesting deeper than
     * {@link #MAX_NESTING}. In game such a layer draws nothing.
     */
    public static List<String[]> nestingProblems(java.util.Map<String, Visual> all) {
        List<String[]> out = new ArrayList<String[]>();
        for (Visual v : all.values()) {
            for (int i = 0; i < v.layers.size(); i++) {
                Layer l = v.layers.get(i);
                if (!l.isVisual()) continue;
                String at = "$.visuals[" + v.id + "].layers[" + i + "].visual";
                if (!all.containsKey(l.visual)) out.add(new String[]{v.source, at, "visual \"" + v.id + "\" shows visual \"" + l.visual + "\", which doesn't exist"});
                else if (l.visual.equals(v.id) || reaches(all, l.visual, v.id, 0)) out.add(new String[]{v.source, at, "visual \"" + v.id + "\" ends up inside itself through \"" + l.visual + "\"; the layer is skipped"});
                else if (depth(all, l.visual, 0) >= MAX_NESTING) out.add(new String[]{v.source, at, "visuals nest at most " + MAX_NESTING + " deep (a visual, one inside it, one inside that); \"" + l.visual + "\" goes deeper: what is too deep isn't drawn"});
            }
        }
        return out;
    }

    /** True when visual {@code from} contains {@code target} at any depth. */
    static boolean reaches(java.util.Map<String, Visual> all, String from, String target, int guard) {
        Visual v = all.get(from);
        if (v == null || guard > 16) return false;
        for (Layer l : v.layers)
            if (l.isVisual() && (target.equals(l.visual) || reaches(all, l.visual, target, guard + 1))) return true;
        return false;
    }

    /** How many levels of visuals are inside visual {@code id} (0: none). */
    static int depth(java.util.Map<String, Visual> all, String id, int guard) {
        Visual v = all.get(id);
        if (v == null || guard > 16) return 0;
        int d = 0;
        for (Layer l : v.layers) if (l.isVisual()) d = Math.max(d, 1 + depth(all, l.visual, guard + 1));
        return d;
    }

    public static final List<String> LAYER_TYPES = Arrays.asList("image", "text", "visual", "bar", "icons", "hand");

    /** A gauge's value or max: a number, a $memory key or a text with {$key} tokens (kept as written). */
    static String gaugeValue(JSONObject o, String key, String path, JsonReader r, String def) {
        if (!o.has(key) || o.isNull(key)) return def;
        Object v = o.opt(key);
        if (v instanceof Number) return String.valueOf(((Number) v).floatValue());
        String s = String.valueOf(v).trim();
        if (s.startsWith("$") && !s.matches("\\$[A-Za-z0-9_.]+")) {
            r.error(JsonReader.at(path, key), "should be a number, a $memory key or a text with {$key}, not \"" + s + "\"; " + def + " is used");
            return def;
        }
        if (!s.startsWith("$") && !lastai.sagalib.core.Tokens.has(s) && Float.isNaN(constant(s))) {
            r.error(JsonReader.at(path, key), "should be a number, a $memory key or a text with {$key}, not \"" + s + "\"; " + def + " is used");
            return def;
        }
        return s;
    }

    /** A gauge value written as a number; NaN when it reads memory (or isn't a number). */
    public static float constant(String s) {
        try {
            return Float.parseFloat(s.trim());
        } catch (RuntimeException e) {
            return Float.NaN;
        }
    }

    static String emptyToNull(String s) { return s == null || s.trim().isEmpty() ? null : s.trim(); }

    /** A shadow or outline: true (its default colour), false/missing (none), or a colour. */
    static int[] shade(JSONObject o, String key, String path, JsonReader r, int[] def) {
        Object v = o.opt(key);
        if (v == null || Boolean.FALSE.equals(v)) return null;
        if (Boolean.TRUE.equals(v)) return def.clone();
        return color(o, key, path, r);
    }

    /** The images, fit, tint and animation shared by visuals and layers. */
    static void look(Look v, JSONObject o, String path, JsonReader r, String defFit) {
        String one = r.str(o, "image", path, false, null);
        if (one != null && !one.isEmpty()) v.images.add(one);
        v.images.addAll(r.strings(o, "images", path));
        v.fit = oneOf(o, "fit", path, r, FITS, defFit);
        v.tint = color(o, "tint", path, r);
        v.flip = oneOf(o, "flip", path, r, Arrays.asList("", "x", "y", "xy"), "");
        for (String i : v.images)
            for (String f : lastai.sagalib.core.Tokens.badFormats(i))
                r.error(JsonReader.at(path, "image"), "unknown format \"" + f + "\" in an image reference");
        JSONObject a = r.obj(o, "animation", path, false);
        if (a == null) return;
        String ap = JsonReader.at(path, "animation");
        v.animation = oneOf(a, "type", ap, r, ANIMATIONS, "none");
        v.fps = num(a, "fps", ap, r, 8, 0.01f);
        v.loop = oneOf(a, "loop", ap, r, LOOPS, "loop");
        v.columns = (int) num(a, "columns", ap, r, 1, 1);
        v.rows = (int) num(a, "rows", ap, r, 1, 1);
        v.frames = (int) num(a, "frames", ap, r, 0, 0);
        v.seconds = num(a, "seconds", ap, r, "pulse".equals(v.animation) ? 2 : 12, 0.1f);
        v.zoom = num(a, "zoom", ap, r, 1.15f, 1f);
        v.panX = num(a, "x", ap, r, 0.5f, -1f);
        v.panY = num(a, "y", ap, r, 0f, -1f);
        v.hold = num(a, "hold", ap, r, 4, 0);
        v.fade = num(a, "fade", ap, r, 1, 0);
        v.depth = Math.min(1f, num(a, "depth", ap, r, 0.25f, 0));
        if (("frames".equals(v.animation) || "slideshow".equals(v.animation)) && v.images.size() < 2)
            r.warn(JsonReader.at(path, "images"), "a " + v.animation + " animation needs two or more images; only one shows");
        if ("sheet".equals(v.animation) && v.columns * v.rows < 2)
            r.warn(JsonReader.at(ap, "columns"), "a sheet animation needs columns × rows of two or more; one frame shows");
        if (v.frames > v.columns * v.rows) {
            r.error(JsonReader.at(ap, "frames"), v.frames + " frames don't fit in " + v.columns + " × " + v.rows + " cells; " + v.columns * v.rows + " are used");
            v.frames = v.columns * v.rows;
        }
    }

    static CardSet cardSet(JSONObject o, String path, JsonReader r) {
        CardSet s = new CardSet();
        s.source = r.file;
        s.id = r.str(o, "id", path, true, null);
        if (s.id == null) return null;
        if (o.has("shape"))
            r.error(JsonReader.at(path, "shape"), "cut-out shapes were dropped in SagaLib 1.5; card pictures have rounded corners (\"radius\", 0 = square)");
        s.style = oneOf(o, "style", path, r, STYLES, "cards");
        s.size = size(o, "size", path, r, 64);
        boolean icons = "icons".equals(s.style);
        s.width = size(o, "width", path, r, icons ? 480 : 480);
        s.height = size(o, "height", path, r, icons ? s.size + 26 : 300);
        s.radius = num(o, "radius", path, r, icons ? 6 : 10, 0);
        s.replace = r.bool(o, "replace", path, false);
        s.cardWidth = o.has("cardWidth") ? size(o, "cardWidth", path, r, 120) : 0;
        s.textHeight = num(o, "textHeight", path, r, 64, 0);
        s.deal = num(o, "deal", path, r, 0, 0);
        s.detailLine = r.bool(o, "detailLine", path, false);
        s.titleAlign = oneOf(o, "titleAlign", path, r, lastai.sagalib.core.TextWrap.ALIGNS, "center");
        s.detailAlign = oneOf(o, "detailAlign", path, r, lastai.sagalib.core.TextWrap.ALIGNS, "center");
        s.titlePad = num(o, "titlePad", path, r, 4, 0);
        s.fit = oneOf(o, "fit", path, r, FITS, "cover");
        JSONObject rv = r.obj(o, "reveal", path, false);
        if (rv != null) s.reveal = reveal(rv, JsonReader.at(path, "reveal"), r);
        int faceDown = 0;
        for (JsonReader.Indexed e : r.objects(o, "cards", path)) {
            Card c = new Card();
            c.option = r.str(e.json, "option", e.path, true, null);
            if (c.option == null) continue;
            c.title = r.str(e.json, "title", e.path, false, "");
            c.text = r.str(e.json, "text", e.path, false, "");
            c.image = r.str(e.json, "image", e.path, false, null);
            c.detail = r.str(e.json, "detail", e.path, false, "");
            c.requires = r.str(e.json, "requires", e.path, false, null);
            c.locked = r.str(e.json, "locked", e.path, false, "");
            c.faceDown = r.bool(e.json, "faceDown", e.path, false);
            Double value = r.num(e.json, "value", e.path, null);
            if (value != null) c.value = value.floatValue();
            JSONObject hover = r.obj(e.json, "hover", e.path, false);
            if (hover != null) {
                String hp = JsonReader.at(e.path, "hover");
                c.hoverVisual = r.str(hover, "visual", hp, true, null);
                c.hoverLayer = r.str(hover, "layer", hp, true, null);
                c.hoverTo = r.str(hover, "to", hp, false, "show");
                if (c.hoverVisual == null || c.hoverLayer == null) c.hoverVisual = c.hoverLayer = null;
            }
            if (c.faceDown) {
                faceDown++;
                if (s.reveal == null) {
                    r.error(JsonReader.at(e.path, "faceDown"), "a face-down card needs the set's \"reveal\" (its back and deck); shown face up");
                    c.faceDown = false;
                }
            }
            if (icons && (c.image == null || c.image.isEmpty()) && !c.faceDown)
                r.warn(JsonReader.at(e.path, "image"), "an icon bar's card needs an image; the option " + c.option + " gets an empty icon");
            s.cards.add(c);
        }
        if (s.reveal != null && faceDown > s.reveal.deck.size())
            r.error(JsonReader.at(path, "reveal"), "card set \"" + s.id + "\" deals " + faceDown + " face-down cards from a deck of " + s.reveal.deck.size());
        if (s.cards.isEmpty()) r.warn(JsonReader.at(path, "cards"), "card set \"" + s.id + "\" has no cards: it shows nothing");
        return s;
    }

    static Reveal reveal(JSONObject o, String path, JsonReader r) {
        Reveal v = new Reveal();
        v.back = r.str(o, "back", path, true, null);
        v.memory = r.str(o, "memory", path, false, v.memory);
        if (!v.memory.startsWith("$")) {
            r.error(JsonReader.at(path, "memory"), "a memory key starts with $ (got \"" + v.memory + "\"); $" + v.memory + " is used");
            v.memory = "$" + v.memory;
        }
        v.showAll = r.bool(o, "showAll", path, true);
        v.hold = num(o, "hold", path, r, 1.8f, 0);
        v.say = r.str(o, "say", path, false, v.say);
        v.sayOthers = r.str(o, "sayOthers", path, false, v.sayOthers);
        for (JsonReader.Indexed e : r.objects(o, "deck", path)) {
            DeckCard d = new DeckCard();
            d.image = r.str(e.json, "image", e.path, true, null);
            if (d.image == null) continue;
            d.title = r.str(e.json, "title", e.path, false, "");
            Double value = r.num(e.json, "value", e.path, 0d);
            d.value = value == null ? 0 : value.floatValue();
            v.deck.add(d);
        }
        if (v.deck.isEmpty()) r.error(JsonReader.at(path, "deck"), "a reveal needs a deck of cards (image, title, value)");
        return v;
    }

    static float size(JSONObject o, String key, String path, JsonReader r, float def) {
        float v = num(o, key, path, r, def, 16);
        if (v > 4000) {
            r.error(JsonReader.at(path, key), v + " is larger than any screen; 4000 is used");
            v = 4000;
        }
        return v;
    }

    /** A number, at least {@code min} (smaller ones are an error and give {@code min}). */
    static float num(JSONObject o, String key, String path, JsonReader r, float def, float min) {
        Double d = r.num(o, key, path, (double) def);
        if (d == null) return def;
        if (d < min) {
            r.error(JsonReader.at(path, key), d + " is below " + min + "; " + min + " is used");
            return min;
        }
        return d.floatValue();
    }

    static String oneOf(JSONObject o, String key, String path, JsonReader r, List<String> allowed, String def) {
        String s = r.str(o, key, path, false, def);
        if (allowed.contains(s)) return s;
        r.error(JsonReader.at(path, key), "should be one of " + allowed + ", not \"" + s + "\"; " + def + " is used");
        return def;
    }

    /** A colour: [r, g, b] or [r, g, b, a] (0..255, as in .faction files) or "#rrggbb" / "#rrggbbaa". Null when missing or bad. */
    public static int[] color(JSONObject o, String key, String path, JsonReader r) {
        if (!o.has(key) || o.isNull(key)) return null;
        Object v = o.opt(key);
        int[] c = {255, 255, 255, 255};
        if (v instanceof JSONArray) {
            JSONArray a = (JSONArray) v;
            if (a.length() < 3 || a.length() > 4) {
                r.error(JsonReader.at(path, key), "should be [r, g, b] or [r, g, b, a]");
                return null;
            }
            for (int i = 0; i < a.length(); i++) {
                double x = a.optDouble(i, -1);
                if (x < 0 || x > 255) {
                    r.error(JsonReader.at(path, key), "colour parts are 0..255");
                    return null;
                }
                c[i] = (int) x;
            }
            return c;
        }
        if (v instanceof String && ((String) v).matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?")) {
            String s = ((String) v).substring(1);
            for (int i = 0; i * 2 < s.length(); i++) c[i] = Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
            return c;
        }
        r.error(JsonReader.at(path, key), "should be [r, g, b, a] or \"#rrggbb\"");
        return null;
    }
}
