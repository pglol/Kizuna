package net.pglol.kata.client;

import net.minecraft.util.math.MathHelper;
import net.pglol.kata.Finisher;
import net.pglol.kata.rig.Bone;
import net.pglol.kata.rig.Pose;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * The finishers as they're drawn (see Finisher): each a run of keyed shapes for the two bodies in it, both off one clock.
 * A shape is written as short words: f12 (blocks along the line, both from where the striker began), u up, z across;
 * t and w the whole body tipped over (forward) and sideways about the waist, y turned; c, h chest and head (bend, turn,
 * lean); a, l the right and left arm (up, in, out, elbow); r, k the right and left leg (forward, turn, out, knee).
 */
final class FinishForm {
    private FinishForm() {}

    static final int F = 0, U = 1, Z = 2, T = 3, W = 4, Y = 5, C = 6, H = 9, A = 11, L = 15, R = 19, K = 23, N = 41;
    /** What's in their hands (see ArmsForm): the grip, which way it points, the other hand along it; and whether each is held there. */
    static final int G = 27, D = 30, O = 33, G_ON = 34, O_ON = 35;
    /** A weapon spun: how far round it's turned from where d points (degrees, as many turns as it likes), about what; and passed to the other hand (1). */
    static final int S = 36, X = 37, P = 40;

    private static final Map<String, float[]> SHAPES = new HashMap<>();

    static void shape(String name, String is) {
        SHAPES.put(name, words(new float[N], is));
    }

    private static float[] words(float[] v, String is) {
        for (String s : is.trim().split("\\s+")) {
            if (s.isEmpty()) continue;
            int at = switch (s.charAt(0)) {
                case 'f' -> F; case 'u' -> U; case 'z' -> Z; case 't' -> T; case 'w' -> W; case 'y' -> Y;
                case 'c' -> C; case 'h' -> H; case 'a' -> A; case 'l' -> L; case 'r' -> R; case 'k' -> K; case 'g' -> G; case 'd' -> D; case 'o' -> O; case 's' -> S; case 'x' -> X; case 'p' -> P;
                default -> throw new IllegalArgumentException(s);
            };
            String[] n = s.substring(1).split(",");
            for (int i = 0; i < n.length; i++) v[at + i] = Float.parseFloat(n[i]);
            if (at == G) v[G_ON] = 1;
            if (at == O) {
                v[O_ON] = v[O] < -90 ? 0 : 1; // (let go of)
                if (v[O] < -90) v[O] = -3;
            }
        }
        return v;
    }

