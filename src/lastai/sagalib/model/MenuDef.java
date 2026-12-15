package lastai.sagalib.model;

import lastai.sagalib.core.JsonReader;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A special menu (SagaLib 1.5, docs/FORMAT.md "Menus"): data/sagaforge/menus/&lt;id&gt;.json, opened
 * from a dialog by {@code SF_Menu <id>} as a full-screen panel over it (vanilla's
 * InteractionDialogAPI.showCustomVisualDialog, as the Eventide duel and UAF's trade zone use it).
 * When it closes, the dialog fires the rule trigger {@link #closeTrigger}.
 * <ul>
 *   <li>{@code exchange}: offers bought with a currency (credits, an item, or a $global number),
 *   items, or both; each offer can have a stock (counted per playthrough).</li>
 *   <li>{@code document}: pages of text and pictures (a datapad, a letter, a log) with Previous and Next.</li>
 * </ul>
 */
public final class MenuDef {
    public static final List<String> TYPES = Arrays.asList("exchange", "document");
    public static final List<String> CURRENCIES = Arrays.asList("credits", "item", "variable");

    public static final class Offer {
        public String id;
        public String name;
        public String text = "";
        /** An image reference or visual id shown with the offer; null = the first given item's icon. */
        public String image;
        /** Currency the offer costs (0 = none). */
        public int price;
        /** Currency the offer gives (a "redeem" offer: hand in items for currency). */
        public int gain;
        /** Items it takes, "item:qty". */
        public final List<String> cost = new ArrayList<String>();
        /** Items it gives, "item:qty". */
        public final List<String> give = new ArrayList<String>();
        /** Blueprints it gives, "ship:&lt;hull&gt;", "weapon:&lt;weapon&gt;", "fighter:&lt;wing&gt;" (vanilla's blueprint items). */
        public final List<String> blueprints = new ArrayList<String>();
        /** Ship variants it gives. */
        public final List<String> ships = new ArrayList<String>();
        /** How often it can be taken per playthrough (0 = no limit). */
        public int stock;
    }

    public static final class Page {
        /** Task #100: names the page in its memory keys (default: its position, 1, 2, …). */
        public String id;
        public String title = "";
        public String image;
        public String text = "";
        /** Task #100: what the page gives, once per playthrough; null = nothing. */
        public Gift gift;
        /** Task #100: actions run the first time the page is shown (once per playthrough), as quiet ops. */
        public final List<lastai.sagalib.core.QuietOps.Op> read = new ArrayList<lastai.sagalib.core.QuietOps.Op>();
    }

    /** Task #100: a page's gift: items, blueprints, ships, credits; taken with a button or on first read. */
    public static final class Gift {
        public final List<String> items = new ArrayList<String>();
        /** "ship:&lt;hull&gt;", "weapon:&lt;weapon&gt;", "fighter:&lt;wing&gt;": vanilla's blueprint items. */
        public final List<String> blueprints = new ArrayList<String>();
        public final List<String> ships = new ArrayList<String>();
        public int credits;
        /** "button" (default): a button on the page; "read": given when the page is first shown. */
        public String how = "button";
        /** The button's words (default: the label "extract"); after taking it, {@link #taken} (default "extracted"). */
        public String button = "", taken = "";

        public boolean isEmpty() { return items.isEmpty() && blueprints.isEmpty() && ships.isEmpty() && credits <= 0; }
    }

    public static final List<String> GIFT_HOW = Arrays.asList("button", "read");
    public static final List<String> BLUEPRINT_KINDS = Arrays.asList("ship", "weapon", "fighter");

    /** Task #100: a page's $global key: "read" (its actions ran) or "gift" (its gift was taken). */
    public static String pageKey(String menu, String page, String what) { return "$global.sagaforge_menu_" + menu + "_" + page + "_" + what; }

    public String id;
    public String type = "exchange";
    public String title = "";
    public String text = "";
    public String image;
    public float width = 1000, height = 650;
    /** The rule trigger fired when the menu closes (default &lt;id&gt;_closed); empty = none. */
    public String closeTrigger;
    public String currency = "credits";
    /** The item id or the $global key of the currency. */
    public String currencyId;
    public String currencyName = "credits";
    public final List<Offer> offers = new ArrayList<Offer>();
    public final List<Page> pages = new ArrayList<Page>();
    /**
     * The menu's own words (buttons, the balance, the offer lines), translatable like its other texts
     * (SagaLib 1.5, task #100): {@link #LABELS} with the menu's "labels" over them. Placeholders in
     * braces ({amount}, {currency}, {cost}, {gain}, {left}, {page}, {pages}) are filled in.
     */
    public final Map<String, String> labels = new LinkedHashMap<String, String>(LABELS);
    public String source;

    /** The default words of a menu (English), by key. */
    public static final Map<String, String> LABELS = new LinkedHashMap<String, String>();
    static {
        LABELS.put("close", "Close");
        LABELS.put("previous", "Previous");
        LABELS.put("next", "Next");
        LABELS.put("page", "Page {page} of {pages}");
        LABELS.put("balance", "You have {amount} {currency}");
        LABELS.put("free", "Free");
        LABELS.put("costs", "Costs {cost}");
        LABELS.put("gives", "for {gain}");
        LABELS.put("left", "({left} left)");
        LABELS.put("take", "Take");
        LABELS.put("takeOffer", "Take this offer");
        LABELS.put("soldOut", "Sold out");
        LABELS.put("notEnough", "Not enough {currency}");
        LABELS.put("missingItems", "Missing items");
        LABELS.put("holds", "On this page: {gift}");
        LABELS.put("extract", "Extract");
        LABELS.put("extracted", "Extracted");
        LABELS.put("recovered", "Recovered: {gift}");
    }

    /** A label with its placeholders filled: pairs of name and value ("amount", "12", ...). */
    public String label(String key, String... pairs) {
        String s = labels.get(key);
        if (s == null) s = LABELS.get(key);
        if (s == null) return key;
        for (int i = 0; i + 1 < pairs.length; i += 2) s = s.replace("{" + pairs[i] + "}", pairs[i + 1]);
        return s;
    }

    public boolean isDocument() { return "document".equals(type); }

    public Offer offer(String id) {
        for (Offer o : offers) if (o.id.equals(id)) return o;
        return null;
    }

    /** The $global key counting how often an offer was taken. */
    public static String takenKey(String menu, String offer) { return "$global.sagaforge_menu_" + menu + "_" + offer + "_taken"; }

    public static MenuDef parse(JSONObject o, JsonReader r) {
        if (!r.checkFormat(o)) return null;
        MenuDef m = new MenuDef();
        m.source = r.file;
        m.id = r.str(o, "id", "$", true, null);
        if (m.id == null) return null;
        m.type = VisualsDef.oneOf(o, "type", "$", r, TYPES, "exchange");
        m.title = r.str(o, "title", "$", false, "");
        m.text = r.str(o, "text", "$", false, "");
        m.image = r.str(o, "image", "$", false, null);
        m.width = VisualsDef.size(o, "width", "$", r, 1000);
        m.height = VisualsDef.size(o, "height", "$", r, 650);
        m.closeTrigger = r.str(o, "closeTrigger", "$", false, m.id + "_closed");
        JSONObject c = r.obj(o, "currency", "$", false);
        if (c != null) {
            m.currency = VisualsDef.oneOf(c, "kind", "$.currency", r, CURRENCIES, "credits");
            m.currencyId = r.str(c, "id", "$.currency", !"credits".equals(m.currency), null);
            if (m.currencyId == null && !"credits".equals(m.currency)) m.currency = "credits";
            if ("variable".equals(m.currency) && !m.currencyId.startsWith("$global.")) {
                r.error("$.currency.id", "a variable currency is a $global key (\"$global." + m.currencyId.replace("$", "") + "\"); that is used");
                m.currencyId = "$global." + m.currencyId.replace("$", "");
            }
            m.currencyName = r.str(c, "name", "$.currency", false, "credits".equals(m.currency) ? "credits" : m.currencyId);
        }
        for (JsonReader.Indexed e : r.objects(o, "offers", "$")) {
            Offer f = new Offer();
            f.id = r.str(e.json, "id", e.path, true, null);
            if (f.id == null) continue;
            if (m.offer(f.id) != null) {
                r.error(JsonReader.at(e.path, "id"), "offer \"" + f.id + "\" is listed twice; this one is skipped");
                continue;
            }
            f.name = r.str(e.json, "name", e.path, false, f.id);
            f.text = r.str(e.json, "text", e.path, false, "");
            f.image = r.str(e.json, "image", e.path, false, null);
            f.price = (int) VisualsDef.num(e.json, "price", e.path, r, 0, 0);
            f.gain = (int) VisualsDef.num(e.json, "gain", e.path, r, 0, 0);
            f.stock = (int) VisualsDef.num(e.json, "stock", e.path, r, 0, 0);
            f.cost.addAll(items(e.json, "cost", e.path, r));
            f.give.addAll(items(e.json, "give", e.path, r));
            f.blueprints.addAll(blueprints(e.json, e.path, r));
            f.ships.addAll(r.strings(e.json, "ships", e.path));
            if (f.give.isEmpty() && f.blueprints.isEmpty() && f.ships.isEmpty() && f.gain == 0)
                r.warn(e.path, "offer \"" + f.id + "\" gives nothing (give, blueprints, ships or gain)");
            m.offers.add(f);
        }
        JSONObject lb = r.obj(o, "labels", "$", false);
        if (lb != null) {
            for (Iterator<?> it = lb.keys(); it.hasNext(); ) {
                String k = String.valueOf(it.next());
                if (k.startsWith("_")) continue;
                if (!LABELS.containsKey(k)) {
                    r.warn("$.labels." + k, "unknown label \"" + k + "\" (" + LABELS.keySet() + "); ignored");
                    continue;
                }
                String v = r.str(lb, k, "$.labels", false, "");
                if (v != null && !v.trim().isEmpty()) m.labels.put(k, v);
            }
        }
        for (JsonReader.Indexed e : r.objects(o, "pages", "$")) {
            Page p = new Page();
            p.id = r.str(e.json, "id", e.path, false, String.valueOf(m.pages.size() + 1));
            for (Page q : m.pages) if (q.id.equals(p.id)) r.error(JsonReader.at(e.path, "id"), "page id \"" + p.id + "\" is used twice: they share their memory (read, gift taken)");
            p.title = r.str(e.json, "title", e.path, false, "");
            p.image = r.str(e.json, "image", e.path, false, null);
            p.text = r.str(e.json, "text", e.path, false, "");
            JSONObject g = r.obj(e.json, "gift", e.path, false);
            if (g != null) {
                String gp = JsonReader.at(e.path, "gift");
                Gift gift = new Gift();
                gift.items.addAll(items(g, "items", gp, r));
                gift.blueprints.addAll(blueprints(g, gp, r));
                gift.ships.addAll(r.strings(g, "ships", gp));
                gift.credits = (int) VisualsDef.num(g, "credits", gp, r, 0, 0);
                gift.how = VisualsDef.oneOf(g, "how", gp, r, GIFT_HOW, "button");
                gift.button = r.str(g, "button", gp, false, "");
                gift.taken = r.str(g, "taken", gp, false, "");
                if (gift.isEmpty()) r.warn(gp, "page \"" + p.id + "\" has a gift with nothing in it");
                else p.gift = gift;
            }
            List<lastai.sagalib.core.QuietOps.Op> read = lastai.sagalib.core.QuietOps.parse(e.json, "read", e.path, r);
            if (read != null) p.read.addAll(read);
            m.pages.add(p);
        }
        if (m.isDocument() && m.pages.isEmpty()) r.warn("$.pages", "document \"" + m.id + "\" has no pages");
        if (!m.isDocument() && m.offers.isEmpty()) r.warn("$.offers", "exchange \"" + m.id + "\" has no offers");
        return m;
    }

    /** "kind:id" blueprint entries (kind ship, weapon or fighter); bad ones are reported and skipped. */
    static List<String> blueprints(JSONObject o, String path, JsonReader r) {
        List<String> out = new ArrayList<String>();
        for (String b : r.strings(o, "blueprints", path)) {
            int colon = b.indexOf(':');
            if (colon <= 0 || !BLUEPRINT_KINDS.contains(b.substring(0, colon).trim()) || b.substring(colon + 1).trim().isEmpty()) r.error(JsonReader.at(path, "blueprints"), "\"" + b + "\" should be ship:<hull>, weapon:<weapon> or fighter:<wing>; skipped");
            else out.add(b.substring(0, colon).trim() + ":" + b.substring(colon + 1).trim());
        }
        return out;
    }

    /** The kind ("ship", "weapon", "fighter") of a "kind:id" blueprint entry. */
    public static String blueprintKind(String b) { return b.substring(0, b.indexOf(':')); }

    /** The id of a "kind:id" blueprint entry. */
    public static String blueprintId(String b) { return b.substring(b.indexOf(':') + 1); }

    /** "item:qty" entries (qty defaults to 1); bad ones are reported and skipped. */
    static List<String> items(JSONObject o, String key, String path, JsonReader r) {
        List<String> out = new ArrayList<String>();
        List<String> raw = r.strings(o, key, path);
        for (int i = 0; i < raw.size(); i++) {
            String s = raw.get(i).trim();
            int colon = s.lastIndexOf(':');
            if (colon > 0) {
                try {
                    if (Integer.parseInt(s.substring(colon + 1).trim()) <= 0) throw new NumberFormatException();
                } catch (NumberFormatException ex) {
                    r.error(JsonReader.at(JsonReader.at(path, key), i), "\"" + s + "\" should be item:quantity (a whole number above 0); skipped");
                    continue;
                }
            } else s = s + ":1";
            out.add(s);
        }
        return out;
    }

    /** The item id of an "item:qty" entry. */
    public static String itemOf(String entry) { return entry.substring(0, entry.lastIndexOf(':')); }

    public static int qtyOf(String entry) { return Integer.parseInt(entry.substring(entry.lastIndexOf(':') + 1).trim()); }
}
