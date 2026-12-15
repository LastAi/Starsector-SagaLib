package lastai.sagalib.ui;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CustomUIPanelPlugin;
import com.fs.starfarer.api.campaign.InteractionDialogAPI;
import com.fs.starfarer.api.campaign.OptionPanelAPI;
import com.fs.starfarer.api.campaign.rules.MemoryAPI;
import com.fs.starfarer.api.input.InputEventAPI;
import com.fs.starfarer.api.ui.Alignment;
import com.fs.starfarer.api.ui.CustomPanelAPI;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.ui.UIComponentAPI;
import com.fs.starfarer.api.util.Misc;
import lastai.sagalib.SagaLog;
import lastai.sagalib.core.TextWrap;
import lastai.sagalib.game.GameMemory;
import lastai.sagalib.game.Saga;
import lastai.sagalib.model.VisualsDef;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * A card set (SagaLib 1.5): the dialog's options shown as clickable cards (a picture, a title and
 * a line of text) or as an icon bar (small pictures in a row; the hovered one's title and text show
 * under the bar). A click goes through the dialog's own plugin (InteractionDialogPlugin.optionSelected),
 * the same path a click on the option takes, so $option is set and DialogOptionSelected fires as usual.
 * <p>
 * By default the options stay in the option list (keyboard, number keys, other mods, ReadAloud keep
 * working) and a card is only another way to pick one. With {@code replace} the cards' options leave
 * the list (the cards stand in for them; the list keeps the rest: Back, Leave, other mods' options);
 * the cards then live until the option list changes (the next step). Card games (2026-11-30):
 * cards dealt in one by one, lift on hover, a detail line, locked cards (a memory key), a hover that
 * swaps a layer of the scene, and face-down cards from a shuffled deck that turn over when picked
 * (the outcome goes to memory: &lt;key&gt;_value, _title, _result win/lose/tie).
 * <p>
 * Cards are laid out once their options are in the list (after every rule of the step added its
 * options). Don't make cards for options with a story-point confirmation (a card would skip it): the
 * game's optionHasConfirmDelegate can't tell them apart (it answers true for every option).
 */
public final class CardsPanel implements CustomUIPanelPlugin {
    private static final float GAP = 8f, LABEL_H = 22f, DEAL_IN = 0.25f, LIFT = 6f, FLIP = 0.35f;

    private final VisualsDef.CardSet set;
    private final InteractionDialogAPI dialog;
    private final Map<String, MemoryAPI> memoryMap;
    private final boolean icons;
    private CustomPanelAPI panel;
    private PositionAPI pos;
    private boolean built;
    private final List<Shown> shown = new ArrayList<Shown>();
    private float mouseX = -1, mouseY = -1;
    private Shown pressed, labelFor, hovered;
    private LabelAPI label;
    private TooltipMakerAPI labelPanel;
    private float time;
    /** Replace mode: the option list as it was after the cards' options left it; when it changes, the cards are gone. */
    private List<?> listAfter;
    private boolean gone;
    /** A reveal in progress: the picked card and when it was picked. */
    private Shown picked;
    private float pickedAt = -1;
    private boolean othersTurned, fired;

    private static final class Shown {
        VisualsDef.Card card;
        VisualState picture, back;
        VisualsDef.DeckCard dealt;
        TooltipMakerAPI text;
        LabelAPI title;
        float x, y, w, h; // relative to the panel's bottom-left
        int index;
        float lift, textOff;
        float flipAt = -1; // time the turn-over started
        boolean locked, named;
    }

    public CardsPanel(VisualsDef.CardSet set, InteractionDialogAPI dialog, Map<String, MemoryAPI> memoryMap) {
        this.set = set;
        this.dialog = dialog;
        this.memoryMap = memoryMap;
        this.icons = "icons".equals(set.style);
    }

    /** The panel this plugin draws (from showCustomPanel or createCustom); needed for the cards' text. */
    public void attach(CustomPanelAPI panel) { this.panel = panel; }

    /** What the dialog's option panel holds, for the log: which panel, how many options, and which of the set's options it has. */
    public static String describe(InteractionDialogAPI dialog, VisualsDef.CardSet set) {
        OptionPanelAPI o = dialog.getOptionPanel();
        if (o == null) return "the dialog has no option panel";
        StringBuilder b = new StringBuilder("option panel ").append(o.getClass().getName()).append('@')
                .append(Integer.toHexString(System.identityHashCode(o))).append(" has options: ").append(o.hasOptions())
                .append(", ").append(o.getSavedOptionList() == null ? "?" : String.valueOf(o.getSavedOptionList().size())).append(" listed; set options:");
        for (VisualsDef.Card c : set.cards) b.append(' ').append(c.option).append(o.hasOption(c.option) ? "=yes" : "=no");
        return b.toString();
    }

    /** Seconds spent waiting for the options: right after a pick the new options may not be in the list yet (in game 2026-11-29). */
    private float waited;
    private static final float WAIT = 2f;

    /** A card stage: an opaque backdrop over the whole panel (it covers the text), the cards in an area this size at its top, centred. */
    private boolean backdrop;
    private float areaW, areaH;

    public void backdrop(float cardsW, float cardsH) {
        backdrop = true;
        areaW = cardsW;
        areaH = cardsH;
    }

    /** Replace mode, called by SF_Cards right away (the rule's options are in the list by then): the cards' options leave the list now, so it doesn't flash the full list for a frame. */
    private List<VisualsDef.Card> claimed;

    public void claimOptions() {
        if (!set.replace) return;
        OptionPanelAPI options = dialog.getOptionPanel();
        List<VisualsDef.Card> cards = new ArrayList<VisualsDef.Card>();
        for (VisualsDef.Card c : set.cards) if (options.hasOption(c.option)) cards.add(c);
        if (cards.isEmpty()) return; // not there yet: build() waits for them as usual
        for (VisualsDef.Card c : cards) options.removeOption(c.option);
        listAfter = options.getSavedOptionList();
        claimed = cards;
    }

    private void build(float amount) {
        OptionPanelAPI options = dialog.getOptionPanel();
        List<VisualsDef.Card> cards = new ArrayList<VisualsDef.Card>();
        if (claimed != null) cards.addAll(claimed);
        else for (VisualsDef.Card c : set.cards) {
            if (!options.hasOption(c.option)) continue;
            // not optionHasConfirmDelegate: in 0.98a it is a copy of hasOption (true for every option
            // there), so it dropped every card (in game 2026-11-29). Story-point options can't be told
            // apart through the API, so they are the author's (Saga Forge's) to leave out.
            cards.add(c);
        }
        if (cards.isEmpty()) {
            waited += amount;
            if (waited < WAIT) return; // try again next frame
            built = true;
            SagaLog.info("SF_Cards " + set.id + ": none of its options is in the dialog (waited " + WAIT + " s); " + describe(dialog, set));
            return;
        }
        built = true;
        if (waited > 0 && Global.getSettings().isDevMode()) SagaLog.info("SF_Cards " + set.id + " (dev): the options appeared after " + Math.round(waited * 1000f) + " ms");
        if (set.replace && claimed == null) {
            for (VisualsDef.Card c : cards) options.removeOption(c.option);
            listAfter = options.getSavedOptionList();
        }
        float pw = pos != null ? pos.getWidth() : set.width, ph = pos != null ? pos.getHeight() : set.height;
        float w = areaW > 0 ? Math.min(areaW, pw) : pw, h = areaH > 0 ? Math.min(areaH, ph) : ph;
        if (icons) buildIcons(cards, w, h);
        else buildCards(cards, w, h);
        // a stage's cards sit at the top of the backdrop, centred
        float ox = (pw - w) / 2f, oy = ph - h;
        if (ox != 0f || oy != 0f) {
            for (Shown s : shown) {
                s.x += ox;
                s.y += oy;
                if (s.text != null) s.text.getPosition().inBL(s.x + 4f, s.y + 4f);
            }
            if (labelPanel != null) labelPanel.getPosition().inBL(ox, oy);
        }
        if (set.reveal != null) deal();
        GameMemory mem = new GameMemory(memoryMap);
        for (Shown s : shown) s.locked = s.card.requires != null && !truthy(mem.get(s.card.requires));
    }

    private static boolean truthy(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof Number) return ((Number) v).floatValue() != 0f;
        return !v.toString().isEmpty() && !"false".equals(v.toString());
    }

    /** Shuffles the deck and gives every face-down card its face. */
    private void deal() {
        List<VisualsDef.DeckCard> deck = new ArrayList<VisualsDef.DeckCard>(set.reveal.deck);
        Collections.shuffle(deck);
        int next = 0;
        for (Shown s : shown) {
            if (!s.card.faceDown || next >= deck.size()) continue;
            s.dealt = deck.get(next++);
            s.picture = pictureOf(s.dealt.image, s.card.option);
            s.back = pictureOf(set.reveal.back, s.card.option + "_back");
        }
    }

    private void buildCards(List<VisualsDef.Card> cards, float w, float h) {
        int n = cards.size();
        float bottom = set.detailLine ? LABEL_H : 0f;
        float cw = set.cardWidth > 0 ? set.cardWidth : (w - GAP * (n - 1)) / n;
        float x0 = set.cardWidth > 0 ? Math.max(0f, (w - (n * cw + (n - 1) * GAP)) / 2f) : 0f;
        for (int i = 0; i < n; i++) {
            Shown s = new Shown();
            s.card = cards.get(i);
            s.index = i;
            s.x = x0 + i * (cw + GAP);
            s.y = bottom;
            s.w = cw;
            s.h = h - bottom;
            s.picture = s.card.faceDown ? null : pictureOf(s.card);
            if (panel != null && set.textHeight > 0) titleBox(s, fill(s.card.title), 0f);
            shown.add(s);
        }
        if (panel != null && set.detailLine) {
            TooltipMakerAPI t = panel.createUIElement(w, LABEL_H, false);
            label = t.addPara(" ", Misc.getGrayColor(), 0f);
            // one line: the block's alignment is the line's (Saga Forge #99: left, center or right)
            label.setAlignment("left".equals(set.detailAlign) ? Alignment.LMID : "right".equals(set.detailAlign) ? Alignment.RMID : Alignment.MID);
            panel.addUIElement(t).inBL(0f, 0f);
            labelPanel = t;
        }
    }

    private void buildIcons(List<VisualsDef.Card> cards, float w, float h) {
        float size = Math.min(set.size, Math.max(16f, h - LABEL_H));
        for (int i = 0; i < cards.size(); i++) {
            float x = i * (size + GAP);
            if (x + size > w) {
                SagaLog.warn("SF_Cards " + set.id + ": the icon bar is " + w + " wide; " + (cards.size() - i) + " icon(s) don't fit");
                break;
            }
            Shown s = new Shown();
            s.card = cards.get(i);
            s.index = i;
            s.x = x;
            s.y = h - size;
            s.w = size;
            s.h = size;
            s.picture = pictureOf(s.card);
            shown.add(s);
        }
        if (panel != null) {
            TooltipMakerAPI t = panel.createUIElement(w, LABEL_H, false);
            label = t.addPara(" ", Misc.getGrayColor(), 0f);
            panel.addUIElement(t).inBL(0f, 0f);
            labelPanel = t;
        }
    }

    /**
     * The card's title (and its text line) in the room under the card, lifted by off. Laid out here, one
     * label a line (Saga Forge #99, in game 2026-12-04: a paragraph label aligns only as a whole block,
     * its lines all starting at the block's left edge, and wraps a few px inside the tooltip's sides):
     * wrapped with the font's own measure to the card less titlePad on each side, each line left, center
     * or right (titleAlign), the lines from the room's top, so a row's titles all start on one line (run 3:
     * middle and bottom were dropped; a title too long runs down past the card).
     */
    private void titleBox(Shown s, String title, float off) {
        float w = s.w - 8f, room = set.textHeight;
        float pad = Math.max(0f, Math.min(set.titlePad, w / 4f)), inner = Math.max(8f, w - 2f * pad);
        TooltipMakerAPI t = panel.createUIElement(w, room, false);
        List<LabelAPI> labels = new ArrayList<LabelAPI>();
        List<float[]> boxes = new ArrayList<float[]>(); // x width, y from the block's top
        float y;
        try {
            t.setParaFontOrbitron();
            y = addLines(t, title, Misc.getHighlightColor(), inner, 0f, labels, boxes);
            t.setParaFontDefault();
            if (s.card.text != null && !s.card.text.isEmpty())
                y = addLines(t, fill(s.card.text), Misc.getTextColor(), inner, y + 2f, labels, boxes);
        } catch (RuntimeException e) {
            // a game version whose labels can't be placed one by one: the paragraph as before
            if (!warnedLines) { warnedLines = true; SagaLog.warn("SF_Cards " + set.id + ": card titles laid out as one paragraph (" + e + ")"); }
            t = panel.createUIElement(w, room, false);
            t.setParaFontOrbitron();
            s.title = t.addPara(title, Misc.getHighlightColor(), 0f);
            s.title.setAlignment(Alignment.MID);
            panel.addUIElement(t).inBL(s.x + 4f, s.y + 4f + off);
            s.text = t;
            s.textOff = off;
            return;
        }
        for (int i = 0; i < labels.size(); i++) {
            float[] b = boxes.get(i);
            labels.get(i).getPosition().inTL(pad + TextWrap.lineX(set.titleAlign, b[0], inner), b[1]);
        }
        s.title = labels.isEmpty() ? null : labels.get(0);
        panel.addUIElement(t).inBL(s.x + 4f, s.y + 4f + off);
        s.text = t;
        s.textOff = off;
    }

    private static boolean warnedLines;

    /** Adds a text's lines (wrapped to width) as labels of the tooltip's current paragraph font, from y down; returns the y under them. */
    private static float addLines(TooltipMakerAPI t, String text, Color color, float width, float y, List<LabelAPI> labels, List<float[]> boxes) {
        final LabelAPI probe = t.createLabel(" ", color);
        TextWrap.Measure m = new TextWrap.Measure() {
            public float width(String s) { return probe.computeTextWidth(s); }
        };
        for (String line : TextWrap.wrap(text, width, m)) {
            float lw = probe.computeTextWidth(line), lh = probe.computeTextHeight(line.isEmpty() ? " " : line);
            // wide enough that the label never wraps the line again
            LabelAPI l = t.createLabel(line, color, lw + 100f);
            l.getPosition().setSize(lw + 2f, lh);
            t.addCustomDoNotSetPosition((UIComponentAPI) l);
            labels.add(l);
            boxes.add(new float[]{lw, y});
            y += lh;
        }
        return y;
    }

    /** The card's picture: a named visual, or an image reference with the set's corner radius. */
    private VisualState pictureOf(VisualsDef.Card c) {
        if (c.image == null || c.image.isEmpty()) return null;
        return pictureOf(c.image, c.option);
    }

    private VisualState pictureOf(String image, String name) {
        VisualsDef.Visual named = Saga.content() == null ? null : Saga.content().visuals.get(image);
        if (named == null) {
            named = new VisualsDef.Visual();
            named.id = set.id + "_" + name;
            named.images.add(image);
            named.radius = set.radius;
            named.fit = icons ? "contain" : set.fit;
        }
        return new VisualState(named);
    }

    private String fill(String text) {
        if (text == null) return "";
        try {
            return Global.getSector().getRules().performTokenReplacement(null, text, dialog.getInteractionTarget(), memoryMap);
        } catch (Throwable t) {
            return text;
        }
    }

    private boolean live(Shown s) {
        if (!set.replace) return dialog.getOptionPanel().hasOption(s.card.option);
        return !gone;
    }

    /** Replace mode: the cards are gone once the option list is no longer the one they left (the next step's options came). */
    private void checkGone() {
        if (!set.replace || gone || listAfter == null) return;
        List<?> now = dialog.getOptionPanel().getSavedOptionList();
        boolean same = now != null && now.size() == listAfter.size();
        if (same) {
            Map<Object, Boolean> had = new IdentityHashMap<Object, Boolean>();
            for (Object o : listAfter) had.put(o, Boolean.TRUE);
            for (Object o : now) if (!had.containsKey(o)) same = false;
        }
        if (!same) gone = true;
    }

    /** How far card {@code s} has been dealt in, 0..1. */
    private float dealt(Shown s) {
        if (set.deal <= 0) return 1f;
        return clamp((time - s.index * set.deal) / DEAL_IN);
    }

    private static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    private Shown at(float mx, float my) {
        if (pos == null) return null;
        for (Shown s : shown) {
            float x = pos.getX() + s.x, y = pos.getY() + s.y;
            if (mx >= x && mx <= x + s.w && my >= y && my <= y + s.h && live(s) && dealt(s) >= 1f) return s;
        }
        return null;
    }

    @Override
    public void positionChanged(PositionAPI position) { pos = position; }

    @Override
    public void renderBelow(float alphaMult) {
        if (pos == null) return;
        Shown hover = hovered;
        Color base = Misc.getBasePlayerColor(), dark = Misc.getDarkPlayerColor();
        float r = icons ? set.radius : 6f;
        // a stage covers the text under it until the next step (the cards are gone then, so is this)
        if (backdrop && !gone) VisualDraw.fill(pos.getX(), pos.getY(), pos.getWidth(), pos.getHeight(), 0f, new Color(6, 10, 14, 255), alphaMult);
        for (Shown s : shown) {
            boolean on = live(s);
            float a = dealt(s) * fade(s);
            if (s.text != null) s.text.setOpacity(on ? a : 0f);
            if (!on || a <= 0f) continue;
            float x = pos.getX() + s.x, y = pos.getY() + s.y + offsetY(s);
            VisualDraw.fill(x, y, s.w, s.h, r, new Color(0, 0, 0, 170), alphaMult * a);
            boolean hot = s == hover && !s.locked;
            VisualDraw.outline(x, y, s.w, s.h, r, hot ? 2f : 1f, hot ? base : dark, alphaMult * a);
        }
        if (label != null && hover != labelFor) {
            labelFor = hover;
            showLabel(hover);
        }
    }

    private void showLabel(Shown hover) {
        if (hover == null) {
            label.setText(" ");
            return;
        }
        String title = fill(hover.card.title), text = fill(icons ? hover.card.text : hover.card.detail);
        if (hover.locked) {
            String why = fill(hover.card.locked);
            label.setText(why.isEmpty() ? title + ": locked" : title + ": " + why);
            label.setHighlight(title);
            label.setHighlightColor(Misc.getNegativeHighlightColor());
            return;
        }
        if (hover.card.faceDown && hover.flipAt >= 0 && hover.dealt != null) title = hover.dealt.title;
        label.setText(text.isEmpty() ? title : title + ": " + text);
        if (!title.isEmpty()) {
            label.setHighlight(title);
            label.setHighlightColor(Misc.getHighlightColor());
        }
    }

    /** Dealt in from below, and the hovered card lifted. */
    private float offsetY(Shown s) { return -(1f - dealt(s)) * 24f + s.lift * LIFT; }

    /** After a reveal the cards not picked dim. */
    private float fade(Shown s) {
        if (picked == null || s == picked || !othersTurned) return s.locked ? 0.45f : 1f;
        return 0.55f;
    }

    @Override
    public void render(float alphaMult) {
        if (pos == null) return;
        for (Shown s : shown) {
            if (!live(s)) continue;
            float a = dealt(s) * fade(s);
            if (a <= 0f) continue;
            float pad = icons ? 3f : 4f;
            float textH = icons ? 0f : set.textHeight;
            float x = pos.getX() + s.x + pad, y = pos.getY() + s.y + offsetY(s) + (icons ? pad : textH + pad);
            float pw = s.w - 2 * pad, ph = s.h - (icons ? 2 * pad : textH + 2 * pad);
            VisualState pic = s.picture;
            float k = 1f;
            if (s.card.faceDown) {
                // face down until turned; the turn squeezes the card to nothing and opens it on its face
                float p = s.flipAt < 0 ? 0f : clamp((time - s.flipAt) / FLIP);
                pic = p < 0.5f ? s.back : s.picture;
                k = Math.abs((float) Math.cos(Math.PI * p));
            }
            if (pic == null) continue;
            float hot = s == hovered && !s.locked ? 1f : 0.85f;
            VisualDraw.draw(pic, x + pw * (1f - k) / 2f, y, Math.max(1f, pw * k), ph, alphaMult * a * hot);
        }
    }

    @Override
    public void advance(float amount) {
        if (!built) {
            build(amount);
            if (!built) return;
        }
        time += amount;
        checkGone();
        for (Shown s : shown) {
            if (s.picture != null) s.picture.advance(amount);
            if (s.back != null) s.back.advance(amount);
            float target = s == hovered && !s.locked && picked == null ? 1f : 0f;
            s.lift += (target - s.lift) * Math.min(1f, amount * 12f);
            // the title is a UI element placed once: move it with its card (dealt in, lifted)
            // (run 14: "Face down" stayed put while the card lifted)
            float off = offsetY(s);
            if (s.text != null && Math.abs(off - s.textOff) > 0.05f) {
                s.textOff = off;
                s.text.getPosition().inBL(s.x + 4f, s.y + 4f + off);
            }
            // a turned card shows its name from the moment its face comes up
            if (s.dealt != null && s.flipAt >= 0 && !s.named && time - s.flipAt >= FLIP / 2f && s.title != null) {
                s.named = true;
                // a new box, not setText: a label that gains a line grows its box upward under the
                // card picture (run 14: the revealed names lost their first line; the ace, laid
                // out with its two lines from the start, was fine)
                panel.removeComponent(s.text);
                titleBox(s, s.dealt.title, s.textOff);
                if (s == labelFor) labelFor = null; // refresh the detail line
            }
        }
        if (picked != null) advanceReveal();
    }

    private void advanceReveal() {
        if (set.reveal != null && set.reveal.showAll && !othersTurned && time - pickedAt > 0.5f) {
            othersTurned = true;
            for (Shown s : shown) if (s != picked && s.card.faceDown && s.flipAt < 0) s.flipAt = time;
            sound("ui_button_pressed");
        }
        float hold = set.reveal != null ? set.reveal.hold : 0f;
        if (!fired && time - pickedAt >= hold) {
            fired = true;
            if (set.reveal != null) say();
            choose(picked);
        }
    }

    @Override
    public void processInput(List<InputEventAPI> events) {
        for (InputEventAPI e : events) {
            if (e.isConsumed() || !e.isMouseEvent()) continue;
            mouseX = e.getX();
            mouseY = e.getY();
            Shown over = at(mouseX, mouseY);
            if (over != hovered) hover(over);
            if (e.isLMBDownEvent()) {
                pressed = over;
                if (pressed != null) e.consume();
            } else if (e.isLMBUpEvent() && pressed != null) {
                if (over == pressed) {
                    e.consume();
                    click(over);
                }
                pressed = null;
            }
        }
    }

    /** The hovered card changed: undo the old card's scene swap, do the new one's. */
    private void hover(Shown next) {
        if (hovered != null && hovered.card.hoverVisual != null && picked == null) swapScene(hovered.card, true);
        hovered = next;
        if (next != null && next.card.hoverVisual != null && picked == null) swapScene(next.card, false);
    }

    private void swapScene(VisualsDef.Card c, boolean undo) {
        String what = c.hoverTo;
        if (undo) what = "show".equals(c.hoverTo) ? "hide" : "hide".equals(c.hoverTo) ? "show" : "reset";
        for (VisualPanel p : VisualPanel.live(dialog, c.hoverVisual)) {
            String problem = p.state.swap(c.hoverLayer, what, 0.2f);
            if (problem != null && Global.getSettings().isDevMode()) SagaLog.info("SF_Cards " + set.id + " (dev): hover " + problem);
        }
    }

    private void click(Shown s) {
        if (picked != null) return; // a reveal is playing out
        if (s.locked) {
            sound("ui_button_disabled_pressed");
            if (label != null) showLabel(s);
            return;
        }
        if (set.reveal == null) {
            choose(s);
            return;
        }
        picked = s;
        pickedAt = time;
        if (s.card.faceDown) s.flipAt = time;
        sound("ui_button_pressed");
        if (hovered != null && hovered.card.hoverVisual != null) swapScene(hovered.card, true);
        score(s);
    }

    /** The outcome to memory: the picked card's value and name, and whether it beats the other face-down cards. */
    private void score(Shown s) {
        float mine = s.dealt != null ? s.dealt.value : Float.isNaN(s.card.value) ? 0f : s.card.value;
        String title = s.dealt != null ? s.dealt.title : fill(s.card.title);
        float best = Float.NEGATIVE_INFINITY;
        for (Shown o : shown) if (o != s && o.dealt != null) best = Math.max(best, o.dealt.value);
        String result = best == Float.NEGATIVE_INFINITY || mine > best ? "win" : mine == best ? "tie" : "lose";
        GameMemory mem = new GameMemory(memoryMap);
        String key = set.reveal.memory;
        mem.set(key + "_value", mine);
        mem.set(key + "_title", title);
        mem.set(key + "_result", result);
        if (Global.getSettings().isDevMode()) SagaLog.info("SF_Cards " + set.id + " (dev): picked " + title + " (" + mine + "), best of the others " + best + ": " + result);
    }

    /** The reveal's lines in the text (the text panel may be hidden on a card stage; the next step shows it). */
    private void say() {
        String mine = picked.dealt != null ? picked.dealt.title : fill(picked.card.title);
        List<String> others = new ArrayList<String>();
        for (Shown o : shown) if (o != picked && o.dealt != null) others.add(o.dealt.title);
        // the game's own formatting: %s is filled in and highlighted
        if (set.reveal.say != null && !set.reveal.say.isEmpty() && !mine.isEmpty())
            dialog.getTextPanel().addPara(set.reveal.say, Misc.getTextColor(), Misc.getHighlightColor(), mine);
        if (set.reveal.showAll && !others.isEmpty() && set.reveal.sayOthers != null && !set.reveal.sayOthers.isEmpty()) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < others.size(); i++) b.append(i == 0 ? "" : i == others.size() - 1 ? " and " : ", ").append(others.get(i));
            dialog.getTextPanel().addPara(set.reveal.sayOthers, Misc.getTextColor(), Misc.getHighlightColor(), b.toString());
        }
    }

    private void choose(Shown s) {
        if (picked == null) sound("ui_button_pressed"); // a reveal already played its sound
        if (set.replace) {
            // the option isn't in the list, so the game prints nothing for the pick: print the card's title as it would
            // (a face-down card's reveal lines already name it)
            String t = fill(s.card.title);
            if (!t.isEmpty() && set.reveal == null) dialog.getTextPanel().addPara(t, Global.getSettings().getColor("buttonText"));
            dialog.getPlugin().optionSelected(null, s.card.option);
            return;
        }
        // the same call a click on the option makes (vanilla's option panel → the dialog plugin)
        dialog.getPlugin().optionSelected(fill(s.card.title), s.card.option);
    }

    private static void sound(String id) {
        try {
            Global.getSoundPlayer().playUISound(id, 1f, 1f);
        } catch (Throwable ignored) {
            // no sound is fine
        }
    }

    @Override
    public void buttonPressed(Object buttonId) {}
}
