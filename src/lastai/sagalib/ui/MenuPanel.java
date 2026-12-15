package lastai.sagalib.ui;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.CustomVisualDialogDelegate.DialogCallbacks;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.ButtonAPI;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.UIComponentAPI;
import com.fs.starfarer.api.util.Misc;
import lastai.sagalib.SagaLog;
import lastai.sagalib.core.Exchange;
import lastai.sagalib.core.Values;
import lastai.sagalib.game.GameEffects;
import lastai.sagalib.game.GameMemory;
import lastai.sagalib.game.Items;
import lastai.sagalib.game.Saga;
import lastai.sagalib.model.MenuDef;
import lastai.sagalib.model.VisualsDef;
import org.lwjgl.input.Keyboard;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The content of a special menu (SagaLib 1.5): an exchange (offers with prices, stock and a
 * "Take" button each, in a scrolling list) or a document (pages with Previous / Next). Built from
 * the game's own UI elements (TooltipMakerAPI text, images and buttons), so it looks like the rest
 * of the game. Every change goes through vanilla's cargo and credits, with the usual "Gained" /
 * "Lost" lines added to the dialog's text under the menu.
 */
public final class MenuPanel implements CustomUIPanelPlugin {
    private static final float PAD = 10f, HEADER = 40f, FOOTER = 40f;

    private final MenuDef menu;
    private final InteractionDialogAPI dialog;
    private final Map<String, MemoryAPI> memoryMap;
    private CustomPanelAPI panel;
    private DialogCallbacks callbacks;
    private final List<UIComponentAPI> parts = new ArrayList<UIComponentAPI>();
    private int page;
    /** Offers taken while the menu was open (for $sagaforge_menu_taken). */
    int taken;
    private final Wallet wallet = new Wallet();

    public MenuPanel(MenuDef menu, InteractionDialogAPI dialog, Map<String, MemoryAPI> memoryMap) {
        this.menu = menu;
        this.dialog = dialog;
        this.memoryMap = memoryMap;
    }

    void init(CustomPanelAPI panel, DialogCallbacks callbacks) {
        this.panel = panel;
        this.callbacks = callbacks;
        layout();
    }

    private void layout() {
        for (UIComponentAPI c : parts) {
            // a scrolling element is added inside a scroller: remove that, or the old page stays
            // under the new one (run 15: the document's pages drew over each other)
            if (c instanceof TooltipMakerAPI && ((TooltipMakerAPI) c).getExternalScroller() != null)
                panel.removeComponent(((TooltipMakerAPI) c).getExternalScroller());
            panel.removeComponent(c);
        }
        parts.clear();
        float w = menu.width, h = menu.height;

        TooltipMakerAPI head = panel.createUIElement(w - 2 * PAD, HEADER, false);
        head.setParaFontOrbitron();
        head.addPara(fill(menu.title), Misc.getBasePlayerColor(), 0f);
        head.setParaFontDefault();
        if (!menu.isDocument()) {
            LabelAPI bal = head.addPara(menu.label("balance", "currency", menu.currencyName).replace("%", "%%").replace("{amount}", "%s"), 0f, Misc.getHighlightColor(), Misc.getWithDGS(wallet.currency()));
            bal.setAlignment(Alignment.RMID);
            bal.getPosition().inTR(0f, 0f);
        }
        add(head).inTL(PAD, PAD);

        if (menu.isDocument()) document(w, h);
        else exchange(w, h);

        TooltipMakerAPI foot = panel.createUIElement(w - 2 * PAD, FOOTER - PAD, false);
        ButtonAPI close = foot.addButton(menu.label("close"), "sf_close", 140f, 26f, 0f);
        close.setShortcut(Keyboard.KEY_ESCAPE, false);
        close.getPosition().inTR(0f, 0f);
        if (menu.isDocument() && menu.pages.size() > 1) {
            ButtonAPI prev = foot.addButton(menu.label("previous"), "sf_prev", 140f, 26f, 0f);
            prev.getPosition().inTL(0f, 0f);
            prev.setEnabled(page > 0);
            prev.setShortcut(Keyboard.KEY_LEFT, false);
            ButtonAPI next = foot.addButton(menu.label("next"), "sf_next", 140f, 26f, 0f);
            next.getPosition().inTL(150f, 0f);
            next.setEnabled(page < menu.pages.size() - 1);
            next.setShortcut(Keyboard.KEY_RIGHT, false);
            LabelAPI n = foot.addPara(menu.label("page", "page", String.valueOf(page + 1), "pages", String.valueOf(menu.pages.size())), Misc.getGrayColor(), 0f);
            n.getPosition().inTL(310f, 6f);
        }
        add(foot).inBL(PAD, PAD);
    }

    private PositionAPI add(TooltipMakerAPI t) {
        parts.add(t);
        return panel.addUIElement(t);
    }

