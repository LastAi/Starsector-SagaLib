package lastai.sagalib.bridge.lazylib;

import lastai.sagalib.SagaLog;
import lastai.sagalib.ui.TextRenderer;
import org.lazywizard.lazylib.ui.LazyFont;

import java.awt.Color;

/**
 * SagaLib's LazyLib bridge (SagaLib 1.5 dynamic visuals): text layers with {@code renderer: lazylib}
 * drawn with LazyLib's LazyFont, which scales a font to any size. Compiled against LazyLib's jar by
 * build.sh and loaded by name only when LazyLib is enabled (ui/Texts). Checked against LazyLib 3.0.0.
 */
public class LazyFontBridge implements TextRenderer {
    @Override
    public Handle make(String fontPath, float size) {
        try {
            LazyFont f = LazyFont.loadFont(fontPath);
            return new H(f.createText("", Color.WHITE, size));
        } catch (Throwable t) {
            SagaLog.errorOnce("lazyfont:" + fontPath, "text layer: LazyLib couldn't load font " + fontPath, t);
            return null;
        }
    }

    @Override
    public boolean scales() { return true; }

    @Override
    public String name() { return "lazylib"; }

    private static final class H implements Handle {
        private final LazyFont.DrawableString s;

        H(LazyFont.DrawableString s) {
            this.s = s;
            s.setAnchor(LazyFont.TextAnchor.TOP_LEFT);
        }

        @Override
        public void set(String text, float wrap, String align) {
            s.setMaxWidth(wrap > 0 ? wrap : 100000f);
            s.setAlignment("left".equals(align) ? LazyFont.TextAlignment.LEFT : "right".equals(align) ? LazyFont.TextAlignment.RIGHT : LazyFont.TextAlignment.CENTER);
            s.setText(text == null ? "" : text);
        }

        @Override
        public float width() { return s.getWidth(); }

        @Override
        public float height() { return s.getHeight(); }

        @Override
        public void draw(float x, float top, float[] rgba) {
            s.setBaseColor(new Color(c(rgba[0]), c(rgba[1]), c(rgba[2]), c(rgba[3])));
            s.draw(x, top);
        }

        private static float c(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    }
}
