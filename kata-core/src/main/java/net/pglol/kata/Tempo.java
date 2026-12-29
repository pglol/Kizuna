package net.pglol.kata;

import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Whose fight it is. Partly who's better, partly how it's been going the last few seconds: every blow landed, met, slipped or
 * parried moves it, and with nothing happening it drifts back. Whoever has it sets the pace: an NPC with it walks the other
 * one down, picks when it starts and stays in; one without it gives ground and waits its chance (see Dummy); and a guard
 * put up in time by whoever has it turns the other one away on their heels (see Fighting).
 */
public final class Tempo {
    private Tempo() {}

    private static final class Form {
        float v;
        int at;
    }

    private static final Map<UUID, Form> FORMS = new HashMap<>();

    /** How it's been going for them lately: -1 (all of it on them) to 1. */
    static float form(LivingEntity e) {
        Form f = FORMS.get(e.getUuid());
        return f == null || e.getServer() == null ? 0 : f.v * (float) Math.exp(-Math.max(0, e.getServer().getTicks() - f.at) / 110.0);
    }

    static void mark(LivingEntity e, float by) {
        if (e.getServer() == null) return;
        if (FORMS.size() > 1024) FORMS.clear();
        float now = form(e);
        Form f = FORMS.computeIfAbsent(e.getUuid(), k -> new Form());
        f.v = MathHelper.clamp(now + by, -1, 1);
        f.at = e.getServer().getTicks();
    }

    /** Something between the two of them went one's way. */
    static void swing(LivingEntity to, LivingEntity from, float by) {
        mark(to, by);
        mark(from, -by);
    }

    /** How good they are, as an NPC's skill goes (a player: a good one, till the fight says otherwise). */
    static float grade(LivingEntity e) {
        return e instanceof Dummy d ? d.skill : 1.8f;
    }

    /** Whose it is between these two: 1 all `a`'s, -1 all `b`'s. */
    public static float command(LivingEntity a, LivingEntity b) {
        return MathHelper.clamp(0.22f * (grade(a) - grade(b)) + 0.5f * (form(a) - form(b)) + 0.3f * (Fighting.poise(a) - Fighting.poise(b)), -1, 1);
    }

    static void clear() {
        FORMS.clear();
    }
}
