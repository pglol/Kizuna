package net.pglol.katamod;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

/**
 * Running a mat by hand (ops): /kata bout keep|free <mat>, /kata bout match <mat> <aka> <ao> [kind] [best of] [minutes]
 * for any two (players or NPCs), /kata bout bots <mat> <level> <level> [kind] [best of] [minutes] for an exhibition.
 */
final class BoutCommand {
    private BoutCommand() {}

    private static final String[] KINDS = {"official", "knockout", "ippon", "takedown"};

    private static int kind(String s) {
        return switch (s) {
            case "knockout" -> BoutNet.KNOCKOUT;
            case "ippon" -> BoutNet.SUDDEN;
            case "takedown" -> BoutNet.TAKEDOWN;
            default -> BoutNet.OFFICIAL;
        };
    }

    interface Start {
        int run(CommandContext<ServerCommandSource> c, Tournament.Rules r) throws CommandSyntaxException;
    }

    /** ... [kind] [best of] [minutes], after whatever says who's fighting. */
    private static <T extends com.mojang.brigadier.builder.ArgumentBuilder<ServerCommandSource, T>> T rules(T on, Start s) {
        return on.executes(c -> s.run(c, new Tournament.Rules(BoutNet.OFFICIAL, 1, 2)))
            .then(CommandManager.argument("kind", StringArgumentType.word()).suggests((c, b) -> {
                for (String k : KINDS) b.suggest(k);
                return b.buildFuture();
            }).executes(c -> s.run(c, new Tournament.Rules(kind(StringArgumentType.getString(c, "kind")), 1, 2)))
                .then(CommandManager.argument("bestOf", IntegerArgumentType.integer(1, 5)).then(CommandManager.argument("minutes", IntegerArgumentType.integer(1, 5))
                    .executes(c -> s.run(c, new Tournament.Rules(kind(StringArgumentType.getString(c, "kind")), IntegerArgumentType.getInteger(c, "bestOf"),
                        IntegerArgumentType.getInteger(c, "minutes")))))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<ServerCommandSource, String> mat() {
        return CommandManager.argument("mat", StringArgumentType.word()).suggests((c, b) -> {
            for (Arenas.Area a : Arenas.all()) b.suggest(a.name());
            return b.buildFuture();
        });
    }

    private static int said(CommandContext<ServerCommandSource> c, boolean ok, String yes) {
        if (ok) c.getSource().sendFeedback(() -> Text.literal(yes), false);
        else c.getSource().sendError(Text.literal("No such mat, or it's busy."));
        return ok ? 1 : 0;
    }

    private static int keep(CommandContext<ServerCommandSource> c, boolean on) {
        return said(c, Tournament.hold(StringArgumentType.getString(c, "mat"), on), on ? "The mat is kept." : "The mat is free.");
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").then(CommandManager.literal("bout")
            .requires(src -> src.hasPermissionLevel(2))
            .then(CommandManager.literal("keep").then(mat().executes(c -> keep(c, true))))
            .then(CommandManager.literal("free").then(mat().executes(c -> keep(c, false))))
            .then(CommandManager.literal("match").then(mat().then(CommandManager.argument("aka", EntityArgumentType.entity())
                .then(rules(CommandManager.argument("ao", EntityArgumentType.entity()), (c, r) -> {
                    Entity a = EntityArgumentType.getEntity(c, "aka"), b = EntityArgumentType.getEntity(c, "ao");
                    return said(c, a instanceof LivingEntity x && b instanceof LivingEntity y
                        && Tournament.stage(StringArgumentType.getString(c, "mat"), x, y, r, null), "To the marks.");
                })))))
            .then(CommandManager.literal("bots").then(mat().then(CommandManager.argument("akaLevel", IntegerArgumentType.integer(0, 3))
                .then(rules(CommandManager.argument("aoLevel", IntegerArgumentType.integer(0, 3)), (c, r) -> {
                    Tournament.Bout m = Tournament.mat(StringArgumentType.getString(c, "mat"));
                    return said(c, m != null && m.exhibition(IntegerArgumentType.getInteger(c, "akaLevel"), IntegerArgumentType.getInteger(c, "aoLevel"), r), "To the marks.");
                }))))))));
    }
}