    private void exchange(float w, float h) {
        float bodyH = h - HEADER - FOOTER - 2 * PAD;
        float leftW = (w - 3 * PAD) * 0.36f, rightW = w - 3 * PAD - leftW;
        TooltipMakerAPI left = panel.createUIElement(leftW, bodyH, false);
        picture(left, menu.image, leftW, leftW * 0.625f);
        if (!menu.text.isEmpty()) left.addPara(fill(menu.text), PAD);
        add(left).inTL(PAD, HEADER + PAD);

        TooltipMakerAPI list = panel.createUIElement(rightW, bodyH, true);
        for (MenuDef.Offer o : menu.offers) offer(list, o, rightW - 20f);
        panel.addUIElement(list).inTL(2 * PAD + leftW, HEADER + PAD);
        parts.add(list);
    }

    private void offer(TooltipMakerAPI list, MenuDef.Offer o, float w) {
        String icon = o.image != null ? Images.path(o.image) : null;
        if (icon == null) icon = iconOf(o);
        TooltipMakerAPI row = icon != null ? list.beginImageWithText(icon, 48f) : list;
        row.addPara(fill(o.name), Misc.getHighlightColor(), 0f);
        if (!o.text.isEmpty()) row.addPara(fill(o.text), 2f);
        List<String> terms = new ArrayList<String>();
        if (o.price > 0) terms.add(Misc.getWithDGS(o.price) + " " + menu.currencyName);
        for (String c : o.cost) terms.add(MenuDef.qtyOf(c) + " × " + itemName(MenuDef.itemOf(c)));
        List<String> gets = new ArrayList<String>();
        for (String g : o.give) gets.add(MenuDef.qtyOf(g) + " × " + itemName(MenuDef.itemOf(g)));
        for (String b : o.blueprints) gets.add(blueprintName(b));
        for (String s : o.ships) gets.add(shipName(s));
        if (o.gain > 0) gets.add(Misc.getWithDGS(o.gain) + " " + menu.currencyName);
        String line = (terms.isEmpty() ? menu.label("free") : menu.label("costs", "cost", join(terms))) + (gets.isEmpty() ? "" : " " + menu.label("gives", "gain", join(gets)));
        int left = Exchange.left(menu, o, wallet);
        if (left >= 0) line += "  " + menu.label("left", "left", String.valueOf(left));
        row.addPara(line, Misc.getGrayColor(), 2f);
        if (icon != null) list.addImageWithText(PAD);
        String why = Exchange.blocked(menu, o, wallet);
        ButtonAPI b = list.addButton(why == null ? menu.label(o.price > 0 || !o.cost.isEmpty() ? "takeOffer" : "take") : why, "sf_offer:" + o.id, 220f, 24f, 4f);
        b.setEnabled(why == null);
        list.addSpacer(PAD);
    }

    private void document(float w, float h) {
        if (menu.pages.isEmpty()) return;
        page = Math.max(0, Math.min(page, menu.pages.size() - 1));
        MenuDef.Page p = menu.pages.get(page);
        firstSight(p);
        float bodyH = h - HEADER - FOOTER - 2 * PAD;
        boolean pic = p.image != null && !p.image.isEmpty();
        float picW = pic ? (w - 3 * PAD) * 0.42f : 0f;
        if (pic) {
            TooltipMakerAPI left = panel.createUIElement(picW, bodyH, false);
            picture(left, p.image, picW, Math.min(bodyH, picW * 0.625f));
            add(left).inTL(PAD, HEADER + PAD);
        }
        float textW = w - 2 * PAD - (pic ? picW + PAD : 0f);
        TooltipMakerAPI text = panel.createUIElement(textW, bodyH, true);
        if (!p.title.isEmpty()) {
            text.setParaFontOrbitron();
            text.addPara(fill(p.title), Misc.getHighlightColor(), 0f);
            text.setParaFontDefault();
        }
        for (String para : fill(p.text).split("\n\n")) text.addPara(para, PAD);
        // task #100: what the page gives (a button, or a line once it was given on reading)
        if (p.gift != null) {
            boolean got = flag(MenuDef.pageKey(menu.id, p.id, "gift"));
            String what = giftText(p.gift);
            if ("button".equals(p.gift.how)) {
                text.addPara(menu.label("holds", "gift", what), Misc.getGrayColor(), 2 * PAD);
                String words = got ? (p.gift.taken.isEmpty() ? menu.label("extracted") : fill(p.gift.taken)) : (p.gift.button.isEmpty() ? menu.label("extract") : fill(p.gift.button));
                ButtonAPI b = text.addButton(words, "sf_gift", 220f, 24f, PAD);
                b.setEnabled(!got);
            } else if (got) {
                text.addPara(menu.label("recovered", "gift", what), Misc.getGrayColor(), 2 * PAD);
            }
        }
        panel.addUIElement(text).inTL(PAD + (pic ? picW + PAD : 0f), HEADER + PAD);
        parts.add(text);
    }

