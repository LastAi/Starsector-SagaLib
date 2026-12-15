package lastai.sagalib.ui;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.LabelAPI;
import lastai.sagalib.SagaLog;

import java.awt.Color;

/**
 * Text layers drawn with the game's own labels (SettingsAPI.createLabel): no other mod needed. A
 * label draws its font file at the file's own size; other sizes are scaled around the call (how that
 * looks is in docs/PRESENTATION.md). Wrapping and alignment are the label's own.
 */
public final class GameText implements TextRenderer {
    public static final GameText INSTANCE = new GameText();

    private GameText() {}

    @Override
    public Handle make(String fontPath, float size) {
        try {
            LabelAPI l = Global.getSettings().createLabel("", fontPath);
            return l == null ? null : new H(l);
        } catch (Throwable t) {
            SagaLog.errorOnce("text-font:" + fontPath, "text layer: the game couldn't make a label in font " + fontPath, t);
            return null;
        }
    }

    @Override
    public boolean scales() { return false; }

    @Override
    public String name() { return "game"; }

    private static final class H implements Handle {
        private final LabelAPI label;
        private float w, h;

        H(LabelAPI label) { this.label = label; }

        @Override
        public void set(String text, float wrap, String align) {
            String t = text == null ? "" : text;
            // the game's label throws on an empty text (a null font run inside setText): draw nothing instead
            if (t.trim().isEmpty()) {
                w = 0;
                h = 0;
                return;
            }
            label.setText(t);
            label.setAlignment("left".equals(align) ? Alignment.LMID : "right".equals(align) ? Alignment.RMID : Alignment.MID);
            if (wrap > 0) {
                label.autoSizeToWidth(wrap);
                w = wrap;
                h = label.getPosition().getHeight();
            } else {
                float lw = 0;
                for (String line : t.split("\n", -1)) lw = Math.max(lw, label.computeTextWidth(line));
                w = (float) Math.ceil(lw) + 1;
                h = label.computeTextHeight(t);
                label.getPosition().setSize(w, h);
            }
        }

        @Override
        public float width() { return w; }

        @Override
        public float height() { return h; }

        @Override
        public void draw(float x, float top, float[] rgba) {
            label.setColor(new Color(clamp(rgba[0]), clamp(rgba[1]), clamp(rgba[2]), clamp(rgba[3])));
            label.getPosition().setLocation(x, top - h);
            label.render(1f);
        }

        private static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    }
}
