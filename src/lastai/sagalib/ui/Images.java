package lastai.sagalib.ui;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.characters.PersonAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import lastai.sagalib.SagaLog;
import lastai.sagalib.core.Shapes;
import lastai.sagalib.game.Textures;

import java.util.HashSet;
import java.util.Set;

/**
 * Image references of visuals, layers, cards, option tooltips and menus (SagaLib 1.5):
 * <ul>
 *   <li>"category:key" names an image of settings.json's "graphics" (illustrations:hel_sunspot,
 *   characters:...); a bare key is an illustration;</li>
 *   <li>a reference with a "/" is a file path (graphics/...png, loaded once);</li>
 *   <li>person:&lt;id&gt; is that person's portrait as it is now (an important person's id, or
 *   person:player);</li>
 *   <li>item:&lt;id&gt; is a commodity's or special item's icon, ship:&lt;hull or variant id&gt; the hull's
 *   sprite (for option tooltips and icon bars).</li>
 *   <li>any of these may end in a view, "#x,y,w,h": only that rectangle of the image shows (in
 *   visuals, layers and cards; Saga Forge writes its crops this way). Tooltips and icons show the
 *   whole image.</li>
 * </ul>
 * A reference that can't be found is logged once and draws nothing (a missing sprite name must never
 * reach the game's renderer: that is fatal).
 */
public final class Images {
    private static final Set<String> reported = new HashSet<String>();

    private Images() {}

    /**
     * Dynamic visuals: "set:&lt;id&gt;/&lt;key&gt;" is the image set's entry (it may be a view); other
     * references stay. Null when there is nothing to show: an empty key (a card not dealt yet), or
     * a set or key that isn't there (logged once).
     */
    public static String resolve(String ref) {
        if (ref == null || !ref.startsWith("set:")) return ref;
        int slash = ref.indexOf('/');
        String id = slash > 4 ? ref.substring(4, slash) : ref.substring(4);
        String key = slash > 4 ? ref.substring(slash + 1) : "";
        if (key.isEmpty()) return null;
        java.util.Map<String, String> set = lastai.sagalib.game.Saga.content() == null ? null : lastai.sagalib.game.Saga.content().imageSets.get(id);
        String to = set == null ? null : set.get(key);
        if (to == null && reported.add(ref))
            SagaLog.error("image \"" + ref + "\": " + (set == null ? "there is no image set \"" + id + "\"" : "image set \"" + id + "\" has no \"" + key + "\"") + "; the layer shows nothing");
        return to;
    }

    public static SpriteAPI sprite(String full) {
        if (full != null && full.startsWith("set:")) full = resolve(full);
        if (full == null || full.isEmpty()) return null;
        String ref = Shapes.viewBase(full);
        try {
            String file = filePath(ref);
            if (file != null) {
                if (!Textures.ensure(file)) return null;
                return Global.getSettings().getSprite(file);
            }
            String[] ck = categoryKey(ref);
            String name = Global.getSettings().getSpriteName(ck[0], ck[1]);
            if (name == null || name.isEmpty()) throw new IllegalArgumentException("no such image");
            Textures.note("a settings.json image (loaded by the game at startup, 0 ms)");
            return Global.getSettings().getSprite(ck[0], ck[1]);
        } catch (Throwable t) {
            Textures.note("not found");
            report(ref, t);
            return null;
        }
    }

    /**
     * The view of a reference ("...#x,y,w,h": a rectangle of the image) as fractions of sprite
     * {@code s} {u0, v0, u1, v1}, v from the top; null without one. A view that isn't four numbers,
     * or lies outside the image, is logged once and the whole image shows.
     */
    public static float[] view(String ref, SpriteAPI s) {
        if (s == null) return null;
        if (ref != null && ref.startsWith("set:")) ref = resolve(ref);
        if (!Shapes.hasView(ref)) return null;
        float[] px = Shapes.viewPixels(ref);
        float[] cell = Shapes.viewCell(px, s.getWidth(), s.getHeight());
        if (cell == null && reported.add(ref))
            SagaLog.error("image \"" + ref + "\": the view after # should be x,y,w,h inside the image (" + Math.round(s.getWidth()) + " × " + Math.round(s.getHeight()) + "); the whole image shows");
        return cell;
    }

    /** The texture file path of a reference (for TooltipMakerAPI.addImage and icons, which show the whole image: a view is dropped); null if unknown. */
    public static String path(String full) {
        if (full != null && full.startsWith("set:")) full = resolve(full);
        if (full == null || full.isEmpty()) return null;
        String ref = Shapes.viewBase(full);
        try {
            String file = filePath(ref);
            if (file != null) return Textures.ensure(file) ? file : null;
            String[] ck = categoryKey(ref);
            String name = Global.getSettings().getSpriteName(ck[0], ck[1]);
            if (name == null || name.isEmpty()) throw new IllegalArgumentException("no such image");
            return name;
        } catch (Throwable t) {
            report(ref, t);
            return null;
        }
    }

    /** True for references that change while the game runs (a person's portrait): look them up each time. */
    public static boolean isLive(String ref) { return ref != null && ref.startsWith("person:"); }

    /** The file of a path, person, item or ship reference; null for a category:key reference. Throws when the thing isn't there. */
    private static String filePath(String ref) {
        if (ref.startsWith("person:")) {
            String id = ref.substring("person:".length());
            PersonAPI p = "player".equals(id) ? Global.getSector().getPlayerPerson() : Global.getSector().getImportantPeople().getPerson(id);
            if (p == null) throw new IllegalArgumentException("no person \"" + id + "\" (an important person's id, or player)");
            String s = p.getPortraitSprite();
            if (s == null || s.isEmpty()) throw new IllegalArgumentException("person \"" + id + "\" has no portrait");
            return s;
        }
        if (ref.startsWith("item:")) {
            String id = ref.substring("item:".length());
            try {
                if (Global.getSettings().getCommoditySpec(id) != null) return Global.getSettings().getCommoditySpec(id).getIconName();
            } catch (Throwable ignored) {
                // not a commodity: try a special item
            }
            if (Global.getSettings().getSpecialItemSpec(id) != null) return Global.getSettings().getSpecialItemSpec(id).getIconName();
            throw new IllegalArgumentException("no commodity or special item \"" + id + "\"");
        }
        if (ref.startsWith("ship:")) {
            String id = ref.substring("ship:".length());
            try {
                if (Global.getSettings().doesVariantExist(id)) return Global.getSettings().getVariant(id).getHullSpec().getSpriteName();
            } catch (Throwable ignored) {
                // not a variant: try a hull
            }
            return Global.getSettings().getHullSpec(id).getSpriteName();
        }
        if (ref.contains("/")) return ref;
        return null;
    }

    private static String[] categoryKey(String ref) {
        int colon = ref.indexOf(':');
        return colon > 0 ? new String[]{ref.substring(0, colon), ref.substring(colon + 1)} : new String[]{"illustrations", ref};
    }

    private static void report(String ref, Throwable t) {
        if (reported.add(ref))
            SagaLog.error("image \"" + ref + "\" not found (category:key of settings.json graphics, a file path, person:, item: or ship:): " + t.getMessage());
    }
}