    /**
     * Task #100: the first time this playthrough a page is shown, its actions run (quiet ops, "Gained" lines
     * under the menu) and a gift given on reading is given.
     */
    private void firstSight(MenuDef.Page p) {
        String read = MenuDef.pageKey(menu.id, p.id, "read");
        if (!p.read.isEmpty() && !flag(read)) {
            GameMemory.global().set(read, true);
            lastai.sagalib.game.QuietRunner.run("menu " + menu.id + ", page " + p.id, p.read, dialog.getTextPanel());
        }
        if (p.gift != null && "read".equals(p.gift.how)) give(p);
    }

    /** Gives the page's gift once per playthrough; it counts as an offer taken this visit. */
    private void give(MenuDef.Page p) {
        String key = MenuDef.pageKey(menu.id, p.id, "gift");
        if (p.gift == null || flag(key)) return;
        GameMemory.global().set(key, true);
        GameEffects fx = new GameEffects(dialog.getTextPanel());
        try {
            for (String it : p.gift.items) fx.item(MenuDef.itemOf(it), MenuDef.qtyOf(it));
            for (String b : p.gift.blueprints) fx.blueprint(MenuDef.blueprintKind(b), MenuDef.blueprintId(b));
            for (String s : p.gift.ships) fx.ship(s);
            if (p.gift.credits > 0) fx.credits(p.gift.credits);
        } catch (Throwable t) {
            SagaLog.error("menu " + menu.id + ", page " + p.id + ": giving the gift failed", t);
        }
        taken++;
    }

    private static boolean flag(String key) {
        Object v = GameMemory.global().get(key);
        return Boolean.TRUE.equals(v) || "true".equals(String.valueOf(v));
    }

    /** "Paragon blueprint, 20 × Supplies, Hound (Standard), 5,000 credits". */
    private static String giftText(MenuDef.Gift g) {
        List<String> parts = new ArrayList<String>();
        for (String b : g.blueprints) parts.add(blueprintName(b));
        for (String it : g.items) parts.add(MenuDef.qtyOf(it) + " × " + itemName(MenuDef.itemOf(it)));
        for (String s : g.ships) parts.add(shipName(s));
        if (g.credits > 0) parts.add(Misc.getWithDGS(g.credits) + " credits");
        return join(parts);
    }

    static String blueprintName(String b) {
        String kind = MenuDef.blueprintKind(b), id = MenuDef.blueprintId(b);
        try {
            if ("ship".equals(kind)) return Global.getSettings().getHullSpec(id).getHullName() + " blueprint";
            if ("weapon".equals(kind)) return Global.getSettings().getWeaponSpec(id).getWeaponName() + " blueprint";
            return Global.getSettings().getFighterWingSpec(id).getWingName() + " blueprint";
        } catch (Throwable t) {
            return id + " blueprint";
        }
    }

    /** A picture in a tooltip: a named visual (framed, layered, animated) as a custom panel, or a plain image. */
    private void picture(TooltipMakerAPI t, String ref, float w, float h) {
        if (ref == null || ref.isEmpty()) return;
        VisualsDef.Visual v = Saga.content() == null ? null : Saga.content().visuals.get(ref);
        if (v != null) {
            VisualPanel vp = new VisualPanel(v);
            float[] own = lastai.sagalib.core.Formats.inlineSize(v.format, v.width, v.height, w);
            float s = Math.min(1f, Math.min(w / own[0], h / own[1]));
            CustomPanelAPI c = Global.getSettings().createCustom(own[0] * s, own[1] * s, vp);
            t.addCustom(c, 0f);
            return;
        }
        String path = Images.path(ref);
        if (path != null) t.addImage(path, w, h, 0f);
    }

    private String fill(String text) {
        if (text == null) return "";
        try {
            return Global.getSector().getRules().performTokenReplacement(null, text, dialog.getInteractionTarget(), memoryMap);
        } catch (Throwable t) {
            return text;
        }
    }

    private static String join(List<String> parts) {
        StringBuilder b = new StringBuilder();
        for (String p : parts) {
            if (b.length() > 0) b.append(", ");
            b.append(p);
        }
        return b.toString();
    }

    static String itemName(String id) {
        try {
            Items.Kind k = Items.kindOf(id);
            if (k == Items.Kind.COMMODITY) return Global.getSettings().getCommoditySpec(id).getName();
            if (k == Items.Kind.SPECIAL) return Global.getSettings().getSpecialItemSpec(id).getName();
            if (k == Items.Kind.WEAPON) return Global.getSettings().getWeaponSpec(id).getWeaponName();
            if (k == Items.Kind.FIGHTER) return Global.getSettings().getFighterWingSpec(id).getWingName();
        } catch (Throwable ignored) {
            // the id is shown
        }
        return id;
    }