    static {
        // ---- the one giving it
        shape("guard", "c8,16,0 h2,-12 a-58,12,6,104 l-74,-10,-6,84 r18,0,6,22 k-26,0,-5,26");
        shape("cockL", "c16,-34,6 h-4,26 a-62,14,6,108 l14,0,-26,104 r-20,0,6,38 k14,0,-6,40");           // left hand back at the hip
        shape("bodyL", "f.12 c22,40,8 h-10,-34 a-66,16,6,112 l-70,-14,-18,66 r-34,0,5,46 k26,0,-6,34");    // a shovel hook, left, into the ribs
        shape("cockR", "c4,38,0 h0,-32 a6,0,34,116 l-78,-14,-4,70 r24,0,6,34 k-24,0,-5,34");
        shape("hookR", "f.16 c10,-44,-6 h0,36 a-88,-16,14,42 l-58,-12,-6,118 r30,0,6,30 k-36,0,-5,44");
        shape("sunk", "f.18 c40,46,10 h-26,-38 a34,0,22,62 l-64,-16,-6,104 r-46,0,10,96 k-52,0,-10,104");   // right down under it, the fist by the floor
        shape("rise", "f.32 u.42 c-16,-40,-4 h-26,30 a-166,-14,0,14 l24,0,-24,62 r18,0,6,10 k-46,0,-5,74");
        shape("soar", "f.36 u.85 c-22,-52,-4 h-34,38 a-176,-10,0,2 l34,0,-28,40 r26,0,6,14 k-58,0,-5,92");
        shape("grab", "f.08 c10,0,0 h2,0 a-84,14,0,30 l-84,-14,0,30 r20,0,6,20 k-26,0,-5,28");             // both hands in the collar
        shape("haul", "f.02 c-20,0,0 h-26,0 a-74,12,0,56 l-74,-12,0,56 r24,0,6,18 k-22,0,-5,24");          // drawn back, chin up
        shape("butt", "f.2 c34,0,0 h26,0 a-62,14,0,74 l-62,-14,0,74 r32,0,6,20 k-38,0,-5,46");
        shape("hang", "f.0 c-14,50,-8 h-6,-44 a-158,0,34,82 l-82,-12,0,20 r26,0,8,20 k-30,0,-6,34");       // the right hand gone right up behind the ear, the left still holding on
        shape("drive", "f.42 c62,-42,4 h-8,30 a-52,-10,-4,4 l34,0,-26,50 r28,0,8,44 k-72,0,-8,92");         // and brought all the way down
        shape("cross", "f.5 c18,-56,0 h-4,48 a-92,-46,0,0 l-40,-10,-6,122 r42,0,6,8 k-50,0,-5,54");
        shape("horse", "c10,0,0 h0,0 a34,0,16,112 l34,0,-16,112 r-40,-14,26,72 k-40,14,-26,72");          // low and square, both hands at the hips
        shape("palmR", "f.12 c12,-26,0 h-2,22 a-88,-22,0,4 l26,0,-16,112 r-30,-10,20,56 k-44,10,-20,66");
        shape("palmL", "f.12 c12,26,0 h-2,-22 a26,0,16,112 l-88,22,0,4 r-44,-10,20,66 k-30,10,-20,56");
        shape("gather", "f-.2 c26,40,4 h-14,-34 a30,10,26,104 l-14,-34,-4,96 r-26,0,12,74 k-54,0,-12,70");  // both of them drawn back to the one hip, right down
        shape("twin", "f.42 c20,0,0 h-10,0 a-88,8,0,2 l-88,-8,0,2 r40,0,8,10 k-62,0,-8,68");
        shape("low", "c46,34,0 h-34,-30 a40,0,24,40 l-60,-30,-6,96 r-10,0,16,86 k-70,0,-14,84");            // down over the front knee, about to go
        shape("gone", "c58,-30,0 h-40,28 a-86,-20,20,6 l50,0,-34,20 r58,0,8,12 k-82,0,-8,60");             // through, long and low, the arm still out
        shape("still", "c26,-18,0 h-14,14 a-70,-10,40,10 l36,0,-24,46 r34,0,10,26 k-52,0,-10,66");
        shape("rest", "c4,0,0 h16,0 a4,0,8,14 l4,0,-8,14 r6,0,5,8 k-8,0,-5,10");                         // stood up straight with their back to it
        shape("wind", "y40 c12,30,0 h0,-40 a-40,40,0,90 l-60,-20,-6,96 r-14,0,8,36 k-22,0,-8,40");
        shape("back", "f.1 y-172 c2,-30,-8 h0,40 a-88,-92,0,4 l-50,-20,-6,100 r12,0,10,18 k-18,0,-10,24");   // the turn, their back to them
        shape("lash", "f.22 y-300 c4,-40,-6 h0,-30 a-90,-88,6,0 l40,0,-40,30 r18,0,14,16 k-34,0,-14,40");    // the arm coming round flat after it
        shape("dip", "c30,0,0 h-14,0 a40,0,18,40 l40,0,-18,40 r-44,0,6,92 k-50,0,-6,94");
        shape("axeUp", "f.12 u.1 c-22,0,0 h10,0 a24,0,44,30 l24,0,-44,30 r-156,0,2,4 k14,0,-6,10");         // the leg straight up under the chin
        shape("leap", "f.3 u1.4 c10,0,0 h0,0 a-150,0,16,20 l-150,0,-16,20 r-40,0,5,80 k-20,0,-5,96");
        shape("ball", "f.5 u2.7 t150 c48,0,0 h30,0 a-60,10,8,100 l-60,-10,-8,100 r-112,0,4,124 k-112,0,-4,124");
        shape("heelUp", "f.5 u2.75 t318 c0,0,0 h6,0 a20,0,60,20 l20,0,-60,20 r-150,0,2,4 k-40,0,-6,96");
        shape("heelDown", "f.55 u2.1 t368 c38,0,0 h-10,0 a48,0,50,16 l48,0,-50,16 r-52,0,2,0 k10,0,-6,88");
        shape("knee1", "f.3 t360 c44,0,0 h-20,0 a-30,0,10,20 l46,0,-46,14 r12,0,6,100 k-88,0,-12,92");       // down on one knee, a fist in the floor
        shape("knee1up", "f.3 t360 c14,0,0 h10,0 a-20,0,12,40 l10,0,-14,30 r12,0,6,60 k-52,0,-8,64");
        shape("lowKick", "f.1 y-34 c10,20,-10 h0,20 a30,0,40,30 l-74,-10,-6,90 r-46,0,30,8 k8,0,-8,24");
        shape("kneeUp", "f.34 c-14,0,0 h12,0 a26,0,18,60 l26,0,-18,60 r-118,0,0,118 k12,0,-4,6");
        shape("coil", "f.1 y64 c26,30,0 h-6,-40 a-30,40,0,80 l-50,-30,0,90 r-30,0,8,70 k-40,0,-8,76");
        shape("turn", "f.2 u.42 y-150 w0 c10,-20,0 h0,40 a-40,10,30,60 l-40,-10,-30,60 r-50,0,20,90 k-30,0,-10,70");
        shape("gate", "f.35 u.66 y-296 w-34 c-6,-20,-10 h0,-40 a30,0,60,20 l-30,0,-50,40 r-30,0,86,2 k-10,0,-6,84");  // laid over sideways, the heel coming round level with the head
        shape("gated", "f.4 u.2 y-380 w-6 c14,-16,0 h0,0 a10,0,40,40 l-40,0,-30,70 r-20,0,30,30 k-20,0,-8,50");
        shape("flashUp", "f.2 u.5 t-46 c-16,0,0 h-10,0 a-126,0,46,20 l-126,0,-46,20 r-96,0,2,2 k8,0,-6,60");
        shape("flashOver", "f.05 u1.15 t-200 c-20,0,0 h-20,0 a-150,0,36,20 l-150,0,-36,20 r-30,0,3,10 k-10,0,-5,50");
        shape("flashLand", "f-.1 t-360 c34,0,0 h-10,0 a20,0,30,40 l20,0,-30,40 r-44,0,6,86 k-50,0,-6,88");
        shape("flashEnd", "f-.1 t-360 c8,16,0 h2,-12 a-58,12,6,104 l-74,-10,-6,84 r18,0,6,22 k-26,0,-5,26");
        shape("heelEnd", "f.3 t360 c8,16,0 h2,-12 a-58,12,6,104 l-74,-10,-6,84 r18,0,6,22 k-26,0,-5,26");
        shape("gateEnd", "f.35 y-360 c8,16,0 h2,-12 a-58,12,6,104 l-74,-10,-6,84 r18,0,6,22 k-26,0,-5,26");
        shape("windEnd", "f.2 y-360 c8,16,0 h2,-12 a-58,12,6,104 l-74,-10,-6,84 r18,0,6,22 k-26,0,-5,26");
        // with what's there: a wall, the ground, an arm held out
        shape("scruff", "f.12 c6,-18,0 h4,14 a-92,-6,0,18 l-78,-16,-4,40 r26,0,6,20 k-30,0,-6,30");           // a hand round the back of the neck, the other in the collar
        shape("heave", "f-.02 c-8,34,-4 h-4,-28 a-84,20,10,64 l-60,-14,-8,70 r10,0,8,26 k-24,0,-8,34");         // drawn back to go
        shape("ram", "f.52 c36,-30,2 h-14,22 a-98,-8,0,2 l-70,-6,-10,40 r52,0,6,44 k-54,0,-6,30");          // and through, all of it behind the one arm
        shape("press", "f.5 c30,-26,2 h-8,18 a-92,-8,0,6 l-20,0,-18,46 r46,0,6,42 k-48,0,-6,30");
        shape("wring", "f-.24 c-16,58,-8 h0,-48 a-96,34,14,76 l-40,-10,-20,70 r-6,0,10,40 k-34,0,-10,42");      // right round and back, the weight on the back leg, everything about to go
        shape("grind", "f.58 c44,-34,4 h-18,26 a-104,-10,0,0 l-86,10,-8,30 r60,0,8,52 k-62,0,-8,22");           // leant on, the other hand flat on the wall
        shape("hoist", "f.2 u.1 c-18,-6,0 h-26,10 a-158,-4,0,8 l24,0,-34,50 r20,0,8,24 k-30,0,-8,44");         // up at the end of the arm, clear of the floor
        shape("over", "f.7 c40,-10,0 h14,6 a-20,0,14,30 l6,0,-20,30 r-40,0,10,64 k-10,0,-8,50");              // coming up off them, still looking down
        shape("dust", "f.1 c4,-10,0 h14,10 a-56,-30,0,70 l-50,34,0,76 r10,0,6,12 k-14,0,-6,14");               // stood back off it, a hand brushed against the other
        shape("palmface", "f.2 c10,-34,0 h0,26 a-104,-10,0,6 l-30,0,-16,80 r34,0,6,28 k-40,0,-6,40");          // the whole hand over their face
        shape("lift", "f.34 u.12 c-10,-30,0 h-14,24 a-140,-8,0,10 l10,0,-26,60 r24,0,6,20 k-30,0,-6,40");       // up off their heels by it
        shape("plant", "f.95 c74,-26,0 h-24,20 a-66,-6,0,2 l46,0,-50,30 r-84,0,12,92 k24,0,-8,70");            // down on it, the arm straight, the head under the hand
        shape("reach", "f.14 z-.1 c14,30,0 h0,-26 a-30,10,20,90 l-88,-6,0,8 r24,0,6,22 k-28,0,-6,32");          // the left has them by the wrist
        shape("yank", "f.1 z-.34 c4,-34,0 h0,20 a-20,20,70,20 l10,0,-26,96 r-20,0,8,40 k20,0,-6,30");           // hauled past it; the right arm coming up, straight, at the side
        shape("bar", "f.62 z-.52 c6,-26,-4 h0,34 a-6,-6,92,0 l34,0,-30,60 r-40,0,8,36 k34,0,-6,24");            // stuck straight out across their throat
        shape("barred", "f1.05 z-.52 c14,-52,-2 h0,46 a-20,-10,88,2 l30,0,-30,50 r-46,0,8,44 k40,0,-6,24");
        // ---- the one taking it (f from where they stand, back the way it drives them)
        // Astride them, on the knees: the legs the same all through it, and what the back and the arms do.
        String knelt = " r-34,0,24,124 k-34,0,-24,124", risen = " r-8,0,22,104 k-8,0,-22,104";
        shape("dip", "f.24 c24,-16,0 h-12,14 a-82,-8,0,18 l-20,0,-22,64 r-46,0,10,84 k-16,0,-10,72");         // the knees go, under them
        shape("leap", "f.34 u.6 c-16,22,0 h-22,-14 a-138,2,0,6 l30,0,-38,44 r22,0,10,64 k-34,0,-10,88");       // off the ground with them, at the end of the arm
        shape("top", "f.5 u.8 c-26,32,0 h-16,-22 a-150,2,0,4 l10,0,-50,36 r-10,0,14,92 k-4,0,-14,104");        // and there, a moment, before it's all let go
        shape("fall", "f1.15 u.36 c34,-10,0 h-8,8 a-96,-6,0,2 l-30,0,-48,24 r-44,0,22,100 k-44,0,-22,100");
        shape("astride", "f1.42 c56,-18,0 h-20,14 a-64,-6,0,4 l-18,0,-36,30" + knelt);                       // down either side of them, the arm straight
        shape("upright", "f1.42 c10,0,0 h16,0 a-30,8,10,84 l-30,-8,-10,84" + risen);
        shape("rightUp", "f1.42 c-8,40,4 h20,-32 a-150,0,20,78 l-52,-12,-6,76" + risen);
        shape("rightIn", "f1.42 c48,-30,-4 h-8,24 a-62,-8,0,2 l-4,0,-26,92" + knelt);
        shape("leftUp", "f1.42 c-6,-40,-4 h20,32 a-50,12,6,80 l-150,0,-20,78" + risen);
        shape("leftIn", "f1.42 c48,30,4 h-8,-24 a-4,0,26,92 l-62,8,0,2" + knelt);
        shape("bothUp", "f1.42 c-10,0,0 h16,0 a-154,14,0,16 l-154,-14,0,16" + risen);
        shape("bothIn", "f1.42 c60,0,0 h-14,0 a-64,14,0,2 l-64,-14,0,2 r-40,0,24,130 k-40,0,-24,130");

        shape("out", "c18,8,4 h26,6 a-6,0,8,24 l-10,0,-8,20 r8,0,6,30 k-16,0,-6,32");                       // out on their feet
        shape("outL", "c10,-10,-8 h20,-12 a4,0,12,18 l-4,0,-14,26 r-8,0,6,28 k6,0,-6,30");
        shape("folded", "f.08 u.06 c66,-14,-6 h24,0 a-60,20,0,80 l-60,-20,0,80 r-22,0,6,44 k-26,0,-6,48");
        shape("headL", "f.14 c-4,52,14 h-6,52 a-30,0,50,30 l20,0,-30,20 r14,0,8,30 k-20,0,-6,20");
        shape("headBack", "f.1 c-24,0,0 h-40,0 a-34,0,26,30 l-34,0,-26,30 r12,0,6,26 k-14,0,-6,22");
        shape("headBack2", "f.16 c-30,8,4 h-46,8 a-14,0,34,24 l-20,0,-34,24 r16,0,6,34 k-10,0,-6,40");
        shape("chin", "f.16 u.4 c-38,0,0 h-54,0 a-40,0,52,18 l-40,0,-52,18 r24,0,8,22 k10,0,-8,40");
        shape("held", "f-.04 c-6,0,0 h14,0 a-44,16,0,96 l-44,-16,0,96 r6,0,6,30 k-12,0,-6,34");
        shape("floored", "f.05 c84,0,0 h40,0 a-40,0,30,40 l-40,0,-30,40 r-60,0,10,116 k-56,0,-10,112");
        shape("blown", "f.4 u.25 t-34 c26,0,0 h20,0 a-92,0,20,10 l-92,0,-20,10 r-58,0,8,20 k-50,0,-8,14");
        shape("jolt1", "f.03 c-10,22,4 h-20,18 a-24,0,26,30 l-14,0,-20,30 r8,0,6,26 k-14,0,-6,26");
        shape("jolt2", "f.06 c-12,-22,-4 h-22,-18 a-14,0,20,30 l-24,0,-26,30 r6,0,6,28 k-16,0,-6,24");
        shape("struck", "u.12 c-30,0,0 h-40,0 a-50,0,70,10 l-50,0,-70,10 r10,0,8,16 k-6,0,-8,20");
        shape("spunR", "f.2 y80 u.1 c-6,40,20 h-10,40 a-60,0,60,10 l-40,0,-60,10 r20,0,10,20 k-20,0,-10,16");
        shape("spunL", "f.2 y-80 u.14 w16 c-6,-40,-20 h-10,-40 a-60,0,60,10 l-40,0,-60,10 r20,0,10,20 k-20,0,-10,16");
        shape("tossed", "f.12 u.9 t-30 c-30,0,0 h-44,0 a-60,0,50,14 l-60,0,-50,14 r10,0,8,26 k-4,0,-8,34");
        shape("aloft", "f-.1 u2.15 t-78 c-14,0,0 h-30,0 a-70,0,60,12 l-70,0,-60,12 r-16,0,10,30 k-8,0,-10,24");
        shape("snapped", "f-.05 u1.7 t-86 c44,0,0 h30,0 a-110,0,30,6 l-110,0,-30,6 r-60,0,8,12 k-54,0,-8,10");
        shape("hauled", "f-.02 y120 c20,0,8 h30,0 a-20,0,40,30 l-34,0,-30,40 r20,0,8,30 k-24,0,-8,36");         // spun round by the scruff
        shape("driven", "f.3 u.2 y180 t-52 c10,0,0 h20,0 a-60,0,30,20 l-60,0,-30,20 r20,0,8,30 k-10,0,-8,40");
        shape("in", "f.05 u.42 y180 t-88 c0,0,0 h0,0 a-34,0,26,30 l-28,0,-26,40 r-40,0,8,26 k-28,0,-8,34");     // in to the shoulders, the rest of them hanging out of it
        shape("gripped", "f.02 u.05 c-10,0,0 h-26,0 a-96,14,0,70 l-96,-14,0,70 r8,0,6,20 k-10,0,-6,26");       // both hands at the wrist of the one on their face
        shape("offheels", "f.06 u.34 t-14 c-12,0,0 h-26,0 a-100,14,0,66 l-100,-14,0,66 r-14,0,8,30 k-24,0,-8,40");
        shape("planted", "f.1 u-.56 t-98 c0,0,0 h-10,0 a-20,0,70,20 l-20,0,-70,20 r-34,0,10,40 k-18,0,-10,26");    // on their back, the head in the floor
        shape("pulled", "f-.45 c26,10,0 h20,0 a-88,0,0,6 l20,0,-30,40 r30,0,6,20 k-36,0,-6,50");
        shape("caught", "f-.6 u.12 t-26 c-10,0,0 h30,0 a-70,0,50,20 l-70,0,-50,20 r-50,0,8,14 k-64,0,-8,10");    // the throat stops, the feet don't
        shape("upended", "f-.75 u.3 t-66 c14,0,0 h30,0 a-50,0,70,10 l-50,0,-70,10 r-46,0,10,20 k-60,0,-10,14");
        shape("sat", "f-.85 u-.56 t-14 c18,0,0 h24,0 a28,0,24,10 l28,0,-24,10 r-78,0,16,10 k-84,0,-14,14");       // down on their backside, hands behind them
        shape("buckled", "f.02 c34,18,10 h10,10 a-20,0,30,30 l-30,0,-20,40 r14,0,6,96 k-30,0,-6,64");
    }

