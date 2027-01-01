package net.pglol.kata.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.KataCore;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Testing and filming only (-Dkata.air=true): runs a route by the keys anybody has, turning its head as a
 * person would. The run begins when kata_trace/pilot turns up in the game's folder; it's taken away then. A line is a step:
 *   to x z            run there
 *   walk x z          the same, not running
 *   jump x z          run there and jump
 *   catch x z         look to that chain until it's held
 *   fling x z out     on it: the legs drive it that way, and off it once it's that far past the middle and still going up
 *   drop x z out      the same, but only stepped off
 *   round x z t       on it: that way for so many ticks
 *   land x z          in the air: that way until there's ground
 *   wait t            stand
 */
final class Pilot {
    private Pilot() {}

    private record Step(String what, double x, double z, double n) { }

    private static final List<Step> STEPS = new ArrayList<>();
    private static int at, since;
    private static double turn;

    static void init() {
        if (!Reach.TELL) return;
        Path file = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("kata_trace/pilot");
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (mc.player == null) return;
            if (mc.player.age % 5 == 0 && Files.exists(file)) { // (a new one takes over from one that's not done)
                STEPS.clear();
                try {
                    for (String l : Files.readAllLines(file)) {
                        String[] a = l.trim().split("\\s+");
                        if (a[0].isEmpty() || a[0].startsWith("#")) continue;
                        boolean wait = a[0].equals("wait");
                        STEPS.add(new Step(a[0], wait ? 0 : Double.parseDouble(a[1]), wait ? 0 : Double.parseDouble(a[2]), wait ? Double.parseDouble(a[1]) : a.length > 3 ? Double.parseDouble(a[3]) : 0));
                    }
                    Files.delete(file);
                } catch (Exception e) {
                    KataCore.LOG.warn("[pilot] {}", e.toString());
                    STEPS.clear();
                }
                at = since = 0;
            }
            if (STEPS.isEmpty()) return;
            if (at >= STEPS.size()) {
                keys(mc, false, false, false);
                STEPS.clear();
                KataCore.LOG.info("[pilot] done");
                return;
            }
            step(mc, mc.player, STEPS.get(at));
        });
    }

    private static void step(MinecraftClient mc, ClientPlayerEntity p, Step s) {
        Vec3d pos = p.getPos(), to = new Vec3d(s.x - pos.x, 0, s.z - pos.z);
        boolean swinging = Rigging.of(p) == Rigging.Mode.SWING, next = false, jump = false, go = true, run = true;
        since++;
        switch (s.what) {
            case "to", "walk" -> {
                next = to.length() < 0.7;
                run = s.what.equals("to");
            }
            case "jump" -> next = jump = to.length() < 0.45 && p.isOnGround();
            case "catch" -> next = swinging;
            case "round" -> next = since > s.n;
            case "fling", "drop" -> {
                Swing.Chain c = Swing.on;
                if (c == null) next = true;
                else {
                    Vec3d way = new Vec3d(s.x - c.pivot().x, 0, s.z - c.pivot().z).normalize(), off = pos.subtract(c.pivot());
                    jump = off.x * way.x + off.z * way.z > s.n && pos.y > p.prevY + 0.04 && since > 4;
                    if (jump && s.what.equals("drop")) go = false;
                }
            }
            case "land" -> next = p.isOnGround() && since > 3;
            default -> {
                go = false;
                next = since > s.n;
            }
        }
        if (go && to.lengthSquared() > 0.05) {
            // The head comes round quickly at first and settles: never a snap.
            double want = MathHelper.wrapDegrees(Math.toDegrees(Math.atan2(-to.x, to.z)) - p.getYaw());
            turn += (MathHelper.clamp(want * 0.3, -14, 14) - turn) * 0.5;
            p.setYaw(p.getYaw() + (float) turn);
            p.setPitch(p.getPitch() + (4 - p.getPitch()) * 0.1f);
        }
        keys(mc, go, go && run, jump);
        if (next) {
            KataCore.LOG.info("[pilot] {} {} {} done at {} after {} ticks, {}", s.what, s.x, s.z, pos, since, Rigging.of(p));
            at++;
            since = 0;
        }
    }

    private static void keys(MinecraftClient mc, boolean forward, boolean sprint, boolean jump) {
        mc.options.forwardKey.setPressed(forward);
        mc.options.sprintKey.setPressed(sprint);
        mc.options.jumpKey.setPressed(jump);
    }
}
