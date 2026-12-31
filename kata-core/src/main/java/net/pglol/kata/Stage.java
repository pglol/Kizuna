package net.pglol.kata;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.Vec3ArgumentType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * A fight arranged move by move, for filming (tools/lab/trailer). An actor is a fighter summoned with Acting:1b: it does nothing of
 * its own. /kata act &lt;who&gt; tells it to, and /kata cue has it told on an exact tick:
 *   cue &lt;tick&gt; &lt;command&gt; (as many as are wanted), then cue go; cue clear drops them.
 *   act &lt;who&gt; strike &lt;move&gt; &lt;on&gt; [power] | guard &lt;from&gt; &lt;ticks&gt; [side] | dodge &lt;from&gt; &lt;way&gt; | go &lt;to&gt; &lt;pace&gt; | leap &lt;to&gt; | doing &lt;what&gt; | calm | gone
 * A strike lands when it lands in any fight: begun its contact time (Move.contact) before the blow's wanted.
 */
public final class Stage {
    /** A street closed for filming: the town sends nobody out meanwhile (/kata street closed, open). */
    public static boolean closed;
    private Stage() {}

    private record Cue(int at, String what, ServerCommandSource by) {}

    private static final List<Cue> CUES = new ArrayList<>();
    private static int begun = -1;

    private static Dummy who(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
        if (EntityArgumentType.getEntity(c, "who") instanceof Dummy d && d.acting()) return d;
        throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(Text.literal("Not an actor (summon it with Acting:1b).")).create();
    }

    private static LivingEntity on(CommandContext<ServerCommandSource> c) throws CommandSyntaxException {
        if (EntityArgumentType.getEntity(c, "on") instanceof LivingEntity l) return l;
        throw EntityArgumentType.ENTITY_NOT_FOUND_EXCEPTION.create();
    }

    private static int strike(CommandContext<ServerCommandSource> c, float power) throws CommandSyntaxException {
        Fighting.Move m = Fighting.byId(StringArgumentType.getString(c, "move"));
        if (m == null) return 0;
        who(c).actStrike(on(c), m, power);
        return 1;
    }