    /** A shape at a time (seconds), with anything of it changed. */
    record At(float t, float[] v) { }

    static At at(double t, String shape, String... but) {
        if (!shape.isEmpty() && !SHAPES.containsKey(shape)) throw new IllegalArgumentException("no pose called " + shape);
        float[] v = shape.isEmpty() ? new float[N] : SHAPES.get(shape).clone();
        for (String b : but) words(v, b);
        return new At((float) t, v);
    }

    /** By finisher: the striker's, then the struck one's. (A hit, from Finisher, is at ticks / 20.) */
    private static final Map<String, At[][]> SCENES = new HashMap<>();

    static {
        SCENES.put("skyline", new At[][] {
            {at(0, "guard"), at(.10, "cockL"), at(.20, "bodyL"), at(.29, "bodyL"), at(.36, "cockR"), at(.45, "hookR"), at(.54, "hookR"), at(.72, "sunk"), at(.87, "sunk", "c44,52,12"), at(.95, "rise"), at(1.08, "soar"), at(1.20, "soar", "u.6"), at(1.36, "guard", "f.3")},
            {at(0, "out"), at(.16, "out"), at(.23, "folded"), at(.41, "folded", "u0 c50,-8,0"), at(.49, "headL"), at(.70, "outL", "f.1"), at(.93, "out", "f.08"), at(.98, "chin"), at(1.4, "chin")}});
        SCENES.put("headcrack", new At[][] {
            {at(0, "guard"), at(.14, "grab"), at(.24, "haul"), at(.35, "butt"), at(.41, "butt"), at(.50, "haul"), at(.60, "butt"), at(.68, "butt"), at(.88, "hang"), at(1.02, "hang", "c-20,58,-10 f-.06"), at(1.10, "drive"), at(1.28, "drive", "f.4"), at(1.45, "guard", "f.3")},
            {at(0, "out"), at(.14, "held"), at(.32, "held"), at(.38, "headBack"), at(.52, "held", "h30,0"), at(.57, "held", "h26,0"), at(.63, "headBack2"), at(.86, "outL", "f.0"), at(1.06, "out", "f.0"), at(1.12, "floored"), at(1.5, "floored")}});
        SCENES.put("last_word", new At[][] {
            {at(0, "guard"), at(.10, "cockR"), at(.22, "cockR", "f-.06 c0,46,0"), at(.30, "cross"), at(.44, "cross"), at(.70, "guard", "f.4")},
            {at(0, "out"), at(.27, "out"), at(.33, "headBack2", "u.1"), at(.7, "blown")}});
        SCENES.put("thousand_palms", new At[][] {
            {at(0, "guard"), at(.08, "horse"), at(.15, "palmR"), at(.25, "palmL"), at(.35, "palmR"), at(.45, "palmL"), at(.55, "palmR"), at(.65, "palmL"), at(.75, "palmR"), at(.80, "palmR"), at(1.02, "gather"), at(1.20, "gather", "f-.28 c32,48,6"), at(1.30, "twin"), at(1.46, "twin"), at(1.62, "guard", "f.3")},
            {at(0, "out"), at(.12, "out"), at(.17, "jolt1"), at(.27, "jolt2"), at(.37, "jolt1", "f.07"), at(.47, "jolt2", "f.1"), at(.57, "jolt1", "f.13"), at(.67, "jolt2", "f.16"), at(.77, "jolt1", "f.18"), at(1.0, "out", "f.1"), at(1.28, "outL", "f.06"), at(1.34, "blown"), at(1.6, "blown")}});
        SCENES.put("eye_of_the_storm", new At[][] {
            {at(0, "guard"), at(.16, "low"), at(.38, "low", "c52,38,0 f-.12"), at(.44, "gone", "f1.6"), at(.50, "gone", "f3.7"), at(.74, "still", "f3.7"), at(.98, "still", "f3.7"), at(1.30, "rest", "f3.7"), at(1.70, "rest", "f3.7"), at(1.90, "rest", "f3.7")},
            {at(0, "out"), at(.40, "out"), at(.47, "outL", "h-6,10 c2,14,0"), at(1.12, "outL", "h-2,8 c4,10,0"), at(1.17, "jolt1"), at(1.27, "jolt2"), at(1.37, "struck"), at(1.9, "struck")}});
        SCENES.put("whirlwind", new At[][] {
            {at(0, "guard"), at(.14, "wind"), at(.20, "wind", "y50"), at(.32, "back"), at(.41, "lash"), at(.52, "lash", "y-330"), at(.66, "windEnd"), at(.85, "windEnd")},
            {at(0, "out"), at(.38, "out"), at(.44, "spunL"), at(.85, "spunL")}});
        SCENES.put("moonfall", new At[][] {
            {at(0, "guard"), at(.14, "dip"), at(.25, "axeUp"), at(.34, "axeUp", "u.0 r-140,0,2,10"), at(.44, "dip"), at(.62, "leap"), at(.78, "ball"), at(.93, "heelUp"), at(1.0, "heelDown"), at(1.20, "knee1"), at(1.42, "knee1"), at(1.56, "knee1up"), at(1.70, "heelEnd")},
            {at(0, "out"), at(.23, "out"), at(.30, "tossed"), at(.60, "aloft"), at(.80, "aloft", "u2.3 t-84"), at(.99, "aloft", "u2.1 t-88"), at(1.03, "snapped"), at(1.7, "snapped")}});
        SCENES.put("heavens_gate", new At[][] {
            {at(0, "guard"), at(.11, "coil", "y20"), at(.20, "lowKick"), at(.28, "lowKick"), at(.36, "dip", "f.1"), at(.45, "kneeUp"), at(.55, "kneeUp"), at(.76, "coil"), at(.88, "coil", "y74"), at(.98, "turn"), at(1.06, "gate"), at(1.18, "gated"), at(1.40, "gateEnd")},
            {at(0, "out"), at(.18, "out"), at(.24, "buckled"), at(.42, "buckled"), at(.49, "headBack", "r14,0,6,70 k-10,0,-6,60"), at(.76, "outL", "f.06"), at(1.03, "out", "f.04"), at(1.09, "spunL"), at(1.4, "spunL")}});
        SCENES.put("flash_kick", new At[][] {
            {at(0, "guard"), at(.14, "dip"), at(.20, "dip"), at(.30, "flashUp"), at(.48, "flashOver"), at(.68, "flashLand"), at(.76, "flashLand"), at(.86, "flashEnd")},
            {at(0, "out"), at(.27, "out"), at(.33, "chin"), at(.85, "tossed")}});
        // (Both: a hand on them and they know it; a fight for it; right back, and held there a beat; gone in a flash; dead still as it
        // lands; leant on; and only then let go of.)
        SCENES.put("wall", new At[][] {
            {at(0, "guard"), at(.16, "cockR", "f-.04"), at(.30, "scruff"), at(.36, "scruff", "f.1 c14,-22,0 a-88,-6,0,34"), at(.56, "scruff", "f.06 c2,-8,0 a-90,0,4,48"), at(.84, "heave", "f-.12 c-10,40,-6"), at(1.02, "wring"), at(1.15, "wring", "f-.28 c-18,64,-8 h-2,-54"),
                at(1.23, "ram", "f.22 c12,0,0"), at(1.30, "ram"), at(1.44, "ram", "f.53"), at(1.60, "grind"), at(1.86, "grind", "f.6 c48,-34,4"), at(2.06, "press", "f.46"), at(2.34, "dust", "f-.1"), at(2.52, "dust", "f-.16 h20,18"), at(2.7, "guard", "f0")},
            {at(0, "out"), at(.25, "out"), at(.33, "held", "c14,0,0 h30,0"), at(.46, "gripped", "u0 c4,12,4 h-8,10"), at(.60, "gripped", "u0 c10,-14,-6 h6,-12 r20,0,8,36"), at(.84, "hauled", "f.02 z.16 y96 c30,0,10"), at(1.02, "hauled", "f.0 z.16 y168 c-6,0,0 h-20,0 a-50,0,50,30 l-60,0,-50,30"),
                at(1.15, "hauled", "f-.04 z.12 y176 c-16,0,0 h-34,0 a-70,0,60,20 l-80,0,-60,20"), at(1.23, "driven", "f.12 u.26 t-60"), at(1.30, "in"), at(1.33, "in", "r-74,0,12,40 k-62,0,-12,52"), at(1.44, "in", "r-78,0,14,46 k-66,0,-14,58"), at(1.62, "in", "r6,0,8,14 k-6,0,-8,20"),
                at(1.84, "in", "r-52,0,8,30 k-40,0,-8,36"), at(2.08, "in", "r-22,0,8,20 k-32,0,-8,30"), at(2.36, "in", "r-40,0,8,24 k-28,0,-8,30"), at(2.75, "in", "r-34,0,8,24 k-30,0,-8,34"), at(3.05, "in", "r-34,0,8,24 k-54,0,-8,60"), at(3.2, "in", "r-34,0,8,24 k-28,0,-8,32"), at(3.8, "in", "u.38")}});
        SCENES.put("faceplant", new At[][] {
            {at(0, "guard"), at(.16, "cockR", "f-.02"), at(.30, "palmface"), at(.36, "palmface", "f.26 c16,-38,0"), at(.50, "palmface", "f.2 c4,-26,0 a-100,-6,0,30"), at(.86, "hoist"), at(1.02, "hoist", "f.1 u.12 c-14,20,0 a-140,4,0,6"), at(1.12, "hoist", "f.12 u.2 c-18,26,0 a-146,6,0,4 r-30,0,6,60"),
                at(1.22, "plant", "f.7 u.2 c40,-20,0 a-96,-6,0,2"), at(1.30, "plant"), at(1.46, "plant"), at(1.62, "plant", "f.98 c82,-30,0 h-30,24"), at(1.92, "plant", "f.92 c70,-22,0 h-10,10"), at(2.24, "over"), at(2.46, "rest", "f.4 h34,0"), at(2.7, "guard", "f0")},
            {at(0, "out"), at(.25, "out"), at(.33, "gripped", "f.08 u0 c-16,0,0 h-34,0"), at(.50, "gripped", "u0"), at(.66, "offheels", "f.1 u.14 r-40,0,10,50 k6,0,-10,20"), at(.80, "offheels", "f.12 u.3 r4,0,10,20 k-44,0,-10,56"), at(.94, "offheels", "f.14 u.4 r-46,0,10,54 k2,0,-10,20"), at(1.04, "offheels", "f.14 u.5 t-10 r-6,0,10,24 k-36,0,-10,40"),
                at(1.12, "offheels", "f.12 u.58 t-4 r14,0,10,40 k6,0,-10,50"), at(1.22, "offheels", "f.1 u.24 t-52 r-20,0,14,10 k-10,0,-14,10"), at(1.30, "planted"), at(1.35, "planted", "r-104,0,12,10 k-92,0,-12,8"), at(1.46, "planted", "r-110,0,12,14 k-98,0,-12,12"), at(1.66, "planted", "r-8,0,12,16 k-4,0,-14,10"),
                at(1.78, "planted", "r-26,0,12,34 k-18,0,-14,26"), at(1.94, "planted", "r-10,0,12,18 k-6,0,-14,14"), at(2.3, "planted", "r-12,0,12,20 k-8,0,-14,16"), at(2.44, "planted", "r-34,0,12,52 k-8,0,-14,16"), at(2.6, "planted", "r-12,0,12,20 k-8,0,-14,16"), at(2.9, "planted", "r-12,0,12,20 k-8,0,-14,16")}});
        SCENES.put("all_the_way_down", new At[][] {
            {at(0, "guard"), at(.16, "cockR", "f-.03"), at(.30, "palmface"), at(.40, "palmface", "f.25 c15,-38,0"), at(.60, "palmface", "f.2 c6,-26,0 a-98,-6,0,10"), at(.80, "dip"), at(1.02, "leap", "f.3 u.34 c-4,6,0 a-136,0,0,6"), at(1.16, "leap"),
                at(1.30, "top"), at(1.40, "top", "f.58 u.76 c-22,28,0"), at(1.49, "fall"), at(1.55, "astride"), at(1.64, "astride", "c62,-20,0 h-22,16"), at(1.90, "astride", "c52,-14,0 h-10,10"), at(2.16, "upright", "c20,10,0 h8,-6"),
                at(2.42, "rightUp"), at(2.53, "rightUp", "c-12,46,5 a-156,0,22,84"), at(2.65, "rightIn"), at(2.72, "rightIn", "c50,-32,-4"), at(2.92, "leftUp"), at(2.95, "leftUp", "c-9,-44,-5"), at(3.05, "leftIn"), at(3.14, "leftIn", "c50,32,4"),
                at(3.48, "bothUp"), at(3.70, "bothUp", "c-17,0,0 h20,0 a-158,14,0,20 l-158,-14,0,20"), at(3.85, "bothIn"), at(4.1, "bothIn"), at(4.6, "bothIn", "c56,0,0")},
            {at(0, "out"), at(.24, "out"), at(.34, "gripped", "f.08 u0 c-16,0,0 h-34,0"), at(.56, "gripped", "u0"), at(.80, "gripped", "f.0 u0 c-4,0,0 h-20,0 r-24,0,8,44 k-34,0,-8,50"), at(1.02, "offheels", "f.1 u.5 t-8 r10,0,10,30 k-20,0,-10,56"), at(1.16, "offheels", "f.16 u1.0 t-22 r18,0,10,40 k4,0,-10,62"),
                at(1.30, "offheels", "f.2 u1.3 t-46 r-34,0,14,30 k-16,0,-14,44"), at(1.40, "offheels", "f.2 u1.22 t-62 r-60,0,16,22 k-44,0,-16,34"), at(1.49, "offheels", "f.14 u.3 t-88 r-30,0,14,8 k-18,0,-14,10"), at(1.55, "planted"), at(1.61, "planted", "r-100,0,12,14 k-88,0,-12,10"), at(1.72, "planted", "r-92,0,14,22 k-76,0,-14,20"),
                at(1.92, "planted", "r-8,0,14,16 k-4,0,-14,12"), at(2.06, "planted", "r-22,0,12,32 k-14,0,-14,24"), at(2.24, "planted", "r-8,0,12,18 k-4,0,-14,14"), at(2.65, "planted", "r-8,0,12,18 k-4,0,-14,14"), at(2.74, "planted", "r-34,0,12,44 k-20,0,-14,30"), at(3.05, "planted", "r-12,0,12,22 k-8,0,-14,18"),
                at(3.14, "planted", "r-22,0,12,32 k-36,0,-14,46"), at(3.5, "planted", "r-10,0,12,20 k-8,0,-14,16"), at(3.85, "planted", "r-10,0,12,20 k-8,0,-14,16"), at(3.95, "planted", "r-62,0,14,60 k-52,0,-14,54"), at(4.3, "planted", "r-10,0,14,18 k-6,0,-14,14"), at(4.6, "planted", "r-10,0,14,18 k-6,0,-14,14")}});
        SCENES.put("lariat", new At[][] {
            {at(0, "guard"), at(.15, "reach"), at(.24, "reach", "f.18"), at(.42, "yank"), at(.60, "bar"), at(.78, "barred"), at(1.1, "barred", "a10,0,60,10"), at(1.42, "rest", "f1.05 z-.3"), at(1.65, "guard", "f1.05 z0")},
            {at(0, "out"), at(.20, "out"), at(.40, "pulled", "f-.25"), at(.58, "pulled"), at(.63, "caught"), at(.76, "upended"), at(.92, "sat", "u-.52 c-6,0,0 h-10,0"), at(1.02, "sat", "u-.5 c26,0,0 r-86,0,16,4 k-92,0,-14,6"), at(1.22, "sat"), at(1.34, "sat", "c26,6,4 h34,0"), at(1.52, "planted", "f-.85 t-90 h6,10"), at(1.8, "planted", "f-.85 t-90 h2,14 r-10,0,8,24 k-6,0,-12,10")}});
    }

