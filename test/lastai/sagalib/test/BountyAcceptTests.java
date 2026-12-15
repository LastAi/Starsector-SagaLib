package lastai.sagalib.test;

import lastai.sagalib.core.BountyAccept;

/**
 * SagaLib 1.5.0, task #88: core/BountyAccept calls MagicLib's ActiveBounty.acceptBounty in the form the
 * installed MagicLib has, and with MagicLib 1.5.8 or later only the new one. The stand-ins copy the two
 * signatures (javap, MagicLib 1.5.6 and 1.6.1), with Object for SectorEntityToken.
 */
public final class BountyAcceptTests {
    /** MagicLib 1.5.6: acceptBounty(SectorEntityToken, Float rewardCredits, Float rewardReputation, String rewardFaction). */
    public static class Old {
        public Object source; public Float credits, reputation; public String faction; public int calls;
        public void acceptBounty(Object source, Float credits, Float reputation, String faction) {
            this.source = source; this.credits = credits; this.reputation = reputation; this.faction = faction; calls++;
        }
    }

    /** MagicLib 1.5.8+ (1.6.1): acceptBounty(SectorEntityToken, Float rewardReputation, String rewardFaction). */
    public static class New {
        public Object source; public Float reputation; public String faction; public int calls;
        public void acceptBounty(Object source, Float reputation, String faction) {
            this.source = source; this.reputation = reputation; this.faction = faction; calls++;
        }
    }

    /** Both forms (a MagicLib that kept the old one for other mods): the 3-argument one wins. */
    public static class Both extends New {
        public int oldCalls;
        public void acceptBounty(Object source, Float credits, Float reputation, String faction) { oldCalls++; }
    }

    public static class None { public void acceptBounty(Object source) {} }

    public static class Throws {
        public void acceptBounty(Object source, Float reputation, String faction) { throw new IllegalStateException("no fleet"); }
    }

    private static final int[] creditAsks = {0};
    private static final BountyAccept.Credits CREDITS = new BountyAccept.Credits() {
        public Float get() { creditAsks[0]++; return 12000f; }
    };

    public static void versionsFrom158HaveTheNewSignature() {
        for (String v : new String[]{"1.5.8", "1.5.8rc2", "1.5.9", "1.5.10", "1.6", "1.6.0", "1.6.1", " 1.6.1 ", "1.7.0", "2.0.0", "2", "1.6.1-beta"}) {
            T.yes(BountyAccept.newSignature(v), v + " has the new signature");
        }
        for (String v : new String[]{"1.5.6", "1.5.7", "1.5.7rc1", "1.5", "1.4.9", "1.0.0", "0.9.9", null, "", "x.y.z", "v1.6.1"}) {
            T.no(BountyAccept.newSignature(v), v + " doesn't (older, or unreadable)");
        }
    }

    public static void magicLib16UsesOnlyTheNewForm() {
        for (String v : new String[]{"1.5.8rc2", "1.6.0", "1.6.1", "1.7.0"}) {
            T.eq(BountyAccept.NEW, BountyAccept.form(New.class, Object.class, v), v + ": the new form");
            T.eq(BountyAccept.NEW, BountyAccept.form(Both.class, Object.class, v), v + ": the new form even with both");
            T.eq(BountyAccept.NONE, BountyAccept.form(Old.class, Object.class, v), v + ": never falls back to the old form");
        }
        Old o = new Old();
        String why = BountyAccept.accept(o, Object.class, "1.6.1", "x", CREDITS, 5f, "f");
        T.eq(0, o.calls, "the old form isn't called under 1.6.1");
        T.yes(why != null && why.contains("1.6.1") && why.contains("1.5.8 and later"), "says why: " + why);
    }

    public static void olderOrUnknownVersionsFindTheForm() {
        for (String v : new String[]{"1.5.6", null, "x"}) {
            T.eq(BountyAccept.OLD, BountyAccept.form(Old.class, Object.class, v), v + ": the old form when that's all there is");
            T.eq(BountyAccept.NEW, BountyAccept.form(New.class, Object.class, v), v + ": the new form when it's there");
            T.eq(BountyAccept.NEW, BountyAccept.form(Both.class, Object.class, v), v + ": the new form first");
        }
    }

    public static void newMagicLibGetsReputationAndFaction() {
        New b = new New();
        Object from = "station";
        creditAsks[0] = 0;
        T.eq(null, BountyAccept.accept(b, Object.class, "1.6.1", from, CREDITS, 5f, "hegemony"), "accepted");
        T.eq(1, b.calls, "called once");
        T.eq(from, b.source, "the source");
        T.eq(5f, b.reputation, "the reputation, not the credits");
        T.eq("hegemony", b.faction, "the paying faction");
        T.eq(0, creditAsks[0], "credits aren't worked out (MagicLib 1.5.8+ does that when creating the bounty)");
    }

    public static void oldMagicLibGetsCreditsToo() {
        Old b = new Old();
        creditAsks[0] = 0;
        T.eq(null, BountyAccept.accept(b, Object.class, "1.5.6", "fleet", CREDITS, 5f, "tritachyon"), "accepted");
        T.eq(1, b.calls, "called once");
        T.eq(12000f, b.credits, "the scaled credits");
        T.eq(5f, b.reputation, "the reputation");
        T.eq("tritachyon", b.faction, "the paying faction");
        T.eq(1, creditAsks[0], "credits asked once");
    }

    public static void nullsPassThrough() {
        New b = new New();
        T.eq(null, BountyAccept.accept(b, Object.class, null, "x", null, null, null), "accepted without reputation or faction");
        T.eq(null, b.reputation, "no reputation");
        Old o = new Old();
        T.eq(null, BountyAccept.accept(o, Object.class, null, "x", null, null, null), "old form without credits");
        T.eq(null, o.credits, "no credits");
    }

    public static void threeArgumentFormFirst() {
        Both b = new Both();
        T.eq(null, BountyAccept.accept(b, Object.class, "1.5.6", "x", CREDITS, 1f, "f"), "accepted");
        T.eq(1, b.calls, "the 3-argument form");
        T.eq(0, b.oldCalls, "not the 4-argument one");
    }

    public static void unknownFormSaysWhy() {
        String why = BountyAccept.accept(new None(), Object.class, "1.5.6", "x", CREDITS, 1f, "f");
        T.yes(why != null && why.contains("1.5.6 to 1.6.1"), "names the checked versions: " + why);
    }

    public static void magicLibsOwnErrorIsThrownAsItWas() {
        try {
            BountyAccept.accept(new Throws(), Object.class, "1.6.1", "x", CREDITS, 1f, "f");
            T.yes(false, "should throw");
        } catch (IllegalStateException e) {
            T.eq("no fleet", e.getMessage(), "MagicLib's exception, not a reflection wrapper");
        }
    }
}
