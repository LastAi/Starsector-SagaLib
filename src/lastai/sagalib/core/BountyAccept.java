package lastai.sagalib.core;

import lastai.sagalib.SagaLog;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * SagaLib 1.5.0, task #88: calls MagicLib's ActiveBounty.acceptBounty in whichever form the installed
 * MagicLib has, so one SagaLib jar works with old and new MagicLib (checked with javap against 1.5.6,
 * 1.5.8rc2, 1.6.0 and 1.6.1, and in game with 1.6.1):
 * <ul>
 * <li>1.5.8 and later: {@code acceptBounty(SectorEntityToken source, Float rewardReputation, String rewardFaction)};
 *     the credit reward is worked out when the bounty is created.</li>
 * <li>1.5.6 and earlier: {@code acceptBounty(SectorEntityToken source, Float rewardCredits, Float rewardReputation, String rewardFaction)}.</li>
 * </ul>
 * A MagicLib whose version is 1.5.8 or later ({@link #newSignature}) gets the new form only: SagaLib
 * never falls back to the old one there. With an older or unknown version the new form is tried
 * first, then the old one. Method handles (java.lang.invoke), not java.lang.reflect: the game's class
 * loader refuses mod classes that use java.lang.reflect.Method (SandboxTests). The source's type is
 * passed in, so nothing here names a MagicLib or game class and the tests can run it against stand-ins.
 */
public final class BountyAccept {
    private BountyAccept() {}

    /** The first MagicLib with the 3-argument acceptBounty. */
    static final int[] NEW_SIGNATURE_FROM = {1, 5, 8};

    /** acceptBounty's forms: the number of arguments, or NONE. */
    public static final int NEW = 3, OLD = 4, NONE = 0;

    /** Credits for the old form only (MagicLib 1.5.6 takes them when accepting). */
    public interface Credits { Float get(); }

    /**
     * MagicLib's mod_info version ("1.6.1", "1.5.8rc2", "1.5.6") is 1.5.8 or later, so its acceptBounty
     * has the new signature. false for older versions and for null or unreadable ones.
     */
    public static boolean newSignature(String magicLibVersion) {
        if (magicLibVersion == null) return false;
        String[] parts = magicLibVersion.trim().split("\\.");
        if (parts.length == 0) return false;
        for (int i = 0; i < NEW_SIGNATURE_FROM.length; i++) {
            int n = i < parts.length ? leadingNumber(parts[i]) : 0;
            if (n < 0) return false;
            if (n != NEW_SIGNATURE_FROM[i]) return n > NEW_SIGNATURE_FROM[i];
        }
        return true;
    }

    /** The digits a version part starts with ("8rc2" = 8); -1 if it starts with none. */
    private static int leadingNumber(String part) {
        int i = 0;
        while (i < part.length() && Character.isDigit(part.charAt(i))) i++;
        if (i == 0 || i > 9) return -1;
        return Integer.parseInt(part.substring(0, i));
    }

    private static MethodHandle find(Class<?> owner, MethodType type) {
        try {
            return MethodHandles.publicLookup().findVirtual(owner, "acceptBounty", type);
        } catch (NoSuchMethodException e) {
            return null;
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private static MethodHandle newForm(Class<?> owner, Class<?> sourceType) {
        return find(owner, MethodType.methodType(void.class, sourceType, Float.class, String.class));
    }

    private static MethodHandle oldForm(Class<?> owner, Class<?> sourceType) {
        return find(owner, MethodType.methodType(void.class, sourceType, Float.class, Float.class, String.class));
    }

    /** Which form SagaLib calls for this bounty class and MagicLib version: NEW, OLD or NONE. */
    public static int form(Class<?> bountyClass, Class<?> sourceType, String magicLibVersion) {
        if (newForm(bountyClass, sourceType) != null) return NEW;
        if (newSignature(magicLibVersion)) return NONE; // 1.5.8+: never the old form
        return oldForm(bountyClass, sourceType) != null ? OLD : NONE;
    }

    /**
     * Accepts {@code bounty} (an ActiveBounty); {@code sourceType} is acceptBounty's first parameter type
     * (SectorEntityToken), {@code magicLibVersion} the installed MagicLib's version (null if unknown).
     * null = done, else why not. What acceptBounty itself throws is thrown again as it was.
     */
    public static String accept(Object bounty, Class<?> sourceType, String magicLibVersion, Object source, Credits credits, Float reputation, String faction) {
        Class<?> owner = bounty.getClass();
        int f = form(owner, sourceType, magicLibVersion);
        String v = magicLibVersion == null ? "an unknown version" : magicLibVersion;
        if (f == NONE) {
            return newSignature(magicLibVersion)
                    ? "MagicLib " + v + " should have acceptBounty(source, reputation, faction) (MagicLib 1.5.8 and later) but hasn't; SagaLib was checked against 1.5.6 to 1.6.1"
                    : "MagicLib " + v + " has no acceptBounty SagaLib knows (checked against MagicLib 1.5.6 to 1.6.1)";
        }
        SagaLog.infoOnce("bounty-accept-form", "MagicLib " + v + ": bounties are accepted with its "
                + (f == NEW ? "new acceptBounty(source, reputation, faction) (MagicLib 1.5.8 and later)" : "old acceptBounty(source, credits, reputation, faction) (MagicLib 1.5.6 and earlier)"));
        try {
            if (f == NEW) newForm(owner, sourceType).invoke(bounty, source, reputation, faction);
            else oldForm(owner, sourceType).invoke(bounty, source, credits == null ? null : credits.get(), reputation, faction);
        } catch (RuntimeException e) {
            throw e;
        } catch (Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
        return null;
    }
}
