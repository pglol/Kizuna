package net.pglol.katamod.story;

import net.pglol.kata.Looks;
import net.pglol.katamod.Folk;
import net.pglol.katamod.wear.Dye;
import net.pglol.katamod.wear.Persona;

/**
 * The boy who's against the player all through the story: always this one, so whoever needs him takes him from here.
 *
 * He was in the same group as the player, the smallest of it, and looked up to them. Then the player decided they didn't like it there
 * and would do better without them, and left. He thinks that's lame, and he's never forgiven it: it broke the picture he had of them.
 * So he's hurt first and nasty second. He starts things and lets bigger ones finish them; beaten, he's angry, never frightened.
 */
public final class Rival {
    private Rival() {}

    public static final String NAME = "Nishi Yuto";
    /** His look's number (see Looks): his alone, with "young" and "a boy" said in it. */
    public static final int LOOK = Folk.with(Looks.of(0, Looks.FRINGE, 1, 2, Looks.GAKURAN, Looks.RED), Folk.NONE, Folk.YOUNG, Folk.BOYS);
    /** Small for his age, and his voice hasn't broken yet: how high any sound of his is played. */
    public static final float SIZE = 0.9f, VOICE = 1.35f;

    /** As he's drawn: shaggy, near black, the ends gone red; a plaster on his cheek; a red hood out of his uniform. */
    public static Persona persona() {
        Persona p = new Persona();
        p.name = NAME;
        p.build = 0;
        p.skin = 0;
        p.face = 2; // (lined)
        p.eyes = 8;
        p.brows = 2; // (stern)
        p.mouth = SMIRK;
        p.mark = 6;
        p.height = 0;
        p.hair = "wolf_cut";
        p.hairColour = 1;
        p.tip = 11;
        p.dye = Dye.ENDS;
        return p.wear("school_gakuran_hoodie", 0).wear("school_trousers_rolled", 0).wear("school_trainers", 2);
    }

    /** The two upperclassmen he's talked into it for the dream. */
    static final int BIG = Folk.with(Looks.of(2, Looks.SHAVED, 0, 0, Looks.GAKURAN_OPEN, Looks.INK), Folk.NONE, Folk.YOUNG, Folk.BOYS),
        SECOND = Folk.with(Looks.of(1, Looks.SWEPT, 3, 1, Looks.GAKURAN_OPEN, Looks.EARTH), Folk.NONE, Folk.YOUNG, Folk.BOYS);
    private static final int SMIRK = 4, GRIN = 7;

    /** Who it is, if it's one of these: him as he always is, and the two he brings grinning (they're enjoying it). as: what anybody with that look would be given. */
    public static Persona of(int look, Persona as) {
        if (look == LOOK) return persona();
        if (look == BIG) as.mouth = GRIN;
        if (look == SECOND) as.mouth = SMIRK;
        return as;
    }

    // ---- what he says ----

    /** In the face-off: what it's about, and then over to the other two. And the biggest's answer. */
    static final String WHY = "You walked out on us, to do better without us?", HURT = "And I used to look up to you. That's so lame.", OURS = "Our turn? I've been looking forward to this.";
    /** From behind the others, while they fight. */
    static final String[] GOADS = {"Doing better without us, huh?", "What's wrong? You had so much to say!", "Get them! Don't let them breathe!", "This is who I looked up to?", "Go on, walk out on this one too!"};
}
