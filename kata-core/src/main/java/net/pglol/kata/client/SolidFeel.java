package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.sound.SoundCategory;
import net.pglol.kata.Solids;
import net.pglol.kata.api.Solid;

/** The screen's side of solids: the ones it can see, going along with the one you stand on, and the sound of your feet on it. */
final class SolidFeel {
    private SolidFeel() {}

    private static double walked;

    static void init() {
        ClientEntityEvents.ENTITY_LOAD.register((e, w) -> { if (e instanceof Solid s) Solids.add(w, s); });
        ClientEntityEvents.ENTITY_UNLOAD.register((e, w) -> { if (e instanceof Solid s) Solids.drop(w, s); });
        Solids.tell = m -> { if (ClientPlayNetworking.canSend(Solids.Met.ID)) ClientPlayNetworking.send(m); };
        // After everything's had its tick: how far it went is known, and the step's drawn smoothly from where you stood before it.
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.world == null || mc.isPaused()) return;
            Solid on = ((Solids.Rider) p).kata$on();
            if (on == null) return;
            walked += Math.hypot(p.getX() - p.prevX, p.getZ() - p.prevZ);
            if (walked > (p.isSprinting() ? 1.5 : 1.0) && p.isOnGround() && !p.isSneaking()) { // (there's no block under you to make the sound)
                walked = 0;
                var g = on.made().getSoundGroup();
                mc.world.playSound(p.getX(), p.getY(), p.getZ(), g.getStepSound(), SoundCategory.PLAYERS, g.getVolume() * 0.12f, g.getPitch() * 0.85f, false);
            }
            Solids.ride(p);
        });
    }
}
