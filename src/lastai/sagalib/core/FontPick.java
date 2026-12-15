package lastai.sagalib.core;

import java.util.Arrays;
import java.util.List;

/**
 * Fonts of text layers (SagaLib 1.5 dynamic visuals). A layer names its font by a key
 * ({@code insignia}, {@code orbitron}, {@code victor}, {@code arial}, {@code uni}, {@code ursula},
 * {@code futura}: the game's own .fnt files) with a {@code size} and {@code bold}, or by a path to a
 * .fnt file (a mod's own font; its size is the file's). The game's fonts come in fixed sizes: the
 * nearest file is used, scaled to the size asked for ({@link Pick#scale}; how sharp a scaled
 * bitmap font looks is a finding of docs/PRESENTATION.md). LazyLib's renderer scales any font.
 */
public final class FontPick {
    private FontPick() {}

    /** A font file and the scale to draw it at. */
    public static final class Pick {
        public final String path;
        public final float fileSize, scale;

        Pick(String path, float fileSize, float scale) {
            this.path = path;
            this.fileSize = fileSize;
            this.scale = scale;
        }
    }

    /** {key, bold?, size, file} of the game's fonts (graphics/fonts). */
    private static final Object[][] FILES = {
            {"insignia", false, 12, "insignia12"}, {"insignia", false, 15, "insignia15LTaa"}, {"insignia", false, 16, "insignia16"},
            {"insignia", false, 17, "insignia17LTaa"}, {"insignia", false, 21, "insignia21LTaa"}, {"insignia", false, 25, "insignia25LTaa"},
            {"insignia", false, 42, "insignia42LTaa"}, {"insignia", true, 12, "insignia12bold"},
            {"orbitron", false, 10, "orbitron10"}, {"orbitron", false, 12, "orbitron12"}, {"orbitron", false, 16, "orbitron16"},
            {"orbitron", false, 20, "orbitron20aa"}, {"orbitron", false, 24, "orbitron24aa"}, {"orbitron", true, 12, "orbitron12bold"},
            {"orbitron", true, 20, "orbitron20aabold"}, {"orbitron", true, 24, "orbitron24aabold"},
            {"victor", false, 10, "victor10"}, {"victor", false, 12, "victor12"}, {"victor", false, 14, "victor14"},
            {"victor", false, 16, "victor16"}, {"victor", false, 21, "victor21"},
            {"arial", false, 10, "arial10"}, {"arial", false, 12, "arial12"}, {"arial", false, 13, "arial13"}, {"arial", false, 14, "arial14"},
            {"arial", false, 16, "arial16"}, {"arial", false, 24, "arial24"}, {"arial", true, 10, "arial10bold"}, {"arial", true, 12, "arial12bold"},
            {"arial", true, 16, "arial16bold"}, {"arial", true, 20, "arial20bold"},
            {"uni", false, 12, "uni12"}, {"uni", false, 16, "uni16"}, {"uni", true, 12, "uni12bold"}, {"uni", true, 14, "uni14bold"}, {"uni", true, 16, "uni16bold"},
            {"ursula", false, 12, "ursula12"}, {"ursula", false, 14, "ursula14"}, {"ursula", false, 16, "ursula16"},
            {"futura", false, 12, "futura12"}, {"futura", false, 16, "futura16"},
    };

    public static final List<String> KEYS = Arrays.asList("insignia", "orbitron", "victor", "arial", "uni", "ursula", "futura");

    /** True for a font named by a path (a mod's own .fnt). */
    public static boolean isPath(String font) { return font != null && font.indexOf('/') >= 0; }

    /**
     * The game's font file nearest to {@code size} (the bold ones when {@code bold} and the key has
     * any), and the scale from it to {@code size}. Null for an unknown key.
     */
    public static Pick pick(String key, float size, boolean bold) {
        Object[] best = null;
        boolean anyBold = false;
        for (Object[] f : FILES) if (f[0].equals(key) && (Boolean) f[1]) anyBold = true;
        boolean wantBold = bold && anyBold;
        for (Object[] f : FILES) {
            if (!f[0].equals(key) || (Boolean) f[1] != wantBold) continue;
            if (best == null || Math.abs((Integer) f[2] - size) < Math.abs((Integer) best[2] - size)
                    || (Math.abs((Integer) f[2] - size) == Math.abs((Integer) best[2] - size) && (Integer) f[2] > (Integer) best[2])) best = f;
        }
        if (best == null) return null;
        int fs = (Integer) best[2];
        return new Pick("graphics/fonts/" + best[3] + ".fnt", fs, size > 0 ? size / fs : 1f);
    }

    /** A path font: drawn at {@code size} over its file's own {@code fileSize} (0: its own size). */
    public static Pick path(String path, float fileSize, float size) {
        float fs = fileSize > 0 ? fileSize : (size > 0 ? size : 16);
        return new Pick(path, fs, size > 0 ? size / fs : 1f);
    }

    /** The sizes the game has for a key (for the editor and the loader's notes). */
    public static int[] sizes(String key, boolean bold) {
        int n = 0;
        for (Object[] f : FILES) if (f[0].equals(key) && (Boolean) f[1] == bold) n++;
        int[] out = new int[n];
        int i = 0;
        for (Object[] f : FILES) if (f[0].equals(key) && (Boolean) f[1] == bold) out[i++] = (Integer) f[2];
        return out;
    }
}