    static float length(int which) {
        return Finisher.KINDS[which].length() / 20f;
    }

    /** The same shape thrown off the other side. */
    static float[] mirror(float[] v) {
        float[] o = v.clone();
        for (int i : new int[] {Z, W, Y, C + 1, C + 2, H + 1}) o[i] = -v[i];
        for (int i = 0; i < 4; i++) {
            int s = i == 1 || i == 2 ? -1 : 1;
            o[A + i] = v[L + i] * s;
            o[L + i] = v[A + i] * s;
            o[R + i] = v[K + i] * s;
            o[K + i] = v[R + i] * s;
        }
        return o;
    }

    /** A weapon's finishers are in its own file, with the rest of it. */
    private static At[][] scene(int which) {
        Finisher.Kind k = Finisher.KINDS[which];
        return SCENES.computeIfAbsent(k.id(), id -> {
            var set = net.pglol.kata.WeaponMoves.named(k.style());
            for (var e : set.json().getAsJsonArray("finishers")) {
                var o = e.getAsJsonObject();
                if (o.get("id").getAsString().equals(id)) return new At[][] {ArmsForm.keys(set, o.get("by").getAsString()), ArmsForm.keys(set, o.get("on").getAsString())};
            }
            throw new IllegalStateException(id);
        });
    }

