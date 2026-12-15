package lastai.sagalib.test;

import lastai.sagalib.core.Anim;
import lastai.sagalib.core.Content;
import lastai.sagalib.core.Exchange;
import lastai.sagalib.core.Formats;
import lastai.sagalib.core.JsonReader;
import lastai.sagalib.core.LayoutMath;
import lastai.sagalib.core.Problems;
import lastai.sagalib.core.Shapes;
import lastai.sagalib.core.TextWrap;
import lastai.sagalib.model.MenuDef;
import lastai.sagalib.model.VisualsDef;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** SagaLib 1.5 presentation: frames, formats, layers, animation timing, layout values, visuals/cards/menus files, exchanges. */
public final class PresentationTests {
    static final float E = 0.0001f;

    static void near(float expected, float actual, String what) {
        T.yes(Math.abs(expected - actual) < 0.001f, what + ": expected " + expected + ", got " + actual);
    }

    static String arr(float[] a) { return java.util.Arrays.toString(a); }

    public static void framesStayInTheirBox() {
        for (float radius : new float[]{0, 20, 500}) {
            float[] p = Shapes.outline(300, 200, radius);
            T.yes(p.length >= 8 && p.length % 2 == 0, "radius " + radius + " has an outline");
            double area = 0;
            for (int i = 0; i < p.length; i += 2) {
                T.yes(Math.abs(p[i]) <= 150 + E && Math.abs(p[i + 1]) <= 100 + E, "radius " + radius + " point " + i / 2 + " is inside the box");
                int j = (i + 2) % p.length;
                area += p[i] * p[j + 1] - p[j] * p[i + 1];
            }
            T.yes(area > 0, "radius " + radius + " runs counter-clockwise");
        }
        T.eq(8, Shapes.outline(10, 10, 0).length, "radius 0 is a rectangle");
        float[] big = Shapes.outline(300, 200, 500);
        float minY = 0;
        for (int i = 1; i < big.length; i += 2) minY = Math.min(minY, big[i]);
        near(-100f, minY, "a radius larger than the box is capped (the outline still reaches the edge)");
    }

    public static void insetMovesEdgesEvenly() {
        float[] r = Shapes.inset(Shapes.outline(200, 100, 0), 200, 100, 10);
        near(-90f, r[0], "left edge moved 10");
        near(-40f, r[1], "bottom edge moved 10");
        float[] gone = Shapes.inset(Shapes.outline(20, 20, 0), 20, 20, 50);
        near(0f, gone[0], "an inset larger than the shape collapses to the centre");
    }

    public static void layersClipToTheBox() {
        float[] uv = {0, 0, 1, 1};
        float[] inside = Shapes.clip(new float[]{10, 10, 20, 20}, new float[]{0, 0, 100, 100}, uv);
        T.yes(inside != null, "inside: drawn");
        near(0f, inside[4], "inside: whole image");
        near(1f, inside[7], "inside: whole image");
        // a layer hanging off the right and top edges: a quarter of it shows
        float[] q = Shapes.clip(new float[]{90, 90, 110, 110}, new float[]{0, 0, 100, 100}, uv);
        near(100f, q[2], "clipped at the right edge");
        near(0.5f, q[6], "the image's left half shows");
        near(0.5f, q[5], "the image's top is cut: v starts halfway");
        near(1f, q[7], "the image's bottom shows");
        T.eq(null, Shapes.clip(new float[]{200, 200, 210, 210}, new float[]{0, 0, 100, 100}, uv), "outside: not drawn");
    }

    public static void dynamicTextFillsFromMemory() {
        lastai.sagalib.core.MapMemory m = new lastai.sagalib.core.MapMemory();
        m.set("$global.pot", 12345.6f);
        m.set("$global.who", "Felix");
        m.set("$share", 0.25f);
        T.eq("pot: 12,346", lastai.sagalib.core.Tokens.fill("pot: {$global.pot:number}", m), "number: grouped and rounded");
        T.eq("12,346¢", lastai.sagalib.core.Tokens.fill("{$global.pot:credits}", m), "credits");
        T.eq("FELIX has 25%", lastai.sagalib.core.Tokens.fill("{$global.who:upper} has {$share:percent}", m), "upper, percent, a local key");
        T.eq("bet: ", lastai.sagalib.core.Tokens.fill("bet: {$global.bet}", m), "unset: empty");
        T.eq("set:deck/h_9", lastai.sagalib.core.Tokens.fill("set:deck/{$card}", mem("$card", "h_9")), "an image reference from memory");
        T.eq("-1,500", lastai.sagalib.core.Tokens.grouped(-1500), "negative numbers");
        T.yes(lastai.sagalib.core.Tokens.has("{$x}") && !lastai.sagalib.core.Tokens.has("$playerName") && !lastai.sagalib.core.Tokens.has("{x}"), "only {$key} counts");
        T.eq("[money]", lastai.sagalib.core.Tokens.badFormats("{$x:money}").toString(), "unknown formats are reported");
    }

    static lastai.sagalib.core.MapMemory mem(String k, Object v) {
        lastai.sagalib.core.MapMemory m = new lastai.sagalib.core.MapMemory();
        m.set(k, v);
        return m;
    }

    public static void showConditionsReadMemory() {
        lastai.sagalib.core.MapMemory m = new lastai.sagalib.core.MapMemory();
        m.set("$global.folded", true);
        m.set("$global.money", 800f);
        m.set("$global.winner", "left");
        m.set("$global.bet", 800f);
        T.yes(lastai.sagalib.core.ShowIf.all(java.util.Arrays.asList("$global.folded"), m), "set and true");
        T.yes(lastai.sagalib.core.ShowIf.one("!$global.dealer", m), "not set");
        T.yes(lastai.sagalib.core.ShowIf.one("$global.money < 1000", m), "a number");
        T.yes(lastai.sagalib.core.ShowIf.one("$global.winner == left", m), "a word");
        T.yes(lastai.sagalib.core.ShowIf.one("$global.money == $global.bet", m), "another key");
        T.yes(!lastai.sagalib.core.ShowIf.all(java.util.Arrays.asList("$global.folded", "$global.money > 1000"), m), "all must hold");
        T.yes(lastai.sagalib.core.ShowIf.all(java.util.Collections.<String>emptyList(), m), "none: always");
        T.yes(lastai.sagalib.core.ShowIf.problem("$x or $y") != null && lastai.sagalib.core.ShowIf.problem("!$x == 1") != null, "no or, no ! with a comparison");
        T.yes(!lastai.sagalib.core.ShowIf.one("$x or $y", m), "a bad condition is false");
        T.eq("[$global.money, $global.bet]", lastai.sagalib.core.ShowIf.keys(java.util.Arrays.asList("$global.money == $global.bet")).toString(), "the keys it reads");
    }

    public static void fontsPickTheNearestFile() {
        lastai.sagalib.core.FontPick.Pick p = lastai.sagalib.core.FontPick.pick("insignia", 24, false);
        T.eq("graphics/fonts/insignia25LTaa.fnt", p.path, "24 → the 25 file");
        near(24f / 25f, p.scale, "scaled down a little");
        T.eq("graphics/fonts/orbitron24aabold.fnt", lastai.sagalib.core.FontPick.pick("orbitron", 30, true).path, "bold, the largest");
        T.eq("graphics/fonts/insignia12bold.fnt", lastai.sagalib.core.FontPick.pick("insignia", 40, true).path, "bold insignia comes only at 12 (scaled)");
        T.eq(null, lastai.sagalib.core.FontPick.pick("comic", 12, false), "unknown key");
        T.yes(lastai.sagalib.core.FontPick.isPath("graphics/fonts/mine.fnt") && !lastai.sagalib.core.FontPick.isPath("insignia"), "a path or a key");
        near(2f, lastai.sagalib.core.FontPick.path("graphics/fonts/mine.fnt", 16, 32).scale, "a path font scales from its own size");
        T.eq("[12, 15, 16, 17, 21, 25, 42]", java.util.Arrays.toString(lastai.sagalib.core.FontPick.sizes("insignia", false)), "insignia's sizes");
    }

    public static void changesAndFlips() {
        T.eq("[0.0, 1.0, 1.0, 1.0, 0.0]", arr(Anim.change("none", 0.5f)), "none: the new look at once");
        T.eq("[0.5, 1.0, 0.5, 1.0, 0.0]", arr(Anim.change("fade", 0.5f)), "fade: a cross-fade");
        float[] f1 = Anim.change("flip", 0.25f), f2 = Anim.change("flip", 0.75f);
        near(0.5f, f1[1], "flip: the old card squeezes");
        near(0f, f1[2], "flip: the new one isn't there yet");
        near(0.5f, f2[3], "flip: then the new one opens");
        near(0f, f2[0], "flip: the old one is gone");
        near(1f, Anim.change("slide", 0f)[4], "slide: starts at its offset");
        near(0f, Anim.change("slide", 1f)[4], "slide: ends in place");
        T.eq("[1.0, 0.0, 0.0, 1.0]", arr(Shapes.flip(new float[]{0, 0, 1, 1}, "x")), "flip x swaps u");
        T.eq("[1.0, 1.0, 0.0, 0.0]", arr(Shapes.flip(new float[]{0, 0, 1, 1}, "xy")), "flip xy swaps both");
        float[] c = Shapes.clip(new float[]{90, 0, 110, 10}, new float[]{0, 0, 100, 100}, Shapes.flip(new float[]{0, 0, 1, 1}, "x"));
        near(1f, c[4], "a flipped layer cut at the right edge starts at the image's right");
        near(0.5f, c[6], "... and ends half-way");
    }

