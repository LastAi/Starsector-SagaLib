package lastai.sagalib.ui;

import com.fs.starfarer.api.Global;
import lastai.sagalib.SagaLog;

/**
 * Picks a text layer's renderer: the game's labels, or LazyLib's fonts when the layer asks for
 * {@code renderer: lazylib} and LazyLib is enabled (the bridge is loaded by class name, as SagaLib's
 * other bridges; without LazyLib, or a SagaLib built without the bridge, the game's labels draw it
 * and the log says so once).
 */
public final class Texts {
    private Texts() {}

    static final String LAZYLIB = "lw_lazylib";
    static final String BRIDGE = "lastai.sagalib.bridge.lazylib.LazyFontBridge";
    private static TextRenderer lazy;
    private static boolean tried;

    public static TextRenderer renderer(String wanted) {
        if (!"lazylib".equals(wanted)) return GameText.INSTANCE;
        if (!tried) {
            tried = true;
            try {
                if (!Global.getSettings().getModManager().isModEnabled(LAZYLIB)) {
                    SagaLog.warn("text layers: renderer lazylib asked for, but LazyLib isn't enabled: the game's labels draw them");
                } else {
                    Class<?> c = Global.getSettings().getScriptClassLoader().loadClass(BRIDGE);
                    lazy = (TextRenderer) c.newInstance();
                    SagaLog.info("text layers: LazyLib's fonts draw the layers that ask for them");
                }
            } catch (ClassNotFoundException e) {
                SagaLog.warn("text layers: LazyLib is enabled, but this SagaLib was built without its LazyLib bridge: the game's labels draw them");
            } catch (Throwable t) {
                SagaLog.error("text layers: the LazyLib bridge failed to load: the game's labels draw them", t);
            }
        }
        return lazy != null ? lazy : GameText.INSTANCE;
    }
}
