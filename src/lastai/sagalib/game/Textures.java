package lastai.sagalib.game;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.graphics.SpriteAPI;
import lastai.sagalib.SagaLog;

import java.util.HashSet;
import java.util.Set;

/**
 * The game only draws textures it has loaded. Faction portraits, icons in the item CSVs and
 * illustrations in settings.json are loaded by the game (at startup: all of them); a person's own
 * portrait set with setPortraitSprite is not, and shows blank (found in game, 2026-11-11). Load it
 * first.
 * <p>
 * SagaLib 1.3: a path that can't be loaded is remembered too, so callers that run every frame (a
 * quest's intel icon) log it once and don't try again.
 * <p>
 * SagaLib 1.5 (task #96): before loading, the game's texture map is checked (a sprite of an
 * unloaded path has texture id 0, read from the game's code): an image the game already has is
 * not loaded again. Each call leaves a note for the dev report ({@link #takeNote}): whether the
 * image was already loaded and by whom, or how long loading took (wall-clock on the game thread:
 * reading and decoding the file plus the upload). Images stay loaded for the session, as the
 * game's own do; unloading was built, measured and parked (docs/parked/unloading).
 */
public final class Textures {
    private static final Set<String> loaded = new HashSet<String>();
    private static final Set<String> failed = new HashSet<String>();
    /** Paths the game had loaded before SagaLib first asked for them. */
    private static final Set<String> games = new HashSet<String>();
    /** What the last ensure call did, for the dev report. */
    private static String note;

    private Textures() {}

    /** Load a texture once (no-op for paths already loaded). Returns false if it can't be read. */
    public static synchronized boolean ensure(String path) {
        if (path == null || path.isEmpty()) return true;
        if (failed.contains(path)) {
            note = "failed before";
            return false;
        }
        if (loaded.contains(path)) {
            note = "already loaded (" + (games.contains(path) ? "by the game" : "by SagaLib") + ", 0 ms)";
            return true;
        }
        if (isLoadedByGame(path)) {
            games.add(path);
            loaded.add(path);
            note = "already loaded (by the game, 0 ms)";
            return true;
        }
        long t0 = System.nanoTime();
        try {
            Global.getSettings().loadTexture(path);
            double ms = (System.nanoTime() - t0) / 1e6;
            loaded.add(path);
            note = "not loaded: loaded in " + Math.round(ms * 10.0) / 10.0 + " ms (" + size(path) + ")";
            return true;
        } catch (Throwable t) {
            failed.add(path);
            note = "failed to load";
            SagaLog.error("can't load image \"" + path + "\": " + t.getMessage());
            return false;
        }
    }

    /** True when the game's texture map has the path (a sprite of an unloaded path has texture id 0). */
    private static boolean isLoadedByGame(String path) {
        try {
            return Global.getSettings().getSprite(path).getTextureId() != 0;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Sets the note for an image the game owns (settings.json, which never goes through a load here). */
    public static synchronized void note(String n) { note = n; }

    /** What the last ensure call did (for the dev report); null if nothing. Clears it. */
    public static synchronized String takeNote() {
        String n = note;
        note = null;
        return n;
    }

    /** The texture's size and video memory, e.g. "2048 x 1024 texture, 8.0 MB" (the game rounds sides up to powers of two). */
    private static String size(String path) {
        try {
            SpriteAPI s = Global.getSettings().getSprite(path);
            if (s.getTextureId() == 0 || s.getTextureWidth() <= 0 || s.getTextureHeight() <= 0) return "size unknown";
            int w = Math.round(s.getWidth() / s.getTextureWidth()), h = Math.round(s.getHeight() / s.getTextureHeight());
            return w + " x " + h + " texture, " + Math.round(w * (float) h * 4f / (1024f * 1024f) * 10f) / 10f + " MB";
        } catch (Throwable t) {
            return "size unknown";
        }
    }
}
