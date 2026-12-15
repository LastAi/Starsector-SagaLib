package lastai.sagalib.game;

import com.fs.starfarer.api.campaign.TextPanelAPI;

import java.util.List;

/** Reads a dialog's text back (TextPanelAPI can't): the paragraphs' plain texts, in order (see {@link UiLabels}). */
public final class TextBack {
    private TextBack() {}

    /** The text panel's paragraphs (plain text, colours and highlights not kept); null if they can't be read. */
    public static List<String> paragraphs(TextPanelAPI text) {
        return text == null ? null : UiLabels.texts(text);
    }
}