    static String shipName(String variant) {
        try {
            return Global.getSettings().getVariant(variant).getFullDesignationWithHullName();
        } catch (Throwable t) {
            return variant;
        }
    }

    static String iconOf(MenuDef.Offer o) {
        try {
            if (!o.give.isEmpty()) {
                String id = MenuDef.itemOf(o.give.get(0));
                Items.Kind k = Items.kindOf(id);
                if (k == Items.Kind.COMMODITY) return Global.getSettings().getCommoditySpec(id).getIconName();
                if (k == Items.Kind.SPECIAL) return Global.getSettings().getSpecialItemSpec(id).getIconName();
                if (k == Items.Kind.WEAPON) return Global.getSettings().getWeaponSpec(id).getTurretSpriteName();
            }
            if (!o.blueprints.isEmpty()) return Global.getSettings().getSpecialItemSpec(MenuDef.blueprintKind(o.blueprints.get(0)) + "_bp").getIconName();
            if (!o.ships.isEmpty()) return Global.getSettings().getVariant(o.ships.get(0)).getHullSpec().getSpriteName();
        } catch (Throwable ignored) {
            // no icon
        }
        return null;
    }

    @Override
    public void buttonPressed(Object id) {
        if (!(id instanceof String)) return;
        String s = (String) id;
        if ("sf_close".equals(s)) {
            callbacks.dismissDialog();
            return;
        }
        if ("sf_gift".equals(s) && page >= 0 && page < menu.pages.size()) give(menu.pages.get(page));
        else if ("sf_prev".equals(s)) page--;
        else if ("sf_next".equals(s)) page++;
        else if (s.startsWith("sf_offer:")) {
            MenuDef.Offer o = menu.offer(s.substring("sf_offer:".length()));
            if (o != null && Exchange.take(menu, o, wallet)) taken++;
        }
        layout();
    }

    @Override
    public void positionChanged(PositionAPI position) {}

    @Override
    public void renderBelow(float alphaMult) {
        PositionAPI p = panel == null ? null : panel.getPosition();
        if (p == null) return;
        VisualDraw.fill(p.getX(), p.getY(), p.getWidth(), p.getHeight(), 0f, new Color(0, 0, 0, 235), alphaMult);
        VisualDraw.outline(p.getX(), p.getY(), p.getWidth(), p.getHeight(), 0f, 1f, Misc.getDarkPlayerColor(), alphaMult);
    }

    @Override
    public void render(float alphaMult) {}

    @Override
    public void advance(float amount) {}

    @Override
    public void processInput(List<InputEventAPI> events) {}

    /** The player's side of an exchange, through vanilla's cargo, credits and global memory. */
    private final class Wallet implements Exchange.Wallet {
        private CargoAPI cargo() { return Global.getSector().getPlayerFleet().getCargo(); }

        private GameEffects fx() { return new GameEffects(dialog.getTextPanel()); }

        @Override
        public int currency() {
            if ("credits".equals(menu.currency)) return (int) cargo().getCredits().get();
            if ("item".equals(menu.currency)) return items(menu.currencyId);
            Double d = Values.number(GameMemory.global().get(menu.currencyId));
            return d == null ? 0 : d.intValue();
        }

        @Override
        public void addCurrency(int delta) {
            if ("credits".equals(menu.currency)) fx().credits(delta);
            else if ("item".equals(menu.currency)) changeItems(menu.currencyId, delta);
            else GameMemory.global().set(menu.currencyId, currency() + delta);
        }

        @Override
        public int items(String item) {
            try {
                Items.Kind k = Items.kindOf(item);
                if (k == Items.Kind.COMMODITY) return (int) cargo().getCommodityQuantity(item);
                if (k == Items.Kind.SPECIAL) return (int) cargo().getQuantity(CargoAPI.CargoItemType.SPECIAL, new com.fs.starfarer.api.campaign.SpecialItemData(item, null));
                if (k == Items.Kind.WEAPON) return cargo().getNumWeapons(item);
                if (k == Items.Kind.FIGHTER) return cargo().getNumFighters(item);
            } catch (Throwable t) {
                SagaLog.error("menu " + menu.id + ": can't count item \"" + item + "\"", t);
            }
            return 0;
        }

        @Override
        public void changeItems(String item, int qty) { fx().item(item, qty); }

        @Override
        public void addShip(String variant) { fx().ship(variant); }

        @Override
        public void addBlueprint(String kind, String id) { fx().blueprint(kind, id); }

        @Override
        public int taken(String key) {
            Double d = Values.number(GameMemory.global().get(key));
            return d == null ? 0 : d.intValue();
        }

        @Override
        public void setTaken(String key, int n) { GameMemory.global().set(key, n); }
    }
}