    public static void dynamicLayersParse() throws Exception {
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,imageSets:[{id:'deck',images:{h_9:'graphics/cards.png#0,0,92,146',back:'graphics/back.png',bad:''}}],"
                + "visuals:[{id:'table',format:'banner',height:248,image:'a/b.png',flip:'x',layers:["
                + "{id:'pot',type:'text',text:'pot: {$global.pot:credits}',font:'orbitron',size:22,bold:true,align:'left',shadow:true,outline:'#000000c0',color:[255,220,120]},"
                + "{id:'c1',image:'set:deck/{$global.card1}',change:{type:'flip',seconds:0.6},rotation:-8,show:['$global.dealt','$global.money < 1000']},"
                + "{id:'badshow',image:'x/y.png',show:['$a or $b']},"
                + "{id:'name',type:'text',text:'$playerName',font:'comic'}]}]}", p);
        VisualsDef.Visual v = d.visuals.get(0);
        T.eq("x", v.flip, "the background's flip");
        VisualsDef.Layer pot = v.layers.get(0);
        T.yes(pot.isText() && pot.dynamic(), "a text layer reading memory");
        T.eq("left", pot.anchor, "a left-aligned text hangs from its left edge");
        T.eq("[0, 0, 0, 200]", java.util.Arrays.toString(pot.shadow), "shadow true: its default colour");
        T.eq("[0, 0, 0, 192]", java.util.Arrays.toString(pot.outline), "outline in a colour");
        VisualsDef.Layer c1 = v.layers.get(1);
        T.yes(c1.dynamic() && "flip".equals(c1.change) && c1.changeSeconds == 0.6f && c1.rotation == -8f && c1.show.size() == 2, "a memory-driven card");
        T.yes(v.layers.get(3).dynamic(), "the game's own tokens count as dynamic");
        T.eq("insignia", v.layers.get(3).font, "an unknown font: insignia");
        T.eq(2, d.imageSets.get("deck").size(), "the set's good entries");
        T.yes(p.has("should be an image reference"), "an empty set entry is an error");
        T.yes(p.has("should be $key, !$key"), "a bad show condition is an error");
        T.yes(p.has("should be a font key"), "an unknown font is an error");
    }

    public static void argsReadThroughToTheParent() {
        lastai.sagalib.core.MapMemory m = new lastai.sagalib.core.MapMemory();
        m.set("$global.n1_chips", 990f);
        m.set("$global.n1_name", "Mara");
        Map<String, String> args = new HashMap<String, String>();
        args.put("chips", "$global.n1_chips");
        args.put("title", "Seat of {$global.n1_name}");
        args.put("stars", "4");
        args.put("folded", "false");
        lastai.sagalib.core.ArgMemory a = new lastai.sagalib.core.ArgMemory(m, args);
        T.eq(990f, a.get("$arg.chips"), "a $key arg reads the parent's memory");
        T.eq("Seat of Mara", a.get("$arg.title"), "a text arg is filled from the parent's memory");
        T.eq(4f, a.get("$arg.stars"), "a literal number");
        T.eq(Boolean.FALSE, a.get("$arg.folded"), "a literal false");
        T.eq(null, a.get("$arg.nothing"), "an arg not passed: unset");
        T.eq("Mara", a.get("$global.n1_name"), "other keys are the parent's");
        T.eq("990 chips", lastai.sagalib.core.Tokens.fill("{$arg.chips:int} chips", a), "args in a text layer");
        T.yes(!lastai.sagalib.core.ShowIf.all(java.util.Collections.singletonList("$arg.folded"), a)
                && lastai.sagalib.core.ShowIf.all(java.util.Collections.singletonList("$arg.stars >= 3"), a), "args in show conditions");
        m.set("$global.n1_chips", 950f);
        T.eq(950f, a.get("$arg.chips"), "a $key arg follows memory");
        // nested twice: the inner visual's arg reads its parent's arg
        Map<String, String> inner = new HashMap<String, String>();
        inner.put("money", "$arg.chips");
        T.eq(950f, new lastai.sagalib.core.ArgMemory(a, inner).get("$arg.money"), "an arg passed on from the parent's arg");
    }

    public static void nestedVisualsParseAndCheck() throws Exception {
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:["
                + "{id:'seat',format:'free',width:300,height:120,layers:[{id:'name',type:'text',text:'{$arg.name}'},{id:'deep',type:'visual',visual:'badge'}]},"
                + "{id:'badge',format:'free',width:40,height:40,layers:[{type:'visual',visual:'dot'}]},"
                + "{id:'dot',format:'free',width:8,height:8,image:'a/dot.png'},"
                + "{id:'table',format:'banner',height:248,image:'a/b.png',layers:["
                + "{id:'n1',type:'visual',visual:'seat',x:0.2,y:0.7,width:240,args:{name:'$global.n1_name',stars:4,mood:'{$global.m}'}},"
                + "{id:'ghost',type:'visual',visual:'nowhere'}]},"
                + "{id:'loop1',format:'free',width:10,height:10,layers:[{type:'visual',visual:'loop2'}]},"
                + "{id:'loop2',format:'free',width:10,height:10,layers:[{type:'visual',visual:'loop1'}]},"
                + "{id:'nosize',format:'free',image:'a/b.png'}]}", p);
        Map<String, VisualsDef.Visual> all = new java.util.LinkedHashMap<String, VisualsDef.Visual>();
        for (VisualsDef.Visual v : d.visuals) all.put(v.id, v);
        VisualsDef.Layer n1 = all.get("table").layers.get(0);
        T.yes(n1.isVisual() && n1.dynamic(), "a nested visual layer (always looks at memory)");
        T.eq("$global.n1_name", n1.args.get("name"), "a $key arg kept as written");
        T.eq("4", n1.args.get("stars"), "a number arg as text");
        T.eq("[300.0, 120.0]", "[" + all.get("seat").width + ", " + all.get("seat").height + "]", "free: its own size");
        T.yes(p.has("format free needs a width and a height"), "a free visual without a size is an error");
        T.eq(300f, all.get("nosize").width, "... and gets 300");
        java.util.List<String> probs = new java.util.ArrayList<String>();
        for (String[] e : VisualsDef.nestingProblems(all)) probs.add(e[2]);
        String s = probs.toString();
        T.yes(s.contains("\"nowhere\", which doesn't exist"), "an unknown nested visual");
        T.yes(s.contains("\"loop1\" ends up inside itself") && s.contains("\"loop2\" ends up inside itself"), "a visual inside itself");
        T.yes(s.contains("nest at most 2 deep") && s.contains("\"seat\" goes deeper"), "table > seat > badge > dot is too deep");
        T.yes(!s.contains("visual \"seat\" shows") && !s.contains("visual \"badge\" shows"), "seat > badge > dot on its own is fine");
    }

    public static void gaugesParse() throws Exception {
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:[{id:'card',format:'free',width:300,height:450,image:'a/b.png',layers:["
                + "{id:'hp',type:'bar',value:'$global.hp',max:'$global.hp_max',shape:'pill',border:2,borderColor:[30,30,90],fillColor:[60,90,220],fillColor2:'#80c0ff',emptyColor:[255,255,255,200],direction:'left',width:260,height:22},"
                + "{id:'hearts',type:'icons',value:'{$global.love}',max:5,shape:'heart',border:2,fillColor:[230,60,140],direction:'left'},"
                + "{id:'stars',type:'icons',value:3,max:4,fillImage:'graphics/star.png',emptyImage:'graphics/star_empty.png',gap:6},"
                + "{id:'bad',type:'bar',value:'$bad key',max:'lots',shape:'blob',gap:3},"
                + "{id:'many',type:'icons',max:50}]}]}", p);
        VisualsDef.Visual v = d.visuals.get(0);
        VisualsDef.Layer hp = v.layers.get(0), hearts = v.layers.get(1), stars = v.layers.get(2), bad = v.layers.get(3);
        T.yes(hp.isGauge() && hp.dynamic() && "pill".equals(hp.shape) && "left".equals(hp.direction) && hp.border == 2f, "a bar from memory");
        T.eq("[128, 192, 255, 255]", java.util.Arrays.toString(hp.fillColor2), "a gradient's second colour");
        T.yes(hearts.dynamic() && "heart".equals(hearts.shape) && hearts.width == 24f && hearts.height == 24f, "icons: 24 x 24 unless given");
        T.yes(!stars.dynamic() && "graphics/star.png".equals(stars.fillImage) && stars.gap == 6f, "image icons with fixed values");
        T.eq(200f, bad.width, "a bar: 200 wide unless given");
        T.yes(p.has("should be a number, a $memory key"), "a bad value is an error");
        T.eq("0", bad.value, "... and gives the default");
        T.yes(p.has("should be one of [rect, rounded, pill"), "an unknown shape is an error");
        T.yes(p.has("gap is for icon rows"), "gap on a bar is a warning");
        T.yes(p.has("draws at most 20 icons"), "too many icons");
    }

    public static void reactionsParse() throws Exception {
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:[{id:'arena',format:'banner',height:300,image:'a/b.png',layers:["
                + "{id:'foe',image:'a/f.png',react:[{type:'enter',from:[0.6,0]},{to:'$global.e_hits',type:'shake',delay:0.2},{to:'$global.e_hits',type:'flash',delay:0.2},{to:'$global.e_atk',type:'bump',from:[-0.08,0.05],delay:0.9}],"
                + "show:['$global.e_hp > 0'],change:{type:'fade',seconds:0.8,delay:'$arg.faint_delay'}},"
                + "{id:'dmg',type:'text',text:'{$global.e_dmg_text}',react:{to:'{$global.e_hits}',type:'pop',amount:40,delay:0.2}},"
                + "{id:'bad',image:'a/x.png',react:[{type:'wobble'},{type:'shake'},{to:'plain words',type:'flash'}]}]}]}", p);
        VisualsDef.Visual v = d.visuals.get(0);
        VisualsDef.Layer foe = v.layers.get(0), dmg = v.layers.get(1);
        T.eq(4, foe.reacts.size(), "four reactions");
        VisualsDef.React enter = foe.reacts.get(0);
        T.yes(enter.first && enter.to == null && enter.fromX == 0.6f && enter.seconds == 0.6f, "an entrance plays when the visual appears");
        T.yes(foe.reacts.get(3).fromX == -0.08f && foe.reacts.get(3).fromY == 0.05f && "0.9".equals(foe.reacts.get(3).delay), "a lunge, delayed");
        T.yes(!foe.reacts.get(1).first, "others only on a change");
        T.eq("$arg.faint_delay", foe.changeDelay, "a change's delay from an arg");
        T.yes(foe.dynamic() && dmg.dynamic(), "reactions make a layer follow memory");
        T.yes("pop".equals(dmg.reacts.get(0).type) && dmg.reacts.get(0).amount == 40f && dmg.reacts.get(0).seconds == 0.9f, "a damage number pops");
        T.yes(p.has("should be one of [shake, flash, bump, pop, enter]"), "an unknown reaction");
        T.yes(p.has("a reaction needs \"to\""), "a reaction that never plays");
        T.yes(p.has("should be a $memory key or a text with {$key}"), "to must read memory");
    }

    public static void gaugeGeometry() {
        for (String shape : lastai.sagalib.core.Gauge.SHAPES) {
            float[] o = lastai.sagalib.core.Gauge.outline(shape, 40, 30, 0);
            float[] t = lastai.sagalib.core.Gauge.triangulate(o, 1f);
            float area = triArea(t), poly = polyArea(o);
            T.yes(poly > 0, shape + ": counter-clockwise");
            T.yes(Math.abs(area - poly) < poly * 0.01f, shape + ": the triangles cover the outline (" + area + " vs " + poly + ")");
            for (int i = 0; i < o.length; i += 2) T.yes(Math.abs(o[i]) <= 20.01f && Math.abs(o[i + 1]) <= 15.01f, shape + ": inside its box");
        }
        float[] star = lastai.sagalib.core.Gauge.triangulate(lastai.sagalib.core.Gauge.outline("star", 40, 40, 0), 1f);
        T.eq(8 * 9, star.length, "a 10-corner star: 8 triangles");
        // the fill is cut at the fraction: a 40 x 30 rectangle 25% full from the left
        float[] rect = lastai.sagalib.core.Gauge.triangulate(lastai.sagalib.core.Gauge.outline("rect", 40, 30, 0), 1f);
        T.yes(Math.abs(triArea(lastai.sagalib.core.Gauge.cut(rect, "right", 40, 30, 0.25f, true)) - 300f) < 0.5f, "25% filled from the left: 10 x 30");
        T.yes(Math.abs(triArea(lastai.sagalib.core.Gauge.cut(rect, "right", 40, 30, 0.25f, false)) - 900f) < 0.5f, "the rest: 30 x 30");
        T.yes(Math.abs(triArea(lastai.sagalib.core.Gauge.cut(rect, "up", 40, 30, 0.5f, true)) - 600f) < 0.5f, "half full from the bottom");
        T.eq(0, lastai.sagalib.core.Gauge.cut(rect, "left", 40, 30, 0f, true).length, "empty: no fill");
        float[] heart = lastai.sagalib.core.Gauge.triangulate(lastai.sagalib.core.Gauge.outline("heart", 30, 30, 0), 1f);
        float half = triArea(lastai.sagalib.core.Gauge.cut(heart, "right", 30, 30, 0.5f, true));
        T.yes(Math.abs(half - triArea(heart) / 2f) < triArea(heart) * 0.01f, "half a heart (it is symmetric)");
        // in game (2026-12-01): a 27 x 25 heart with a 3 px border overlapped at its points; the inner outline must not cross itself
        for (String sh : new String[]{"heart", "star", "pill", "circle", "diamond"}) {
            float[] o = lastai.sagalib.core.Gauge.outline(sh, 27, 25, 0);
            T.no(crosses(lastai.sagalib.core.Gauge.offset(o, -3)), sh + " 27 x 25: the border's inner edge doesn't cross itself");
            T.no(crosses(lastai.sagalib.core.Gauge.offset(o, 1)), sh + ": nor the smoothing ring's outer edge");
        }
        // the border: an outline moved 2 inwards is smaller by about the perimeter x 2
        float[] r = lastai.sagalib.core.Gauge.outline("rect", 40, 30, 0);
        T.yes(Math.abs(polyArea(lastai.sagalib.core.Gauge.offset(r, -2)) - 36 * 26) < 0.5f, "a rectangle inset by 2");
        T.yes(Math.abs(polyArea(lastai.sagalib.core.Gauge.offset(r, 1)) - 42 * 32) < 0.5f, "... and moved out by 1 (the smoothing ring)");
        float[] ring = lastai.sagalib.core.Gauge.ring(r, 1f, lastai.sagalib.core.Gauge.offset(r, -2), 1f);
        T.yes(Math.abs(triArea(ring) - (40 * 30 - 36 * 26)) < 0.5f, "the border ring's area");
        T.eq("[1.0, 1.0, 1.0, 0.5, 0.0]", arr(lastai.sagalib.core.Gauge.icons(3.5f, 5)), "3.5 of 5 icons");
        T.eq("[0.0, 0.0]", arr(lastai.sagalib.core.Gauge.icons(-1f, 2)), "below zero: empty");
        T.eq(0.25f, lastai.sagalib.core.Gauge.fraction(25, 100), "a bar's fill");
        T.eq(1f, lastai.sagalib.core.Gauge.fraction(150, 100), "full at most");
        T.eq(0f, lastai.sagalib.core.Gauge.fraction(5, 0), "max 0: empty");
        T.eq(0f, lastai.sagalib.core.Gauge.along("left", 20, 0, 40, 30), "direction left starts at the right edge");
    }

    private static float triArea(float[] t) {
        float a = 0;
        for (int i = 0; i + 9 <= t.length; i += 9)
            a += Math.abs((t[i + 3] - t[i]) * (t[i + 7] - t[i + 1]) - (t[i + 6] - t[i]) * (t[i + 4] - t[i + 1])) / 2f;
        return a;
    }

    /** True when two edges of the closed outline that don't share a corner cross. */
    private static boolean crosses(float[] p) {
        int n = p.length / 2;
        for (int i = 0; i < n; i++)
            for (int j = i + 2; j < n; j++) {
                if (i == 0 && j == n - 1) continue;
                float ax = p[i * 2], ay = p[i * 2 + 1], bx = p[(i + 1) % n * 2], by = p[(i + 1) % n * 2 + 1];
                float cx = p[j * 2], cy = p[j * 2 + 1], dx = p[(j + 1) % n * 2], dy = p[(j + 1) % n * 2 + 1];
                float d1 = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax), d2 = (bx - ax) * (dy - ay) - (by - ay) * (dx - ax);
                float d3 = (dx - cx) * (ay - cy) - (dy - cy) * (ax - cx), d4 = (dx - cx) * (by - cy) - (dy - cy) * (bx - cx);
                if (((d1 > 1e-6f && d2 < -1e-6f) || (d1 < -1e-6f && d2 > 1e-6f)) && ((d3 > 1e-6f && d4 < -1e-6f) || (d3 < -1e-6f && d4 > 1e-6f))) return true;
            }
        return false;
    }

    private static float polyArea(float[] p) {
        float a = 0;
        int n = p.length / 2;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            a += p[i * 2] * p[j * 2 + 1] - p[j * 2] * p[i * 2 + 1];
        }
        return a / 2f;
    }

    public static void viewsShowARectangleOfTheImage() {
        String ref = "graphics/sagaforge/ilab_bar_banner4_and_3.png#0,128,1024,256";
        T.eq("graphics/sagaforge/ilab_bar_banner4_and_3.png", Shapes.viewBase(ref), "the file without the view");
        T.eq("illustrations:hel_sunspot", Shapes.viewBase("illustrations:hel_sunspot"), "no view: unchanged");
        T.eq("[0.0, 128.0, 1024.0, 256.0]", arr(Shapes.viewPixels(ref)), "x, y, w, h in the file's pixels");
        T.eq("[0.0, 0.25, 1.0, 0.75]", arr(Shapes.viewCell(Shapes.viewPixels(ref), 1024, 512)), "as fractions, v from the top");
        T.eq(null, Shapes.viewPixels("a/b.png#1,2,3"), "three numbers: no view");
        T.eq(null, Shapes.viewPixels("a/b.png#1,2,0,4"), "zero width: no view");
        T.eq(null, Shapes.viewPixels("a/b.png#x,2,3,4"), "not numbers: no view");
        T.yes(Shapes.hasView("a/b.png#x,2,3,4"), "a bad view is still noticed (and reported)");
        T.eq(null, Shapes.viewCell(new float[]{2000, 0, 10, 10}, 1024, 512), "outside the image: no view");
        T.eq("[0.5, 0.5, 1.0, 1.0]", arr(Shapes.viewCell(new float[]{512, 256, 4000, 4000}, 1024, 512)), "kept inside the image");
        // a 2 x 2 sprite sheet inside a view of the right half
        float[] view = {0.5f, 0f, 1f, 1f};
        T.eq("[0.75, 0.5, 1.0, 1.0]", arr(Shapes.inView(view, new float[]{0.5f, 0.5f, 1f, 1f})), "the sheet's cell inside the view");
        T.eq(arr(view), arr(Shapes.inView(view, null)), "no cell: the view");
        T.eq("[0.0, 0.0, 0.5, 0.5]", arr(Shapes.inView(null, new float[]{0, 0, 0.5f, 0.5f})), "no view: the cell");
    }

    public static void formatsHaveTheirSizesAndPlaces() {
        T.eq(8, Formats.NAMES.size(), "formats A-G (H, backdrop, doesn't work in game) and free (inside other visuals)");
        T.no(Formats.known("backdrop"), "no backdrop");
        T.eq("[480.0, 300.0]", arr(Formats.size("standard")), "A standard 16:10");
        T.eq("[300.0, 300.0]", arr(Formats.size("square")), "B square (300: a 512 file is the base density)");
        T.eq("[320.0, 480.0]", arr(Formats.size("portrait")), "C portrait 2:3");
        T.eq("[480.0, 206.0]", arr(Formats.size("letterbox")), "D letterbox 21:9");
        T.eq("visual", Formats.place("letterbox"), "D in the picture column");
        T.eq("banner", Formats.place("banner"), "E across the top");
        T.eq("column", Formats.place("column"), "F the column");
        T.eq("text", Formats.place("strip"), "G in the text");
        T.eq("[480.0, 300.0]", arr(Formats.panelSize("banner", 0, 0)), "a banner asks for the standard slot");
        T.eq("[300.0, 300.0]", arr(Formats.panelSize("square", 0, 0)), "a square asks for its size");
        T.eq("[500.0, 300.0]", arr(Formats.panelSize("square", 500, 0)), "the visual's own width wins");
        T.eq("[640.0, 130.0]", arr(Formats.inlineSize("strip", 0, 0, 640)), "G: the text's width, 130 high");
    }

    public static void formatsArePlacedFromTheSlot() {
        // measured in game (0.98a-RC8, 1280 x 800): the picture column at x 670, its top at 680; the text 500 wide
        float bottom = Formats.dialogBottom(800, 680);
        T.eq(120f, bottom, "the dialog is centred vertically: its bottom 120 up");
        T.eq("[670.0, 380.0, 480.0, 300.0]", arr(Formats.rect("standard", 670, 680, 500, bottom, 0, 0, "center")), "A fills the column");
        T.eq("[760.0, 380.0, 300.0, 300.0]", arr(Formats.rect("square", 670, 680, 500, bottom, 0, 0, "center")), "B hangs from the top, centred");
        T.eq("[750.0, 200.0, 320.0, 480.0]", arr(Formats.rect("portrait", 670, 680, 500, bottom, 0, 0, "center")), "C centred");
        T.eq(1150f, Formats.rect("portrait", 670, 680, 500, bottom, 0, 0, "outer")[0] + 320f, "C outer: flush with the column's outer edge");
        T.eq(670f, Formats.rect("portrait", 670, 680, 500, bottom, 0, 0, "inner")[0], "C inner: next to the text");
        T.eq(160f, Formats.freedWidth("portrait", 0), "widenText: a portrait frees 160");
        T.eq(0f, Formats.freedWidth("standard", 0), "a standard picture frees nothing");
        T.eq(0f, Formats.freedWidth("strip", 0), "nor does a strip in the text");
        String[] widen = LayoutMath.widen(160);
        T.eq("[more160, same, more160, same, null]", java.util.Arrays.toString(widen), "widenText: 160 wider and 160 to the right (the text grows leftwards in game)");
        for (int i = 0; i < 4; i++) T.yes(commandSafe(widen[i]), widen[i] + " can be written in a rule");
        // a banner: the layout moved the text and the column down by 310 (column top 370)
        float[] e = Formats.rect("banner", 670, 370, 500, bottom, 0, 0, "center");
        T.eq("[160.0, 380.0, 990.0, 300.0]", arr(e), "E spans the text (from x 160) and the column (to 1150)");
        T.eq(680f, e[1] + e[3], "E's top is where the column's top was");
        // a shorter banner (the 2026-11-29 trial heights 248 and 165): the layout moves the text down by h + 10
        float[] e6 = Formats.rect("banner", 670, 680 - 175, 500, bottom, 0, 165, "center");
        T.eq("[160.0, 515.0, 990.0, 165.0]", arr(e6), "a 6:1 banner, 165 high");
        T.eq(680f, e6[1] + e6[3], "its top is still where the column's top was");
        T.eq("[same, less175, same, less88, show]", java.util.Arrays.toString(LayoutMath.banner(165)), "the text 175 shorter, moved down 175");
        // the text under a banner: across its width (490 wider, left edge kept) or on the column's side
        T.eq("[more490, same, more490, same, null]", java.util.Arrays.toString(LayoutMath.bannerText("wide")), "bannerText wide");
        T.eq("[same, same, more490, same, null]", java.util.Arrays.toString(LayoutMath.bannerText("right")), "bannerText right");
        T.eq(null, LayoutMath.bannerText("column"), "bannerText column: no change");
        for (String s : LayoutMath.bannerText("wide")) if (s != null) T.yes(commandSafe(s), s + " can be written in a rule");
        float[] f = Formats.rect("column", 670, 680, 500, bottom, 0, 0, "center");
        T.eq("[670.0, 130.0, 480.0, 550.0]", arr(f), "F runs from the column's top to the dialog's bottom margin");
    }

    public static void layersSitOnTheirAnchor() {
        float[] box = {0, 0, 400, 200};
        T.eq("[150.0, 75.0, 250.0, 125.0]", arr(Formats.layerRect("center", 0.5f, 0.5f, 100, 50, box, 0, 0)), "centred");
        T.eq("[0.0, 150.0, 100.0, 200.0]", arr(Formats.layerRect("topleft", 0f, 0f, 100, 50, box, 0, 0)), "top-left corner at the box's top-left");
        T.eq("[300.0, 0.0, 400.0, 50.0]", arr(Formats.layerRect("bottomright", 1f, 1f, 100, 50, box, 0, 0)), "bottom-right corner at the box's bottom-right");
        T.eq("[60.0, 5.0, 160.0, 55.0]", arr(Formats.layerRect("bottom", 0.25f, 1f, 100, 50, box, 10, 5)), "a figure standing on the bottom edge, moved by parallax");
        float step = Formats.ease(0, 1, 1f / 60f);
        T.yes(step > 0 && step < 0.2f, "parallax eases (" + step + " in a frame)");
        near(1f, Formats.ease(0, 1, 1f), "a long frame gets there");
    }

    /** The parallax zone with the dialog measured in game at 1280 × 800: text 160..660, column to 1150, picture top 680, dialog bottom 120. */
    public static void parallaxFollowsTheDialog() {
        float[] o = Formats.parallaxZone("options", 160, 1150, 680, 120, 500);
        T.eq("[410.0, 155.0, 250.0, 740.0, 525.0, 125.0]", arr(o), "options: rests on the options, reaches each edge of the window");
        near(0f, Formats.mouseAxis(410, o[0], o[2], o[3]), "mouse on the options: the scene is centred");
        near(1f, Formats.mouseAxis(1150, o[0], o[2], o[3]), "the picture's outer edge: fully right");
        near(-1f, Formats.mouseAxis(160, o[0], o[2], o[3]), "the text's left edge: fully left");
        near(1f, Formats.mouseAxis(680, o[1], o[5], o[4]), "the picture's top: fully up");
        near(-1f, Formats.mouseAxis(30, o[1], o[5], o[4]), "the window's bottom: fully down");
        near(-1f, Formats.mouseAxis(-5000, o[0], o[2], o[3]), "far past the reach is capped");
        float[] w = Formats.parallaxZone("window", 160, 1150, 680, 120, 500);
        T.eq("[655.0, 355.0, 495.0, 495.0, 325.0, 325.0]", arr(w), "window: rests on the window's middle, the same reach each way");
        // in UI pixels the same spot of the dialog gives the same shift wherever the dialog is (any resolution)
        float[] o2 = Formats.parallaxZone("options", 160 + 1000, 1150 + 1000, 680 + 300, 120 + 300, 500);
        near(Formats.mouseAxis(900, o[0], o[2], o[3]), Formats.mouseAxis(1900, o2[0], o2[2], o2[3]), "measured from the dialog, not the screen");
        // motion: movement pushes, then it drifts back
        float m = Formats.motion(0, 100, 400, 0, 1);
        near(0.5f, m, "moving a quarter of the reach gives half a shift (gain 2)");
        near(1f, Formats.motion(0, 5000, 400, 0, 1), "capped");
        near(0.25f, Formats.motion(m, 0, 400, 1f, 1f), "resting: half-way back after parallaxReturn seconds");
        near(0.5f, Formats.motion(m, 0, 400, 1f, 0f), "parallaxReturn 0: stays");
        // style: layers move with the mouse (right); "camera" moves the background right too (its view
        // pans left, showing the image's left side), "pivot" the other way
        float[] cam = Formats.backgroundPan("camera", 1f, 1f);
        T.eq("[-1.0, 1.0]", arr(cam), "camera: the background moves with the layers");
        float[] seen = Shapes.region("cover", 100, 100, 100, 100, 2, cam[0], 0);
        near(0f, seen[0], "camera, mouse right: the view shows the image's left half, so the picture moved right");
        T.eq("[1.0, -1.0]", arr(Formats.backgroundPan("pivot", 1f, 1f)), "pivot: against the layers");
        T.eq("[-1.0, 1.0]", arr(Formats.backgroundPan(null, 1f, 1f)), "no style: camera");
        // the background moves exactly its parallax in pixels, whatever its aspect (found in game: a
        // wide 1376 x 768 picture in a 480 x 300 box moved ~36 px sideways for a parallax of 4)
        float pz = 1f + 2f * 4f / 300f;
        float[] base = Shapes.region("cover", 1376, 768, 480, 300, pz, 0, 0);
        float[] moved = Shapes.shiftRegion(base, 4f, 0f, 480, 300);
        float pxPerU = 480f / (base[2] - base[0]);
        near(-4f, (moved[0] - base[0]) * pxPerU, "4 px right on screen: the view moves 4 px left");
        float[] up = Shapes.shiftRegion(base, 0f, 4f, 480, 300);
        near(4f, (up[1] - base[1]) * 300f / (base[3] - base[1]), "4 px up: the view moves 4 px down the image");
        float[] far = Shapes.shiftRegion(base, 5000f, 0f, 480, 300);
        near(0f, far[0], "never past the image's edge");
        float[] cell = {0.5f, 0f, 1f, 0.5f};
        float[] inCell = Shapes.shiftRegion(new float[]{0.55f, 0.05f, 0.95f, 0.45f}, 5000f, 0f, 100, 100, cell);
        near(0.5f, inCell[0], "a sheet's cell bounds the shift");
    }

    public static void coverCropsToTheBoxAspect() {
        float[] r = Shapes.region("cover", 640, 400, 300, 300, 1, 0, 0);
        near(0.5f - 0.3125f, r[0], "a square box shows the middle 62.5% of a 16:10 image");
        near(0f, r[1], "full height");
        near(1f, r[3], "full height");
        float[] s = Shapes.region("stretch", 640, 400, 300, 300, 1, 0, 0);
        near(0f, s[0], "stretch shows everything");
        near(1f, s[2], "stretch shows everything");
        float[] z = Shapes.region("cover", 100, 100, 100, 100, 2, 1, 0);
        near(0.5f, z[0], "zoom 2 panned right shows the right half");
        near(1f, z[2], "zoom 2 panned right ends at the right edge");
        float[] c = Shapes.containBox(640, 400, 300, 300);
        near(300f, c[0], "contain: full width");
        near(187.5f, c[1], "contain: aspect kept");
    }

    public static void framesLoopStopAndPingPong() {
        T.eq(0, Anim.frame(0, 10, 4, "loop"), "first frame");
        T.eq(3, Anim.frame(0.35f, 10, 4, "loop"), "fourth frame at 0.35 s");
        T.eq(0, Anim.frame(0.4f, 10, 4, "loop"), "loops");
        T.eq(3, Anim.frame(9f, 10, 4, "once"), "once stops on the last frame");
        int[] pp = new int[8];
        for (int i = 0; i < 8; i++) pp[i] = Anim.frame(i / 10f + 0.001f, 10, 4, "pingpong");
        T.eq("[0, 1, 2, 3, 2, 1, 0, 1]", java.util.Arrays.toString(pp), "pingpong goes back and forth");
        T.eq(0, Anim.frame(5, 0, 4, "loop"), "fps 0 holds the first frame");
    }

    public static void sheetCellsReadFromTheTopLeft() {
        float[] c = Anim.sheetCell(5, 4, 2);
        near(0.25f, c[0], "frame 5 of 4x2 is column 1");
        near(0.5f, c[1], "row 1 starts halfway down");
        near(0.5f, c[2], "column 1 ends at 0.5");
        near(1f, c[3], "row 1 ends at the bottom");
    }

    public static void panEasesBackAndForth() {
        near(0f, Anim.pingPong(0, 10), "starts at 0");
        near(0.5f, Anim.pingPong(5, 10), "halfway at half the time");
        near(1f, Anim.pingPong(10, 10), "far end");
        near(0f, Anim.pingPong(20, 10), "back");
    }

    public static void slideshowHoldsThenFades() {
        float[] a = Anim.slide(1, 4, 1, 3, false);
        T.eq(0f, a[0], "image 0 at 1 s");
        near(0f, a[2], "no fade while held");
        float[] b = Anim.slide(4.5f, 4, 1, 3, false);
        T.eq(1f, b[1], "fading to image 1");
        near(0.5f, b[2], "half way through the fade");
        float[] c = Anim.slide(15.5f, 4, 1, 3, false);
        T.eq(0f, c[0], "wraps to image 0 after three");
        float[] d = Anim.slide(100, 4, 1, 3, true);
        T.eq(2f, d[0], "once stops on the last image");
        near(0f, d[2], "and doesn't fade");
    }

    public static void layoutValues() {
        T.eq(900f, LayoutMath.value("more300", 700, 600), "more is relative to the default");
        T.eq(500f, LayoutMath.value("less100", 700, 600), "less too");
        T.eq(500f, LayoutMath.value("-100", 700, 600), "and -");
        T.eq(900f, LayoutMath.value("+300", 700, 600), "a quoted \"+300\" reads too");
        T.eq(900f, LayoutMath.value("x1.5", 700, 600), "x multiplies the default");
        T.eq(700f, LayoutMath.value("same", 700, 600), "same keeps the current value");
        T.eq(700f, LayoutMath.value("=", 700, 600), "a quoted \"=\" too");
        T.eq(450f, LayoutMath.value("450", 700, 600), "plain numbers are absolute");
        T.eq(null, LayoutMath.value("wide", 700, 600), "words aren't sizes");
        for (String p : new String[]{"wide", "focus", "tall", "cinema"}) {
            String[] s = LayoutMath.preset(p);
            T.yes(s != null && s.length == 5, p + " is a preset");
            for (int i = 0; i < 4; i++) {
                T.yes(LayoutMath.value(s[i], 1, 1) != null, p + " part " + i + " reads");
                T.yes(commandSafe(s[i]), p + " part " + i + " (" + s[i] + ") can be written in a rule");
            }
        }
        T.eq(null, LayoutMath.preset("sideways"), "unknown preset");
        T.eq(600f, LayoutMath.value("base", 700, 600), "base is the default");
        for (String p : new String[]{"wide", "focus", "tall", "cinema"})
            for (String part : LayoutMath.preset(p))
                T.yes(!"same".equals(part), p + " is a whole layout (no part keeps the last preset's)");
        // #98 (in game): tall grows upward only (the options stay), less where there's no room above
        T.eq("[base, more150, base, more75, show]", java.util.Arrays.toString(LayoutMath.preset("tall", 1080)), "tall at 1080: 150 taller, all of it above");
        T.eq(150, LayoutMath.tallGrowth(900), "900 high: the full 150");
        T.eq(100, LayoutMath.tallGrowth(800), "800 high: 100 (120 above the dialog, 20 kept clear)");
        T.eq(84, LayoutMath.tallGrowth(768), "768 high: 84");
        T.eq(0, LayoutMath.tallGrowth(500), "no room: no change");
        String[] wide = LayoutMath.preset("wide");
        T.eq(LayoutMath.value(wide[0], 0, 600) - 600f, LayoutMath.value(wide[2], 0, 0), "wide moves the offset by its extra width: the text keeps its left edge");
        T.eq(150f, LayoutMath.centredX(900, 600, 0), "a panel 300 wider stays centred: the offset moves 150");
        String[] b = LayoutMath.banner(300);
        T.eq("[same, less310, same, less155, show]", java.util.Arrays.toString(b), "banner: the text 310 shorter (its top 155 lower) and moved 155 down");
        T.eq(290f, LayoutMath.value(b[1], 600, 600), "banner height relative to the default");
        for (String w : new String[]{"same", "more300", "less50", "-50", "x1.5", "600"}) T.yes(commandSafe(w), w + " can be written in a rule");
        T.no(commandSafe("+300"), "+300 can't (the game's tokenizer makes + an operator)");
        T.no(commandSafe("="), "= can't");
    }

    /**
     * Whether an unquoted word survives in a rule command line: the game's Misc.tokenize makes any
     * of = &lt; &gt; ! + an operator (and - unless a digit follows), and a command line with an
     * operator fails while the rules load ("Operators ... not allowed in command invocations",
     * "Multiple operators"). Found in game 2026-11-28: SF_Layout's old "=" and "+300".
     */
    static boolean commandSafe(String word) {
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if ("=<>!+".indexOf(c) >= 0) return false;
            if (c == '-' && (i + 1 >= word.length() || !Character.isDigit(word.charAt(i + 1)))) return false;
        }
        return true;
    }

    static VisualsDef visuals(String json, Problems p) throws Exception {
        return VisualsDef.parse(new JSONObject(json), new JsonReader("test", p));
    }

    public static void depthOfFieldBlursByDistance() throws Exception {
        // depth = parallax (nearer = larger); 0.5 px of blur per unit away from the focus, at most 6
        near(0f, Formats.depthBlur(14, 14, 0.5f, 6, 1, 0), "in focus: sharp");
        near(3f, Formats.depthBlur(14, 8, 0.5f, 6, 1, 0), "6 units behind: 3 px");
        near(5f, Formats.depthBlur(14, 4, 0.5f, 6, 1, 0), "10 units behind: 5 px");
        near(6f, Formats.depthBlur(14, -10, 0.5f, 6, 1, 0), "capped at max");
        near(3f, Formats.depthBlur(4, 10, 0.5f, 6, 1, 0), "in front of the focus blurs too");
        near(1.5f, Formats.depthBlur(14, 8, 0.5f, 6, 0.5f, 0), "half weight (fading in or out): half the blur");
        near(2f, Formats.depthBlur(Float.NaN, 8, 0.5f, 6, 1, 2), "no focus: only the layer's own blur");
        near(5f, Formats.depthBlur(14, 8, 0.5f, 6, 1, 2), "own blur adds");
        // focus pulls glide, eased in and out
        near(4f, Formats.glide(4, 14, 0, 2), "start");
        near(9f, Formats.glide(4, 14, 1, 2), "half-way at half the time");
        near(14f, Formats.glide(4, 14, 5, 2), "done");
        near(14f, Formats.glide(4, 14, 0, 0), "0 seconds: at once");
        T.yes(Formats.glide(4, 14, 0.2f, 2) < 4 + 1f, "eased: slow at the start");

        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:["
                + "{id:'dof',image:'graphics/bg.png',parallax:4,depthOfField:{focus:'officer',blur:0.4,max:5},layers:["
                + "  {id:'room',image:'graphics/room.png',parallax:8},"
                + "  {id:'officer',image:'graphics/o.png',parallax:14,blur:1}]},"
                + "{id:'plain',image:'graphics/bg.png',blur:3},"
                + "{id:'bad',image:'graphics/bg.png',depthOfField:{focus:'nobody'}}]}", p);
        T.eq(1, p.all().size(), "one problem (the unknown focus): " + p.all());
        VisualsDef.Visual v = d.visuals.get(0);
        T.eq(14f, v.focus, "focus on a layer: its parallax");
        T.eq(0.4f, v.focusBlur, "blur per unit");
        T.eq(5f, v.focusMaxBlur, "max");
        T.eq(1f, v.layer("officer").blur, "a layer's own blur");
        T.eq(4f, v.depthOf("background"), "background: the visual's parallax");
        T.eq(6.5f, v.depthOf("6.5"), "a number");
        T.yes(Float.isNaN(v.depthOf("nobody")), "unknown: none");
        T.eq(3f, d.visuals.get(1).blur, "a plain visual's blur");
        T.yes(Float.isNaN(d.visuals.get(1).focus), "no depthOfField: no focus");

        T.yes(Float.isNaN(d.visuals.get(2).focus), "bad focus: no depth of field");
    }

    public static void focusFollowsTheMouse() throws Exception {
        // the user's scene: left = the bar (8), middle = the dock through the windows (4), right = the officer (14)
        float[] xs = {-1f, 0f, 1f}, ds = {8f, 4f, 14f};
        near(0f, Formats.followBlur(1f, xs, ds, 14, 0.5f, 5), "right: the officer sharp");
        near(5f, Formats.followBlur(1f, xs, ds, 4, 0.5f, 5), "right: the dock soft");
        near(0f, Formats.followBlur(0f, xs, ds, 4, 0.5f, 5), "middle: the dock sharp");
        near(5f, Formats.followBlur(0f, xs, ds, 14, 0.5f, 5), "middle: the officer soft");
        near(0f, Formats.followBlur(-1f, xs, ds, 8, 0.5f, 5), "left: the bar sharp");
        // half-way right: each part cross-fades between the two states; the bar doesn't come into focus
        near(2.5f, Formats.followBlur(0.5f, xs, ds, 14, 0.5f, 5), "half-way: the officer half sharp");
        near(2.5f, Formats.followBlur(0.5f, xs, ds, 4, 0.5f, 5), "half-way: the dock half soft");
        near(2.5f, Formats.followBlur(0.5f, xs, ds, 8, 0.5f, 5), "half-way: the bar stays soft (2 at the dock, 3 at the officer)");
        near(0f, Formats.followBlur(5f, xs, ds, 14, 0.5f, 5), "beyond the last point: the last");
        near(0f, Formats.followBlur(0f, new float[0], new float[0], 14, 0.5f, 5), "no points: none");

        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:["
                + "{id:'dof',image:'graphics/bg.png',parallax:4,depthOfField:{follow:["
                + "  {x:1,focus:'officer'},{x:-1,focus:'room'},{x:0,focus:'background'},{x:0.5,focus:'nobody'}],blur:0.5,max:5},layers:["
                + "  {id:'room',image:'graphics/room.png',parallax:8},{id:'officer',image:'graphics/o.png',parallax:14}]}]}", p);
        T.eq(1, p.all().size(), "one problem (the unknown focus point): " + p.all());
        VisualsDef.Visual v = d.visuals.get(0);
        T.eq("[-1.0, 0.0, 1.0]", arr(v.followX), "points sorted by x, the bad one skipped");
        T.eq("[8.0, 4.0, 14.0]", arr(v.followDepth), "their depths");
        T.yes(Float.isNaN(v.focus), "no fixed focus: it follows the mouse from the start");
        T.eq("x", v.followAxis, "x by default");
    }

    public static void bannerTextAndClearTextParse() throws Exception {
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:["
                + "{id:'w',image:'bg',format:'banner',height:165,bannerText:'wide',clearText:true},"
                + "{id:'r',image:'bg',format:'banner',bannerText:'right',clearText:'all'},"
                + "{id:'n',image:'bg',format:'banner'}]}", p);
        T.yes(p.isEmpty(), "parses cleanly: " + p.all());
        T.eq("wide", d.visuals.get(0).bannerText, "bannerText wide");
        T.eq("keep", d.visuals.get(0).clearText, "clearText true keeps the rule's text");
        T.eq("right", d.visuals.get(1).bannerText, "bannerText right");
        T.eq("all", d.visuals.get(1).clearText, "clearText all");
        T.eq("column", d.visuals.get(2).bannerText, "the text stays in its column by default");
        T.eq(null, d.visuals.get(2).clearText, "no clearing by default");
        Problems q = new Problems();
        VisualsDef e = visuals("{format:1,visuals:[{id:'s',image:'bg',bannerText:'wide',clearText:'some'}]}", q);
        T.eq(2, q.all().size(), "bannerText on a standard picture and an unknown clearText are reported: " + q.all());
        T.eq("keep", e.visuals.get(0).clearText, "an unknown clearText keeps the rule's text");
    }

    /** Saga Forge #99: card titles wrapped by SagaLib, each line aligned, the lines placed in their room. */
    public static void cardTitlesWrapAndAlign() throws Exception {
        TextWrap.Measure m = new TextWrap.Measure() { public float width(String x) { return x.length() * 7f; } };
        T.eq(java.util.Arrays.asList("The Seven of", "Spades, well", "thumbed"), TextWrap.wrap("The Seven of Spades, well thumbed", 88f, m), "wraps at spaces to the width");
        T.eq(java.util.Arrays.asList("Supercalifragilistic", "x"), TextWrap.wrap("Supercalifragilistic x", 50f, m), "a long word gets a line of its own");
        T.eq(java.util.Arrays.asList("a", "b c"), TextWrap.wrap("a\nb c", 88f, m), "a line break breaks");
        near(0f, TextWrap.lineX("left", 40, 88), "left");
        near(24f, TextWrap.lineX("center", 40, 88), "center");
        near(48f, TextWrap.lineX("right", 40, 88), "right");
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:[],cards:[{id:'a',titleAlign:'left',detailAlign:'right',titlePad:2,cards:[{option:'o'}]},{id:'b',titleAlign:'sideways',cards:[{option:'o'}]}]}", p);
        VisualsDef.CardSet a = d.cardSets.get(0), b = d.cardSets.get(1);
        T.eq("left", a.titleAlign, "title align");
        T.eq("right", a.detailAlign, "detail align");
        T.eq(2f, a.titlePad, "title pad");
        T.eq("center", b.titleAlign, "unknown align: center");
        T.yes(p.all().toString().contains("sideways"), "an unknown align is reported");
    }

    public static void cardGamesParse() throws Exception {
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:[],cards:[{id:'hand',replace:true,cardWidth:112,textHeight:24,deal:0.18,detailLine:true,fit:'stretch',"
                + "reveal:{back:'back.png',memory:'$global.game',hold:2,deck:[{image:'a.png',title:'Ace',value:14},{image:'2.png',title:'Two',value:2}]},"
                + "cards:[{option:'c1',faceDown:true,title:'Face down',detail:'Pick one'},{option:'c2',faceDown:true},"
                + "{option:'ace',image:'as.png',value:15,requires:'$global.sleeve',locked:'no ace',hover:{visual:'table',layer:'eyes',to:'show'}}]}]}", p);
        T.yes(p.isEmpty(), "parses cleanly: " + p.all());
        VisualsDef.CardSet s = d.cardSets.get(0);
        T.yes(s.replace, "replace");
        T.eq(112f, s.cardWidth, "card width");
        T.eq(24f, s.textHeight, "text height");
        T.eq(0.18f, s.deal, "deal");
        T.yes(s.detailLine, "detail line");
        T.eq("stretch", s.fit, "fit");
        T.eq("$global.game", s.reveal.memory, "memory key");
        T.eq(2, s.reveal.deck.size(), "deck");
        T.eq(14f, s.reveal.deck.get(0).value, "deck value");
        T.yes(s.cards.get(0).faceDown, "face down");
        T.eq("Pick one", s.cards.get(0).detail, "detail");
        VisualsDef.Card ace = s.cards.get(2);
        T.eq(15f, ace.value, "a face-up card's value");
        T.eq("$global.sleeve", ace.requires, "requires");
        T.eq("eyes", ace.hoverLayer, "hover layer");
        T.eq("show", ace.hoverTo, "hover to");
        Problems q = new Problems();
        visuals("{format:1,visuals:[],cards:[{id:'h',reveal:{back:'b.png',deck:[{image:'a.png',value:1}]},cards:[{option:'x',faceDown:true},{option:'y',faceDown:true}]},"
                + "{id:'k',cards:[{option:'z',faceDown:true}]}]}", q);
        T.eq(2, q.all().size(), "two face-down cards from a deck of one, and a face-down card without a reveal, are reported: " + q.all());
    }

    public static void visualsParse() throws Exception {
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:["
                + "{id:'sq',image:'illustrations:hel_sunspot',format:'square',frame:['rounded','border'],borderColor:'#c0a06080',soft:8},"
                + "{id:'sheet',image:'graphics/x.png',animation:{type:'sheet',columns:4,rows:2,frames:7,fps:12,loop:'pingpong'}},"
                + "{id:'slides',images:['a','b','c'],frame:'tint',animation:{type:'slideshow',hold:3,fade:0.5}},"
                + "{id:'scene',image:'bg',format:'banner',height:260,parallax:6,layers:["
                + "  {id:'face',image:'person:hel_felicette',x:0.8,y:1,anchor:'bottom',scale:1.5,parallax:12},"
                + "  {id:'light',images:['l1','l2'],blend:'additive',opacity:0.75,animation:{type:'frames',fps:4}}]}],"
                + "cards:[{id:'pick',cards:[{option:'o1',title:'One',image:'sq'},{option:'o2',title:'Two'}]},"
                + "{id:'bar',style:'icons',size:48,cards:[{option:'o1',title:'One',image:'item:supplies'}]}]}", p);
        T.yes(p.isEmpty(), "parses cleanly: " + p.all());
        T.eq(4, d.visuals.size(), "four visuals");
        VisualsDef.Visual r = d.visuals.get(0);
        T.eq("square", r.format, "format");
        T.eq(16f, r.radius, "frame rounded: radius 16");
        T.eq(2f, r.border, "frame border: 2");
        T.eq(8f, r.soft, "soft set exactly");
        T.eq("[192, 160, 96, 128]", java.util.Arrays.toString(r.borderColor), "hex colour with alpha");
        T.eq(0f, r.width, "no width: the format's");
        T.eq(7, d.visuals.get(1).frameCount(), "sheet frame count");
        T.eq("pingpong", d.visuals.get(1).loop, "loop");
        T.eq(3, d.visuals.get(2).frameCount(), "slideshow images");
        T.eq(java.util.Arrays.toString(VisualsDef.MEMORY_TINT), java.util.Arrays.toString(d.visuals.get(2).tint), "frame tint gives the memory tint");
        VisualsDef.Visual scene = d.visuals.get(3);
        T.eq(2, scene.layers.size(), "two layers");
        T.eq("camera", scene.parallaxStyle, "parallaxStyle: camera by default");
        VisualsDef.Layer face = scene.layer("face");
        T.eq("bottom", face.anchor, "anchor");
        T.eq(1.5f, face.scale, "scale");
        T.eq(12f, face.parallax, "layer parallax");
        T.eq("stretch", face.fit, "layers stretch by default");
        T.eq("person:hel_felicette", face.images.get(0), "person reference kept as written");
        VisualsDef.Layer light = scene.layer("light");
        T.eq("additive", light.blend, "additive");
        T.eq(0.75f, light.opacity, "opacity");
        T.eq(2, light.frameCount(), "a layer's own animation");
        T.eq(0f, scene.designWidth(), "a banner with no width: layers keep their pixel size");
        T.eq(2, d.cardSets.get(0).cards.size(), "two cards");
        T.eq("icons", d.cardSets.get(1).style, "icon bar");
        T.eq(74f, d.cardSets.get(1).height, "an icon bar is as high as its icons plus a line");
    }

    public static void alignWidenAndNoBackdrop() throws Exception {
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:[{id:'c',image:'a',format:'portrait',align:'outer'},"
                + "{id:'w',image:'a',format:'portrait',widenText:true},{id:'h',image:'a',format:'backdrop'},{id:'x',image:'a',align:'left'}]}", p);
        T.eq("outer", d.visuals.get(0).align, "align outer");
        T.yes(d.visuals.get(1).widenText, "widenText");
        T.eq("center", d.visuals.get(1).align, "align defaults to center");
        T.eq("standard", d.visuals.get(2).format, "backdrop falls back to standard");
        T.eq("center", d.visuals.get(3).align, "unknown align: center");
        String all = p.all().toString();
        T.yes(all.contains("backdrop doesn't work in game") && all.contains("left"), "reported: " + all);
    }

    public static void badVisualsAreReported() throws Exception {
        Problems p = new Problems();
        VisualsDef d = visuals("{format:1,visuals:[{id:'noimg'},{id:'x',image:'a',shape:'circle',format:'oval',frame:'star',fit:'zoom',width:5,"
                + "animation:{type:'sheet',columns:2,rows:2,frames:9},layers:[{id:'l'},{id:'m',image:'b',blend:'screen',anchor:'middle'}]}],"
                + "cards:[{id:'c',shape:'hexagon',style:'tiles',cards:[{title:'no option'}]}]}", p);
        T.eq(1, d.visuals.size(), "the visual without an image is skipped");
        VisualsDef.Visual v = d.visuals.get(0);
        T.eq("standard", v.format, "unknown format falls back to standard");
        T.eq("cover", v.fit, "unknown fit falls back to cover");
        T.eq(16f, v.width, "too small a width is raised");
        T.eq(4, v.frames, "frames capped at the cells");
        T.eq(1, v.layers.size(), "the layer without an image is skipped");
        T.eq("normal", v.layers.get(0).blend, "unknown blend: normal");
        T.eq("center", v.layers.get(0).anchor, "unknown anchor: center");
        T.eq("cards", d.cardSets.get(0).style, "unknown style: cards");
        String all = p.all().toString();
        for (String bit : new String[]{"no image", "cut-out shapes were dropped", "oval", "star", "zoom", "don't fit", "layer \"l\" has no image", "screen", "middle", "tiles", "option"})
            T.yes(all.contains(bit), "reported: " + bit + " in " + all);
    }

    public static void menusParse() throws Exception {
        Problems p = new Problems();
        MenuDef m = MenuDef.parse(new JSONObject("{format:1,id:'hel_shop',title:'Sunleaf Exchange',currency:{kind:'variable',id:'hel_tokens',name:'Purr Tokens'},"
                + "offers:[{id:'a',name:'Supplies',price:5,give:['supplies:20'],stock:2},{id:'b',cost:['hel_sunleaf:3'],gain:1},{id:'c',give:['x:0']}]}"), new JsonReader("test", p));
        T.eq("$global.hel_tokens", m.currencyId, "a variable currency is made a $global key");
        T.eq("hel_shop_closed", m.closeTrigger, "default close trigger");
        T.eq(3, m.offers.size(), "three offers");
        T.eq("[supplies:20]", m.offer("a").give.toString(), "give");
        T.eq(0, m.offer("c").give.size(), "item:0 is rejected");
        String all = p.all().toString();
        T.yes(all.contains("$global") && all.contains("whole number") && all.contains("gives nothing"), "problems: " + all);
        Problems q = new Problems();
        MenuDef doc = MenuDef.parse(new JSONObject("{format:1,id:'log',type:'document',pages:[{title:'Day 1',text:'a\\n\\nb'}]}"), new JsonReader("test", q));
        T.yes(q.isEmpty() && doc.isDocument() && doc.pages.size() == 1, "a document parses: " + q.all());
    }

    static final class FakeWallet implements Exchange.Wallet {
        int money;
        final Map<String, Integer> cargo = new HashMap<String, Integer>();
        final Map<String, Integer> counters = new HashMap<String, Integer>();
        int ships;

        public int currency() { return money; }

        public void addCurrency(int d) { money += d; }

        public int items(String i) { return cargo.containsKey(i) ? cargo.get(i) : 0; }

        public void changeItems(String i, int q) { cargo.put(i, items(i) + q); }

        public void addShip(String v) { ships++; }

        final java.util.List<String> blueprints = new java.util.ArrayList<String>();

        public void addBlueprint(String kind, String id) { blueprints.add(kind + ":" + id); }

        public int taken(String k) { return counters.containsKey(k) ? counters.get(k) : 0; }

        public void setTaken(String k, int n) { counters.put(k, n); }
    }

    public static void exchangeTakesPaysAndRunsOut() throws Exception {
        MenuDef m = MenuDef.parse(new JSONObject("{format:1,id:'shop',currency:{kind:'item',id:'hel_purr_token',name:'Purr Tokens'},"
                + "offers:[{id:'a',price:5,give:['supplies:20'],ships:['hound_Standard'],blueprints:['weapon:hellbore','nope:x'],stock:2},{id:'b',cost:['hel_sunleaf:3'],gain:1}]}"), new JsonReader("test", new Problems()));
        FakeWallet w = new FakeWallet();
        MenuDef.Offer a = m.offer("a"), b = m.offer("b");
        T.eq("Not enough Purr Tokens", Exchange.blocked(m, a, w), "can't pay");
        T.eq("Missing items", Exchange.blocked(m, b, w), "no sunleaf");
        w.money = 12;
        T.yes(Exchange.take(m, a, w), "first purchase");
        T.eq(7, w.money, "paid");
        T.eq(20, w.items("supplies"), "got the supplies");
        T.eq(1, w.ships, "got the ship");
        T.eq("[weapon:hellbore]", w.blueprints.toString(), "got the blueprint (a bad kind is skipped)");
        T.eq(1, Exchange.left(m, a, w), "one left");
        T.yes(Exchange.take(m, a, w), "second purchase");
        T.eq("Sold out", Exchange.blocked(m, a, w), "stock used up");
        T.no(Exchange.take(m, a, w), "a sold-out offer can't be taken");
        T.eq(2, w.money, "nothing paid for the refused one");
        w.cargo.put("hel_sunleaf", 4);
        T.yes(Exchange.take(m, b, w), "redeem");
        T.eq(1, w.items("hel_sunleaf"), "sunleaf handed in");
        T.eq(3, w.money, "token gained");
        T.eq(-1, Exchange.left(m, b, w), "no stock limit");
        T.eq(2, w.taken(MenuDef.takenKey("shop", "a")), "counter in $global");
    }

    public static void contentIndexesVisualsAndMenus() throws Exception {
        Content c = new Content();
        c.add("v", "visuals", "m", "v.json", new JSONObject("{format:1,visuals:[{id:'v1',image:'a'}],cards:[{id:'s1',cards:[{option:'o'}]}]}"));
        c.add("v2", "visuals", "m2", "v2.json", new JSONObject("{format:1,visuals:[{id:'v1',image:'b'}]}"));
        c.add("shop", "menu", "m", "shop.json", new JSONObject("{format:1,id:'shop',offers:[{id:'a',give:['supplies:1']}]}"));
        T.yes(c.visuals.containsKey("v1") && c.cardSets.containsKey("s1") && c.menus.containsKey("shop"), "indexed");
        T.eq("a", c.visuals.get("v1").images.get(0), "the first definition wins");
        T.yes(c.problems.all().toString().contains("already defined"), "the duplicate is reported");
        T.yes(Content.TYPES.contains("visuals") && Content.TYPES.contains("menu"), "known content types");
    }

    /** Task #100: log pages with ids, a gift (button or on reading) and actions run on first read. */
    public static void documentPagesGiveAndAct() throws Exception {
        Problems p = new Problems();
        MenuDef m = MenuDef.parse(new JSONObject("{format:1,id:'log',type:'document',pages:["
                + "{title:'Day 1',text:'a'},"
                + "{id:'schematic',title:'Day 12',gift:{blueprints:['ship:paragon','weapon:hellbore','bogus:x'],items:['supplies:20'],button:'Extract the schematic'}},"
                + "{id:'coords',title:'Day 30',gift:{credits:5000,how:'read'},read:[{op:'set',key:'$global.log_coords',value:'true'},{op:'startQuest',quest:'treasure'}]},"
                + "{id:'empty',gift:{}}]}"), new JsonReader("test", p));
        T.eq("1", m.pages.get(0).id, "a page without an id is numbered");
        T.eq(null, m.pages.get(0).gift, "no gift");
        MenuDef.Gift g = m.pages.get(1).gift;
        T.eq("[ship:paragon, weapon:hellbore]", g.blueprints.toString(), "blueprints (a bad kind is skipped)");
        T.eq("[supplies:20]", g.items.toString(), "items");
        T.eq("button", g.how, "a button by default");
        T.eq("Extract the schematic", g.button, "its words");
        T.eq("read", m.pages.get(2).gift.how, "given on reading");
        T.eq(5000, m.pages.get(2).gift.credits, "credits");
        T.eq(2, m.pages.get(2).read.size(), "two actions on first read");
        T.eq("startQuest", m.pages.get(2).read.get(1).op, "start a quest");
        T.eq(null, m.pages.get(3).gift, "an empty gift is dropped");
        T.eq("$global.sagaforge_menu_log_coords_read", MenuDef.pageKey("log", "coords", "read"), "memory key");
        String all = p.all().toString();
        T.yes(all.contains("bogus:x") && all.contains("nothing in it"), "problems: " + all);
        T.eq("Recovered: 5,000 credits", m.label("recovered", "gift", "5,000 credits"), "label");
    }

    /** Task #100: the menu's own words come from its labels (translatable), with placeholders filled. */
    public static void menuLabels() throws Exception {
        Problems p = new Problems();
        MenuDef m = MenuDef.parse(new JSONObject("{format:1,id:'shop',currency:{kind:'variable',id:'$global.s',name:'Marken'},"
                + "labels:{soldOut:'Ausverkauft',notEnough:'Zu wenig {currency}',page:'Seite {page}/{pages}',bogus:'x'},"
                + "offers:[{id:'a',price:5,give:['supplies:20'],stock:1}]}"), new JsonReader("test", p));
        T.eq("Close", m.label("close"), "an unset label keeps the default");
        T.eq("Seite 2/3", m.label("page", "page", "2", "pages", "3"), "placeholders filled");
        T.yes(p.all().toString().contains("bogus"), "an unknown label is reported: " + p.all());
        FakeWallet w = new FakeWallet();
        T.eq("Zu wenig Marken", Exchange.blocked(m, m.offer("a"), w), "the reason in the menu's words");
        w.money = 9;
        T.yes(Exchange.take(m, m.offer("a"), w), "taken");
        T.eq("Ausverkauft", Exchange.blocked(m, m.offer("a"), w), "sold out in the menu's words");
        T.eq("You have {amount} scrip", MenuDef.parse(new JSONObject("{format:1,id:'x',offers:[{id:'a',gain:1}]}"), new JsonReader("t", new Problems())).label("balance", "currency", "scrip"), "{amount} stays for the highlight");
    }
}
