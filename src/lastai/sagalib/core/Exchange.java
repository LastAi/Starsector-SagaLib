package lastai.sagalib.core;

import lastai.sagalib.model.MenuDef;

/**
 * The rules of an exchange menu (SagaLib 1.5, docs/FORMAT.md "Menus"): whether the player can take
 * an offer, and taking it. The game layer supplies the player's side ({@link Wallet}).
 */
public final class Exchange {
    private Exchange() {}

    /** The player's side: the currency, the cargo, and the per-playthrough counters. */
    public interface Wallet {
        int currency();

        void addCurrency(int delta);

        int items(String item);

        /** Adds (qty &gt; 0) or removes items. */
        void changeItems(String item, int qty);

        void addShip(String variant);

        /** A blueprint item: "ship", "weapon" or "fighter", and the id. */
        void addBlueprint(String kind, String id);

        int taken(String key);

        void setTaken(String key, int n);
    }

    /** Null if the offer can be taken, else the reason shown on its button (the labels soldOut, notEnough, missingItems). */
    public static String blocked(MenuDef m, MenuDef.Offer o, Wallet w) {
        if (o.stock > 0 && w.taken(MenuDef.takenKey(m.id, o.id)) >= o.stock) return m.label("soldOut");
        if (o.price > 0 && w.currency() < o.price) return m.label("notEnough", "currency", m.currencyName);
        for (String c : o.cost) {
            if (w.items(MenuDef.itemOf(c)) < MenuDef.qtyOf(c)) return m.label("missingItems");
        }
        return null;
    }

    /** How many are left (−1 = no limit). */
    public static int left(MenuDef m, MenuDef.Offer o, Wallet w) {
        if (o.stock <= 0) return -1;
        return Math.max(0, o.stock - w.taken(MenuDef.takenKey(m.id, o.id)));
    }

    /** Takes the offer if it can be taken; true if it was. */
    public static boolean take(MenuDef m, MenuDef.Offer o, Wallet w) {
        if (blocked(m, o, w) != null) return false;
        if (o.price > 0) w.addCurrency(-o.price);
        for (String c : o.cost) w.changeItems(MenuDef.itemOf(c), -MenuDef.qtyOf(c));
        for (String g : o.give) w.changeItems(MenuDef.itemOf(g), MenuDef.qtyOf(g));
        for (String b : o.blueprints) w.addBlueprint(MenuDef.blueprintKind(b), MenuDef.blueprintId(b));
        for (String s : o.ships) w.addShip(s);
        if (o.gain > 0) w.addCurrency(o.gain);
        String key = MenuDef.takenKey(m.id, o.id);
        w.setTaken(key, w.taken(key) + 1);
        return true;
    }
}