    /** Every channel of one of the two, s seconds in. */
    static float[] value(int which, boolean on, float s) {
        At[] run = scene(which)[on ? 1 : 0];
        if (!held(which)) return value(run, s);
        // A body isn't one piece: the legs go first and the rest follows up through it (whoever's being thrown about: the limbs last of
        // all), and nothing starts or stops dead. But what lands, lands: all of that's drawn in to nothing as it does.
        float off = 9;
        for (int i = 1; i < Finisher.KINDS[which].hits().length; i++) off = Math.min(off, Math.abs(s - Finisher.KINDS[which].hits()[i] / 20f - 0.02f));
        float ease = MathHelper.clamp((off - 0.05f) / 0.3f, 0, 1), wide = 0.012f + 0.05f * ease;
        float[] o = new float[N];
        for (int i = -2; i <= 2; i++) {
            float at = s + i * wide / 2, k = i == 0 ? 0.36f : i == 1 || i == -1 ? 0.22f : 0.1f;
            float[] body = value(run, at), legs = value(run, at + (on ? -0.05f : 0.035f) * ease), arms = value(run, at - (on ? 0.045f : 0.02f) * ease), head = value(run, at - 0.03f * ease);
            for (int c = 0; c < N; c++) o[c] += k * (c >= R ? legs : c >= A ? arms : c >= H ? head : body)[c];
        }
        // The strain of it, till it goes.
        float strain = MathHelper.clamp((s - 0.35f) / 0.3f, 0, 1) * MathHelper.clamp((slam(which) - 0.08f - s) / 0.15f, 0, 1);
        o[C] += strain * 1.3f * MathHelper.sin(s * 31 + (on ? 2 : 0));
        o[C + 2] += strain * 0.9f * MathHelper.sin(s * 23);
        return o;
    }

