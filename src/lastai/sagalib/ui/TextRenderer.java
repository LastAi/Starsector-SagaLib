package lastai.sagalib.ui;

/**
 * Draws a text layer's text (SagaLib 1.5 dynamic visuals): the game's own labels ({@link GameText}),
 * or LazyLib's fonts through its bridge (src-optional/lazylib, loaded only when LazyLib is enabled).
 * The visual's drawing code moves, rotates and scales around the call with OpenGL and clips with a
 * scissor box; a renderer only draws the text at a place.
 */
public interface TextRenderer {
    /**
     * A text in font file {@code fontPath} drawn at {@code size} pixels (the game's labels can only
     * draw a font file at its own size: they get that size and are scaled around the call). Null when
     * the font can't be loaded.
     */
    Handle make(String fontPath, float size);

    /** True when this renderer draws any size itself (no scaling around it needed). */
    boolean scales();

    /** A name for the log ("game", "lazylib"). */
    String name();

    interface Handle {
        /** Sets the text; {@code wrap} &gt; 0 wraps it at that width (its own pixels), else one line per \n. {@code align}: left, center, right. */
        void set(String text, float wrap, String align);

        float width();

        float height();

        /** Draws it with its top-left corner at x, top (UI pixels, y up), in {@code rgba} (0..1). */
        void draw(float x, float top, float[] rgba);
    }
}