    static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            CUES.clear();
            begun = -1;
        });
        ServerTickEvents.START_SERVER_TICK.register(s -> {
            if (begun < 0) return;
            int t = s.getTicks() - begun;
            // (Taken out first: a cue may give others.)
            List<Cue> now = CUES.stream().filter(q -> q.at <= t).toList();
            CUES.removeAll(now);
            for (Cue q : now) s.getCommandManager().executeWithPrefix(q.by, q.what);
            if (CUES.isEmpty()) begun = -1;
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("cue").requires(s -> s.hasPermissionLevel(2))
                .then(CommandManager.literal("go").executes(c -> {
                    begun = c.getSource().getServer().getTicks() + 1;
                    return CUES.size();
                }))
                .then(CommandManager.literal("clear").executes(c -> {
                    CUES.clear();
                    begun = -1;
                    return 1;
                }))
                .then(CommandManager.argument("tick", IntegerArgumentType.integer(0, 20 * 600)).then(CommandManager.argument("what", StringArgumentType.greedyString()).executes(c -> {
                    if (CUES.size() >= 5000) return 0;
                    CUES.add(new Cue(IntegerArgumentType.getInteger(c, "tick"), StringArgumentType.getString(c, "what"), c.getSource()));
                    return 1;
                }))))
            // The street closed for filming: everyone who isn't in the scene off it, and nobody new till it's opened.
            .then(CommandManager.literal("street").requires(s -> s.hasPermissionLevel(2))
                .then(CommandManager.literal("closed").executes(c -> {
                    closed = true;
                    List<Dummy> off = new ArrayList<>();
                    for (var w : c.getSource().getServer().getWorlds()) for (var e : w.iterateEntities()) if (e instanceof Dummy one && !one.getCommandTags().contains("staged")) off.add(one);
                    off.forEach(Dummy::discard);
                    return off.size();
                }))
                .then(CommandManager.literal("open").executes(c -> {
                    closed = false;
                    return 1;
                })))
            .then(CommandManager.literal("act").requires(s -> s.hasPermissionLevel(2)).then(CommandManager.argument("who", EntityArgumentType.entity())
                .then(CommandManager.literal("strike").then(CommandManager.argument("move", StringArgumentType.string()).then(CommandManager.argument("on", EntityArgumentType.entity())
                    .executes(c -> strike(c, 1))
                    .then(CommandManager.argument("power", FloatArgumentType.floatArg(0, 1)).executes(c -> strike(c, FloatArgumentType.getFloat(c, "power")))))))
                .then(CommandManager.literal("guard").then(CommandManager.argument("on", EntityArgumentType.entity()).then(CommandManager.argument("ticks", IntegerArgumentType.integer(1, 400)).executes(c -> {
                    who(c).actGuard(on(c), IntegerArgumentType.getInteger(c, "ticks"), 1);
                    return 1;
                }).then(CommandManager.argument("side", IntegerArgumentType.integer(0, 3)).executes(c -> {
                    who(c).actGuard(on(c), IntegerArgumentType.getInteger(c, "ticks"), IntegerArgumentType.getInteger(c, "side"));
                    return 1;
                })))))
                .then(CommandManager.literal("dodge").then(CommandManager.argument("on", EntityArgumentType.entity()).then(CommandManager.argument("way", IntegerArgumentType.integer(0, 3)).executes(c -> {
                    who(c).actDodge(on(c), IntegerArgumentType.getInteger(c, "way"));
                    return 1;
                }))))
                .then(CommandManager.literal("go").then(CommandManager.argument("to", Vec3ArgumentType.vec3(false)).then(CommandManager.argument("pace", FloatArgumentType.floatArg(0.02f, 0.6f)).executes(c -> {
                    who(c).actGo(Vec3ArgumentType.getVec3(c, "to"), FloatArgumentType.getFloat(c, "pace"));
                    return 1;
                }))))
                .then(CommandManager.literal("leap").then(CommandManager.argument("to", Vec3ArgumentType.vec3(false)).executes(c -> {
                    who(c).leap(Vec3ArgumentType.getVec3(c, "to"));
                    return 1;
                })))
                .then(CommandManager.literal("doing").then(CommandManager.argument("what", IntegerArgumentType.integer(0, 9)).executes(c -> {
                    who(c).busyWith(IntegerArgumentType.getInteger(c, "what"));
                    return 1;
                })))
                .then(CommandManager.literal("gone").executes(c -> { // (off the set: no body, no puff)
                    who(c).discard();
                    return 1;
                }))
                .then(CommandManager.literal("grab").then(CommandManager.argument("on", EntityArgumentType.entity()).executes(c -> {
                    if (EntityArgumentType.getEntity(c, "who") instanceof Dummy one && EntityArgumentType.getEntity(c, "on") instanceof net.minecraft.entity.LivingEntity other) Grapple.clinch(one, other);
                    return 1;
                })))
                // In a hold: 0 a fist to the ribs, 1 a knee (or either, dragging, a slam), 2 the held one's elbow back, 3 them pulling at it.
                .then(CommandManager.literal("hold").then(CommandManager.argument("what", IntegerArgumentType.integer(0, 3)).executes(c -> {
                    int k = IntegerArgumentType.getInteger(c, "what");
                    if (!(EntityArgumentType.getEntity(c, "who") instanceof net.minecraft.entity.LivingEntity one)) return 0;
                    if (k < 2) Grapple.hit(one, k);
                    else Grapple.struggle(one, k == 2 ? 2 : 0);
                    return 1;
                })))
                .then(CommandManager.literal("calm").executes(c -> {
                    who(c).calm();
                    return 1;
                }))))));
    }
}