    /** One where a hand's on their head from the grab to well after it's gone in. */
    static boolean held(int which) {
        return Finisher.KINDS[which].stays() > 0 && (Finisher.KINDS[which].hits().length == 2 || Finisher.KINDS[which].arranged());
    }

    static float slam(int which) {
        return Finisher.KINDS[which].hits()[1] / 20f;
    }

    /** How much the hand's on it: closing as it gets there, let go of when they come up off it. */
    static float grip(int which, float s) {
        float in = Finisher.KINDS[which].hits()[0] / 20f, out = slam(which) + (Finisher.KINDS[which].arranged() ? 0.36f : Finisher.KINDS[which].crater() ? 0.72f : 0.78f);
        return ease((s - in + 0.13f) / 0.12f) * (1 - ease((s - out) / 0.2f));
    }

    static float ease(float x) {
        x = MathHelper.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    static float[] value(At[] run, float s) {
        int n = run.length;
        float[] t = new float[n], v = new float[n], o = new float[N];
        for (int i = 0; i < n; i++) t[i] = run[i].t;
        s = MathHelper.clamp(s, 0, t[n - 1]);
        for (int c = 0; c < N; c++) {
            for (int i = 0; i < n; i++) v[i] = run[i].v[c];
            o[c] = FlipForm.key(s, t, v);
        }
        spun(o);
        return o;
    }

    /** How far ahead of the weapon the feet, the hips and the chest are on the way to a hit (seconds), and for how long before it. */
    private static final float FEET = 0.08f, HIPS = 0.07f, CHEST = 0.035f, LED = 0.09f;

    /**
     * A blow, which lands at contact. It's thrown from the ground up: the feet go, then the hips, then the chest, and the hands bring the
     * weapon round last. It's still gaining as it lands (it isn't put down there), goes on past it fast and runs out. The weapon's swung
     * round from one way of pointing to the next, never cut across. At contact it's the key's own shape exactly.
     */
    static float[] value(At[] run, float s, float contact) {
        int n = run.length, hit = 0;
        float[] t = new float[n], v = new float[n], o = new float[N];
        boolean held = false;
        for (int i = 0; i < n; i++) {
            t[i] = run[i].t;
            if (Math.abs(t[i] - contact) < Math.abs(t[hit] - contact)) hit = i;
            held |= run[i].v[G_ON] > 0.5f;
        }
        s = MathHelper.clamp(s, 0, t[n - 1]);
        float ahead = MathHelper.clamp((contact - s) / LED, 0, 1);
        for (int c = 0; c < N; c++) {
            boolean hand = c >= A && c < R || c >= G;
            float lead = hand || c >= H && c < A ? 0 : c == Y || c == T || c == W ? HIPS : c >= C && c < H ? CHEST : FEET;
            for (int i = 0; i < n; i++) v[i] = run[i].v[c];
            o[c] = FlipForm.key(Math.min(s + lead * ahead, t[n - 1]), t, v, hand ? hit : -1, null);
        }
        if (held) {
            Vector3f[] d = new Vector3f[n];
            float[] turned = new float[n];
            boolean[] back = new boolean[n];
            Vector3f was = null;
            for (int i = 0; i < n; i++) {
                d[i] = new Vector3f(run[i].v[D], run[i].v[D + 1], run[i].v[D + 2]).normalize();
                if (i == 0) continue;
                turned[i] = turned[i - 1] + d[i - 1].angle(d[i]);
                Vector3f about = new Vector3f(d[i - 1]).cross(d[i]);
                back[i - 1] = was != null && was.dot(about) < 0; // (it turns back there: it stops first)
                was = about;
            }
            int i = 0;
            while (i < n - 2 && s >= t[i + 1]) i++;
            float all = turned[i + 1] - turned[i], f = all < 1e-3f ? 0 : (FlipForm.key(s, t, turned, hit, back) - turned[i]) / all;
            Vector3f at = new org.joml.Quaternionf().slerp(new org.joml.Quaternionf().rotationTo(d[i], d[i + 1]), f).transform(new Vector3f(d[i]));
            if (at.isFinite()) {
                o[D] = at.x;
                o[D + 1] = at.y;
                o[D + 2] = at.z;
            }
        }
        spun(o);
        return o;
    }

    /** The turn of it put into which way it points, and done with. */
    private static void spun(float[] v) {
        if (v[S] == 0) return;
        Vector3f x = new Vector3f(v[X], v[X + 1], v[X + 2]), d = new Vector3f(v[D], v[D + 1], v[D + 2]);
        if (x.lengthSquared() > 1e-4f) {
            d.rotateAxis((float) Math.toRadians(v[S]), x.normalize().x, x.y, x.z);
            v[D] = d.x;
            v[D + 1] = d.y;
            v[D + 2] = d.z;
        }
        v[S] = 0;
    }

    /** Where the scene has them: along the line, across it (blocks) and up. */
    static float[] place(int which, boolean on, float s) {
        float[] v = value(which, on, s);
        return new float[] {v[F], v[Z], v[U]};
    }

    /** The body, standing where it is and facing down the line (its place is put on after: see Finish). w: how far into it. */
    static void pose(Pose out, int which, boolean on, float s, float w) {
        pose(out, value(which, on, s), w, kneels(which, on, s));
    }

    static boolean kneels(int which, boolean on, float s) {
        return !on && Finisher.KINDS[which].arranged() && s > slam(which) - 0.1f;
    }

    /** A body in this shape; kneeling: its knees may be what it's resting on. */
    static void pose(Pose out, float[] v, float w, boolean kneeling) {
        out.gait = true;
        out.headFollow = w;
        for (int i = 0; i < 3; i++) out.offset[i] *= 1 - w;
        Fluid.toward(out, Bone.ROOT, w, 0, v[Y], 0);
        Fluid.toward(out, Bone.CHEST, w, v[C], v[C + 1], v[C + 2]);
        Fluid.toward(out, Bone.HEAD, w, v[H], v[H + 1] + v[Y], 0);
        limb(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, w, v, A);
        limb(out, Bone.LEFT_ARM, Bone.LEFT_FOREARM, w, v, L);
        limb(out, Bone.RIGHT_LEG, Bone.RIGHT_SHIN, w, v, R);
        limb(out, Bone.LEFT_LEG, Bone.LEFT_SHIN, w, v, K);
        grip(out, v, w);
        // On the floor, the hips are as high as the legs under them hold them (worked out, so nobody floats or sinks).
        float ground = 1 - MathHelper.clamp(v[U] / 0.35f, 0, 1);
        out.offset[1] += w * ground * (12 - Math.max(under(v[R], v[R + 3], kneeling), under(v[K], v[K + 3], kneeling)));
        if (v[T] != 0) Fight.tipAboutWaist(out, new Vector3f(1, 0, 0), v[T] * w);
        if (v[W] != 0) Fight.tipAboutWaist(out, new Vector3f(0, 0, 1), v[W] * w);
        out.headFollow = w;
    }

    /** How far the hips come down (pixels) for the legs under them. */
    static float hips(float[] v) {
        return (1 - MathHelper.clamp(v[U] / 0.35f, 0, 1)) * (12 - Math.max(under(v[R], v[R + 3], false), under(v[K], v[K + 3], false)));
    }

    private static final Vector3f RIGHT = new Vector3f(-5, 2, 0), LEFT = new Vector3f(5, 2, 0);

    /** The hands onto what they're holding: the right on the grip, the left on it further along, as near as it gets. */
    static void grip(Pose out, float[] v, float w) {
        grip(out, v, w, 0);
    }

    /**
     * The same, the weapon in the other hand (left 1, its shape already turned over: see ArmsForm), or on its way from one to the other: they
     * both have it then, and the one lets go as the other's got it.
     */
    static void grip(Pose out, float[] v, float w, float left) {
        left += v[P] - 2 * left * v[P];
        if (w * v[G_ON] < 0.005f) return;
        Vector3f g = new Vector3f(v[G], v[G + 1], v[G + 2]), d = new Vector3f(v[D], v[D + 1], v[D + 2]);
        if (d.lengthSquared() < 1e-6f) d.set(0, -1, 0);
        d.normalize();
        // Turned over (left 1) the left has the grip, and the right's along it.
        Vector3f gr = near(g, RIGHT), gl = near(g, LEFT), r = new Vector3f(gr).lerp(on(gl, d, v[O], RIGHT), left), l = on(gr, d, v[O], LEFT).lerp(gl, left);
        float had = MathHelper.clamp((0.75f - left) / 0.3f, 0, 1), has = MathHelper.clamp((left - 0.25f) / 0.3f, 0, 1);
        var still = new org.joml.Matrix4f();
        // (the elbows well out: a forearm across the front comes round the body, not through it)
        float wr = w * v[G_ON] * Math.max(v[O_ON], had), wl = w * v[G_ON] * Math.max(v[O_ON], has);
        if (wr > 0.005f) Animator.reach(out, Bone.RIGHT_ARM, Bone.RIGHT_FOREARM, RIGHT, r, still, wr, new Vector3f(-1.1f, 1, 0.25f));
        if (wl > 0.005f) Animator.reach(out, Bone.LEFT_ARM, Bone.LEFT_FOREARM, LEFT, l, still, wl, new Vector3f(1.1f, 1, 0.25f));
    }

    /** As far as an arm really goes, to the middle of its hand. */
    private static final float ARM = 10.4f;

    private static Vector3f near(Vector3f at, Vector3f shoulder) {
        Vector3f d = new Vector3f(at).sub(shoulder);
        return d.length() <= ARM ? new Vector3f(at) : d.normalize(ARM).add(shoulder);
    }

    /** The other hand, so far along it from the grip: nearer in, if the arm won't go that far, but always on it. */
    private static Vector3f on(Vector3f g, Vector3f d, float o, Vector3f shoulder) {
        float best = new Vector3f(shoulder).sub(g).dot(d), in = MathHelper.clamp(best, Math.min(o, -3), Math.max(o, 3));
        Vector3f to = new Vector3f(d).mul(o).add(g);
        for (int i = 1; i <= 12 && to.distance(shoulder) > ARM; i++) to.set(d).mul(MathHelper.lerp(i / 12f, o, in)).add(g);
        return to;
    }

    private static void limb(Pose out, Bone upper, Bone lower, float w, float[] v, int at) {
        Fluid.toward(out, upper, w, v[at], v[at + 1], v[at + 2]);
        Fluid.toward(out, lower, w, Math.max(0, v[at + 3]), 0, 0);
    }

    private static float under(float thigh, float knee, boolean kneeling) {
        float down = 6 * MathHelper.cos((float) Math.toRadians(thigh)) + 1.8f;
        return Math.max(kneeling ? down : 0, 6 * MathHelper.cos((float) Math.toRadians(thigh)) + 6 * MathHelper.cos((float) Math.toRadians(thigh + knee)));
    }

    private static boolean left(int which, int hit) {
        Finisher.Kind k = Finisher.KINDS[which];
        var set = net.pglol.kata.WeaponMoves.named(k.style());
        if (set != null) for (var e : set.json().getAsJsonArray("finishers")) {
            var o = e.getAsJsonObject();
            if (o.get("id").getAsString().equals(k.id()) && o.has("left")) for (var n : o.getAsJsonArray("left")) if (n.getAsInt() == hit) return true;
        }
        return false;
    }

    /** Which limb is landing it, for its light: the leg or the arm, by finisher and hit. */
    static int limb(int which, int hit) {
        return switch (Finisher.KINDS[which].id()) {
            case "all_the_way_down" -> hit == 3 ? StrikeGlow.LEFT_ARM : StrikeGlow.RIGHT_ARM;
            case "skyline" -> hit == 0 ? StrikeGlow.LEFT_ARM : StrikeGlow.RIGHT_ARM;
            case "thousand_palms" -> hit % 2 == 0 ? StrikeGlow.RIGHT_ARM : StrikeGlow.LEFT_ARM;
            case "moonfall", "heavens_gate", "flash_kick" -> StrikeGlow.RIGHT_LEG;
            default -> left(which, hit) ? StrikeGlow.LEFT_ARM : StrikeGlow.RIGHT_ARM;
        };
    }
}
