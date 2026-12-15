package lastai.sagalib.test;

import lastai.sagalib.core.Formats;
import lastai.sagalib.core.Pose;
import lastai.sagalib.core.Problems;
import lastai.sagalib.model.VisualsDef;

/** #97 the clock: origins, turn and grow from memory, hands, planes (core/Pose; the same cases in Saga Forge's test/pose.test.ts). */
public final class PoseTests {
    private static void near(float expected, float actual, String what) {
        if (Math.abs(expected - actual) > 1e-3f) throw new AssertionError(what + ": expected " + expected + ", got " + actual);
    }

    public static void anglesGoTheirWay() {
        near(-170f, Pose.wrap180(190f), "wrap");
        near(180f, Pose.wrap180(-180f), "wrap: -180 is 180");
        // from 10 to 350 (counter-clockwise degrees): the short way is 20 back
        near(-10f, Pose.aim(10f, 350f, "short"), "short way");
        near(350f, Pose.aim(10f, 350f, "counter"), "counter-clockwise: the angle grows");
        near(-10f, Pose.aim(10f, 350f, "clockwise"), "clockwise: the angle falls");
        near(-350f, Pose.aim(0f, 10f, "clockwise"), "clockwise the long way");
        near(5f, Pose.aim(5f, 365f, "clockwise"), "already there: no turn");
        near(-370f, Pose.aim(-10f, -370f, "exact"), "exact: a whole turn more");
    }

    public static void handsReadTheDial() {
        // a picture pointing up (points 0): 3 on a 12 clock is a quarter clockwise = -90 counter-clockwise
        near(-90f, Pose.handTurn(3, 12, 0, 360, 0), "3 o'clock");
        // the user's hand points down (180): at 12 it turns half round
        near(180f, Pose.handTurn(0, 12, 0, 360, 180), "a picture pointing down at 12");
        near(90f, Pose.handTurn(3, 12, 0, 360, 180), "... and at 3");
        // a full sweep goes round: 15 on a 12 clock is 3
        near(Pose.handTurn(3, 12, 0, 360, 0) - 360f, Pose.handTurn(15, 12, 0, 360, 0), "goes round");
        // a gauge sweep (240 from -120) stops at its ends
        near(120f, Pose.handTurn(-5, 100, -120, 240, 0), "below 0: at the start");
        near(-120f, Pose.handTurn(150, 100, -120, 240, 0), "over max: at the end");
        near(0f, Pose.handTurn(5, 0, 0, 360, 0), "no max: at the start");
    }

    public static void planesLayTheHandOnTheFace() {
        // a face seen squashed to half its width: 12 is 100 up, 3 is 50 right
        float[] m = Pose.plane(0, -100, 50, 0);
        // a flat point 80 up (y down: -80) lands 80 up; one 80 right lands 40 right
        near(0f, m[0] * 0 + m[2] * -80, "up x");
        near(-80f, m[1] * 0 + m[3] * -80, "up y");
        near(40f, m[0] * 80 + m[2] * 0, "right x");
        near(0f, m[1] * 80 + m[3] * 0, "right y");
        T.yes(Pose.plane(0, 0, 50, 0) == null, "no up: no plane");
        T.yes(Pose.plane(0, -100, 0, 50) == null, "up and right along one line: no plane");
        float[] u = Pose.yUp(m);
        // y up: 80 up is +80
        near(80f, u[1] * 0 + u[3] * 80, "y up");
    }

    public static void originsPlaceTheLayer() {
        // a 20 x 100 hand whose pivot is 90% down, placed at the middle of a 200 x 200 box (y up)
        float[] r = Formats.layerRectAt(0.5f, 0.9f, 0.5f, 0.5f, 20, 100, new float[]{0, 0, 200, 200}, 0, 0);
        near(90f, r[0], "left");
        near(90f, r[1], "bottom: 10 below the pivot (at 100)");
        near(190f, r[3], "top: 90 above it");
    }

    public static void posedLayersParse() throws Exception {
        Problems p = new Problems();
        VisualsDef d = PresentationTests.visuals("{format:1,visuals:[{id:'clock',format:'portrait',image:'a/b.png',layers:["
                + "{id:'hour',type:'hand',image:'a/hand.png',value:'$global.hour',points:180,origin:[0.5,0.12],plane:{up:[-8,-150],right:[110,20]},ease:0.6,turnWay:'clockwise'},"
                + "{id:'gear',image:'a/g.png',turn:'$global.gear_turn',grow:'{$global.gear_size}'},"
                + "{id:'still',image:'a/g.png',turn:45},"
                + "{id:'bad',image:'a/g.png',origin:[1],plane:{up:[0,0],right:[1,0]},turnWay:'sideways'},"
                + "{id:'txt',type:'text',text:'x',turn:30}]}]}", p);
        VisualsDef.Visual v = d.visuals.get(0);
        VisualsDef.Layer hour = v.layers.get(0), gear = v.layers.get(1), still = v.layers.get(2), bad = v.layers.get(3), txt = v.layers.get(4);
        T.yes(hour.isHand() && hour.posed() && hour.dynamic(), "a hand from memory");
        T.eq("12", hour.max, "a hand's max: 12 unless given");
        T.yes(hour.points == 180f && hour.origin[1] == 0.12f && hour.plane[1] == -150f && hour.ease == 0.6f && "clockwise".equals(hour.turnWay), "its pose");
        T.yes(gear.dynamic() && "$global.gear_turn".equals(gear.turn) && "{$global.gear_size}".equals(gear.grow), "turn and grow from memory");
        T.yes(still.posed() && !still.dynamic(), "a fixed turn is posed, not dynamic");
        T.yes(bad.origin == null && bad.plane == null, "bad origin and plane are dropped");
        T.yes(p.has("should be [x, y]: a point of the layer"), "a bad origin");
        T.yes(p.has("don't make a surface"), "a flat plane");
        T.yes(p.has("should be one of [short, clockwise, counter, exact]"), "an unknown way");
        T.yes(txt.turn == null && p.has("turn is for image and hand layers"), "text layers don't turn from memory");
    }
}
