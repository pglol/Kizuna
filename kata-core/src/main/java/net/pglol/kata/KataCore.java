package net.pglol.kata;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Kata Core: the body, movement and combat core for Kizuna's fighting games. */
public final class KataCore implements ModInitializer {
    public static final String ID = "kata_core";
    public static final Logger LOG = LoggerFactory.getLogger("Kata Core");
    /** No hunger: food stays full (so it never stops anyone running) and there's no hunger bar. */
    public static boolean noHunger = true;
    /** Body physics: a touch less gravity (falls a little slower) and a slightly stronger jump, so a
     *  jump has more air under it without clearing 1.5-block fences (Minecraft: 0.08 and 0.42). */
    public static final double GRAVITY = 0.072, JUMP = 0.48; // about 1.6 blocks: a fighter's spring, not a hop

    public static void body(ServerPlayerEntity p) {
        var g = p.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_GRAVITY);
        if (g != null) g.setBaseValue(GRAVITY);
        var j = p.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_JUMP_STRENGTH);
        if (j != null) j.setBaseValue(JUMP);
        // Falls only start to hurt past 4 blocks (Minecraft: 3).
        var f = p.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_SAFE_FALL_DISTANCE);
        if (f != null) f.setBaseValue(SAFE_FALL);
    }

    public static final double SAFE_FALL = 4;
    /** True only while the server checks a player's movement (see MoveCheckMixin / AirMoveMixin). */
    public static boolean moveCheck;
    /** A caught landing (crouch just before touching down) takes this share of the fall damage. */
    public static final float CAUGHT_DAMAGE = 0.35f;
    private static final java.util.Map<java.util.UUID, Integer> BRACED = new java.util.HashMap<>();

    /** The player pressed crouch while falling (their game says so the moment it happens). */
    public static void brace(ServerPlayerEntity p) {
        BRACED.put(p.getUuid(), p.getServer().getTicks());
        if (BRACED.size() > 512) BRACED.clear();
    }

    private static final java.util.Map<java.util.UUID, Integer> SLAMMED = new java.util.HashMap<>();

    /**
     * The player hit a wall at speed (blocks a tick). Hurts like flying into one with elytra: nothing
     * at a jog, more the harder you hit. Only ever about the player themselves, once a half second.
     */
    public static void impact(ServerPlayerEntity p, double speed) {
        if (hurtBy(p, speed)) Walls.slam(p, speed); // and the wall takes it too
    }

    /** What running into something at that speed does to them (false: they've only just hit something). */
    static boolean hurtBy(ServerPlayerEntity p, double speed) {
        int now = p.getServer().getTicks();
        Integer last = SLAMMED.get(p.getUuid());
        if (last != null && now - last < 10) return false;
        SLAMMED.put(p.getUuid(), now);
        if (SLAMMED.size() > 512) SLAMMED.clear();
        float dmg = (float) (Math.min(speed, 4) * 10 - 3);
        if (dmg > 0.5f && !p.isCreative() && !p.isSpectator()) p.damage(p.getDamageSources().flyIntoWall(), dmg);
        return true;
    }

    /**
     * Their game says they're holding a chain, bars or a rope (or getting up onto one), and there really is
     * one right by them.
     */
    public static boolean holdingThin(ServerPlayerEntity p) {
        int[] m = KataNet.MODES.get(p.getUuid());
        if (m == null || ((m[0] < 16 || m[0] > 20) && m[0] != 1)) return false; // holding on, or vaulting a rail
        var box = p.getBoundingBox().expand(1.5);
        var w = p.getWorld();
        for (net.minecraft.util.math.BlockPos b : net.minecraft.util.math.BlockPos.iterate(net.minecraft.util.math.MathHelper.floor(box.minX), net.minecraft.util.math.MathHelper.floor(box.minY), net.minecraft.util.math.MathHelper.floor(box.minZ),
                net.minecraft.util.math.MathHelper.floor(box.maxX), net.minecraft.util.math.MathHelper.floor(box.maxY), net.minecraft.util.math.MathHelper.floor(box.maxZ))) {
            var blk = w.getBlockState(b).getBlock();
            if (blk instanceof net.minecraft.block.ChainBlock || blk instanceof net.pglol.kata.api.Upright || blk instanceof net.minecraft.block.PaneBlock || blk instanceof net.minecraft.block.FenceBlock
                || blk instanceof net.minecraft.block.WallBlock || blk instanceof net.minecraft.block.RodBlock || blk instanceof net.minecraft.block.FenceGateBlock) return true;
        }
        return false;
    }

    /** Braced in the last half second: the landing is caught. */
    public static boolean braced(ServerPlayerEntity p) {
        Integer at = BRACED.get(p.getUuid());
        return at != null && p.getServer().getTicks() - at <= 10;
    }

    /** A ring of sparring partners round p, all on them, taking turns. */
    private static int spar(ServerPlayerEntity p, int count, int skill) {
        for (int i = 0; i < count; i++) {
            Dummy d = new Dummy(KataEntities.DUMMY, p.getWorld());
            double a = Math.PI * 2 * i / count + p.getRandom().nextDouble() * 0.4;
            double x = p.getX() + Math.cos(a) * 5.5, z = p.getZ() + Math.sin(a) * 5.5;
            int y = p.getWorld().getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
            if (Math.abs(y - p.getY()) > 4) y = (int) Math.floor(p.getY());
            float yaw = (float) Math.toDegrees(Math.atan2(-(p.getX() - x), p.getZ() - z));
            d.refreshPositionAndAngles(x, y, z, yaw, 0);
            d.setCustomName(Text.literal("Sparring partner"));
            d.skill = skill;
            d.respawn = false;
            d.spar = true;
            d.setHome(net.minecraft.util.math.BlockPos.ofFloored(x, y, z));
            p.getWorld().spawnEntity(d);
            d.engage(p, 20 * 120);
        }
        p.sendMessage(Text.literal(count + " sparring partner" + (count == 1 ? "" : "s") + " on you. /kata spar stop to end it."), false);
        return count;
    }

    @Override
    public void onInitialize() {
        KataFx.init();
        Stage.init();
        net.pglol.kata.api.KataApi.init(); // addons built on the core: their styles, animations, modules and code
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata")
            .requires(s -> s.hasPermissionLevel(2))
            .then(CommandManager.literal("dummy").executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                Dummy dummy = new Dummy(KataEntities.DUMMY, p.getWorld());
                net.minecraft.util.math.Vec3d at = p.getPos().add(net.minecraft.util.math.Vec3d.fromPolar(0, p.getYaw()).multiply(2.5));
                dummy.refreshPositionAndAngles(at.x, p.getY(), at.z, p.getYaw() + 180, 0);
                dummy.setCustomName(Text.literal("Training dummy"));
                dummy.training = true;
                p.getWorld().spawnEntity(dummy);
                c.getSource().sendFeedback(() -> Text.literal("Training dummy placed. Right click to guard, R to lock on, left click to punch."), false);
                return 1;
            }))
            // One of their limbs broken (0 the left leg, 1 the right, 2 the left arm, 3 the right, 4 the ribs): for looking at limps and bandages.
            .then(CommandManager.literal("injure").then(CommandManager.argument("part", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 4)).executes(c -> {
                Injuries.injure(c.getSource().getPlayerOrThrow(), 1 << com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "part"));
                return 1;
            })))
            .then(CommandManager.literal("mend").executes(c -> {
                Injuries.mend(c.getSource().getPlayerOrThrow());
                return 1;
            }))
            // What they've got out knocked out of their hand, as a fight does it: for looking at who sees what.
            .then(CommandManager.literal("loose").executes(c -> Disarm.loose(c.getSource().getPlayerOrThrow(), null) ? 1 : 0))
            // Something straight into whoever's asking's own slot for it (what they carry ready, or wear).
            .then(CommandManager.literal("carry").then(CommandManager.argument("item", net.minecraft.command.argument.ItemStackArgumentType.itemStack(reg)).executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                net.minecraft.item.Item i = net.minecraft.command.argument.ItemStackArgumentType.getItemStackArgument(c, "item").getItem();
                net.minecraft.item.ItemStack s = new net.minecraft.item.ItemStack(i, Kit.useKind(new net.minecraft.item.ItemStack(i)) >= 0 ? 8 : 1);
                int to = Kit.fits(p, s) < 0 ? Kit.EXTRA : Kit.fits(p, s);
                if (!Kit.doll(p, to).isEmpty()) p.getInventory().offerOrDrop(Kit.doll(p, to).copy());
                Kit.carry(p, to, s);
                c.getSource().sendFeedback(() -> Text.literal(s.getName().getString() + ": in place"), false);
                return 1;
            })))
            // Fighters sent flying (blocks a tick), or struck as they lie: for looking at falls.
            .then(CommandManager.literal("knock").then(CommandManager.argument("who", net.minecraft.command.argument.EntityArgumentType.entities())
                .then(CommandManager.argument("across", com.mojang.brigadier.arguments.FloatArgumentType.floatArg(0, 3)).then(CommandManager.argument("up", com.mojang.brigadier.arguments.FloatArgumentType.floatArg(0, 3)).executes(c -> {
                    int n = 0;
                    float a = com.mojang.brigadier.arguments.FloatArgumentType.getFloat(c, "across"), u = com.mojang.brigadier.arguments.FloatArgumentType.getFloat(c, "up");
                    for (net.minecraft.entity.Entity e : net.minecraft.command.argument.EntityArgumentType.getEntities(c, "who")) if (e instanceof Dummy || e instanceof ServerPlayerEntity) {
                        net.minecraft.util.math.Vec3d v = net.minecraft.util.math.Vec3d.fromPolar(0, c.getSource().getRotation().y).multiply(a).add(0, u, 0);
                        if (e instanceof Dummy dm) dm.knockdown(v);
                        else Fighting.knockdown(e, v, 3, 3);
                        n++;
                    }
                    return n;
                })))))
            // Sparring: a crowd of fighters on you (the ring, the turns, the sense and the counter, to practise).
            .then(CommandManager.literal("spar")
                .then(CommandManager.literal("stop").executes(c -> {
                    int n = 0;
                    for (net.minecraft.server.world.ServerWorld w : c.getSource().getServer().getWorlds()) {
                        java.util.List<Dummy> all = new java.util.ArrayList<>();
                        for (net.minecraft.entity.Entity e : w.iterateEntities()) if (e instanceof Dummy dm && dm.spar) all.add(dm);
                        for (Dummy dm : all) dm.discard();
                        n += all.size();
                    }
                    int count = n;
                    c.getSource().sendFeedback(() -> Text.literal("Sparring over (" + count + " gone)."), false);
                    return count;
                }))
                .then(CommandManager.argument("count", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 8))
                    .executes(c -> spar(c.getSource().getPlayerOrThrow(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "count"), 2))
                    .then(CommandManager.argument("skill", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 3))
                        .executes(c -> spar(c.getSource().getPlayerOrThrow(), com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "count"),
                            com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "skill"))))))
            .then(CommandManager.literal("dummies").then(CommandManager.literal("clear").executes(c -> {
                // Every dummy in every world (stuck ones, leftover bots).
                int n = 0;
                for (net.minecraft.server.world.ServerWorld w : c.getSource().getServer().getWorlds()) {
                    java.util.List<Dummy> all = new java.util.ArrayList<>();
                    for (net.minecraft.entity.Entity e : w.iterateEntities()) if (e instanceof Dummy dm) all.add(dm);
                    for (Dummy dm : all) dm.discard();
                    n += all.size();
                }
                int count = n;
                c.getSource().sendFeedback(() -> Text.literal("Removed " + count + " dumm" + (count == 1 ? "y." : "ies.")), true);
                return count;
            })))
            // One finisher over and over, to look at (or any: the usual).
            .then(CommandManager.literal("finisher").then(CommandManager.argument("which", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> {
                    b.suggest("any");
                    for (Finisher.Kind k : Finisher.KINDS) b.suggest(k.id());
                    return b.buildFuture();
                })
                .executes(c -> {
                    String which = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "which");
                    Finisher.forced = -1;
                    for (int i = 0; i < Finisher.KINDS.length; i++) if (Finisher.KINDS[i].id().equals(which)) Finisher.forced = i;
                    c.getSource().sendFeedback(() -> Text.literal(Finisher.forced < 0 ? "Finishers: any." : "Finishers: only " + which + "."), false);
                    return 1;
                })
                // This one, now, by whoever's running it, on them.
                .then(CommandManager.argument("on", net.minecraft.command.argument.EntityArgumentType.entity()).executes(c -> {
                    String which = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "which");
                    if (!(c.getSource().getEntity() instanceof net.minecraft.entity.LivingEntity by) || !(net.minecraft.command.argument.EntityArgumentType.getEntity(c, "on") instanceof net.minecraft.entity.LivingEntity t)) return 0;
                    for (int i = 0; i < Finisher.KINDS.length; i++) if (Finisher.KINDS[i].id().equals(which)) Finisher.begin(by, t, i);
                    return 1;
                }))))
            // A clash battle, now, between these two (the first throws first); or how every one is to go, to look at.
            .then(CommandManager.literal("clash")
                .then(CommandManager.argument("by", net.minecraft.command.argument.EntityArgumentType.entity()).then(CommandManager.argument("on", net.minecraft.command.argument.EntityArgumentType.entity()).executes(c -> {
                    boolean ok = net.minecraft.command.argument.EntityArgumentType.getEntity(c, "by") instanceof net.minecraft.entity.LivingEntity by && net.minecraft.command.argument.EntityArgumentType.getEntity(c, "on") instanceof net.minecraft.entity.LivingEntity on
                        && Duel.can(by, on) && Duel.begin(by, on);
                    if (!ok) c.getSource().sendError(Text.literal("They can't, not from here (close together, on their feet, and not just out of one)."));
                    return ok ? 1 : 0;
                })))
                // Two blows met, to look at: /kata clash meet A B "move move"
                .then(CommandManager.literal("meet").then(CommandManager.argument("a", net.minecraft.command.argument.EntityArgumentType.entity()).then(CommandManager.argument("b", net.minecraft.command.argument.EntityArgumentType.entity())
                    .then(CommandManager.argument("with", com.mojang.brigadier.arguments.StringArgumentType.greedyString()).executes(c -> {
                        String[] with = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "with").split(" ");
                        return net.minecraft.command.argument.EntityArgumentType.getEntity(c, "a") instanceof net.minecraft.entity.LivingEntity a && net.minecraft.command.argument.EntityArgumentType.getEntity(c, "b") instanceof net.minecraft.entity.LivingEntity b
                            && Fighting.meet(a, b, with[0], with[with.length - 1]) ? 1 : 0;
                    })))))
                .then(CommandManager.literal("goes").then(CommandManager.argument("how", com.mojang.brigadier.arguments.StringArgumentType.word())
                    .suggests((c, b) -> net.minecraft.command.CommandSource.suggestMatching(new String[] {"any", "first", "second", "nobody"}, b)).executes(c -> {
                        Duel.forced = Math.max(0, java.util.List.of("any", "first", "second", "nobody").indexOf(com.mojang.brigadier.arguments.StringArgumentType.getString(c, "how")));
                        return 1;
                    }))))
            // Everyone close by off balance for ten seconds, to look at being caught like that.
            .then(CommandManager.literal("stumble").executes(c -> {
                var at = c.getSource().getPosition();
                for (var e : c.getSource().getWorld().getEntitiesByClass(net.minecraft.entity.LivingEntity.class, net.minecraft.util.math.Box.of(at, 24, 8, 24), x -> true)) Fighting.offBalance(e, 200);
                return 1;
            }))
            // One ground pummel over and over, to look at (or any: the usual).
            .then(CommandManager.literal("pummel").then(CommandManager.argument("which", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((c, b) -> {
                    b.suggest("any");
                    b.suggest("me");
                    for (Pummel.Kind k : Pummel.KINDS) b.suggest(k.id());
                    return b.buildFuture();
                })
                .executes(c -> {
                    String which = com.mojang.brigadier.arguments.StringArgumentType.getString(c, "which");
                    if (which.equals("me") && c.getSource().getEntity() instanceof net.minecraft.server.network.ServerPlayerEntity me) {
                        Pummel.me(me);
                        return 1;
                    }
                    Pummel.forced = -1;
                    for (int i = 0; i < Pummel.KINDS.length; i++) if (Pummel.KINDS[i].id().equals(which)) Pummel.forced = i;
                    c.getSource().sendFeedback(() -> Text.literal(Pummel.forced < 0 ? "Pummels: any." : "Pummels: only " + which + "."), false);
                    return 1;
                })))
            .then(CommandManager.literal("walls")
                .then(CommandManager.literal("on").executes(c -> {
                    Walls.breaking = true;
                    c.getSource().sendFeedback(() -> Text.literal("Walls break under blows (and grow back)."), true);
                    return 1;
                }))
                .then(CommandManager.literal("off").executes(c -> {
                    Walls.breaking = false;
                    c.getSource().sendFeedback(() -> Text.literal("Walls only crack now."), true);
                    return 1;
                })))
            .then(CommandManager.literal("testzone").executes(c -> {
                ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
                int n = TestZone.build(p);
                c.getSource().sendFeedback(() -> Text.literal("Test zone built (" + n + " blocks). Press O for the pose editor."), false);
                return 1;
            }))));
        KataEntities.init();
        KataNet.register();
        Fighting.register();
        Injuries.register();
        KataItems.register();
        Disarm.register();
        Meditation.register();
        Walls.register();
        Solids.register();
        Kit.GEAR.identifier(); // the gear attachment is registered with the player's data
        Kit.register();
        Vitality.register(); // fighters' health (/gamerule kataHealth)
        Carry.init(); // players carried over to a new world (/carry)
        ServerTickEvents.END_SERVER_TICK.register(Meditation::tick);
        ServerTickEvents.END_SERVER_TICK.register(Kit::tick);
        ServerTickEvents.END_SERVER_TICK.register(Trail::tick);
        ServerTickEvents.END_SERVER_TICK.register(Grapple::tick);
        ServerTickEvents.END_SERVER_TICK.register(Finisher::tick);
        ServerTickEvents.END_SERVER_TICK.register(Pummel::tick);
        ServerTickEvents.END_SERVER_TICK.register(Duel::later);
        ServerTickEvents.END_SERVER_TICK.register(Duel::tick);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> Duel.forget());
        ServerTickEvents.END_SERVER_TICK.register(Dummy::comeBack);
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, s, server) -> Kit.sync(h.getPlayer()));
        Awareness.register();
        Around.register();
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, s, server) -> body(h.getPlayer()));
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldP, newP, alive) -> body(newP));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!noHunger) return;
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                var food = p.getHungerManager();
                if (food.getFoodLevel() < 20) food.setFoodLevel(20);
            }
        });
        LOG.info("Kata Core ready");
    }
}
