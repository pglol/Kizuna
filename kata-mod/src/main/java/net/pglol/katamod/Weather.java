package net.pglol.katamod;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandSource;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.List;

/**
 * The town's weather. It goes with the game's own: rain and thunder are when the game says, and a dry day has a sort of its own (fog, a
 * morning mist, a breeze with petals on it, a golden evening), picked from the day's number, so everybody sees the same without being told.
 * /kata weather NAME has one stay; /kata weather auto goes back to the days' own. How it looks: client.WeatherView.
 */
public final class Weather {
    private Weather() {}

    public static final int CLEAR = 0, MIST = 1, FOG = 2, BREEZE = 3, HAZE = 4, RAIN = 5, STORM = 6, SNOW = 7;
    public static final List<String> NAMES = List.of("clear", "mist", "fog", "breeze", "haze", "rain", "storm", "snow");

    /** What's been asked for (-1: the days' own). */
    private static int set = -1;

    public record Now(int kind) implements CustomPayload {
        public static final Id<Now> ID = new Id<>(Identifier.of(KataMod.ID, "weather"));
        public static final PacketCodec<RegistryByteBuf, Now> CODEC = PacketCodec.of((v, b) -> b.writeVarInt(v.kind + 1), b -> new Now(b.readVarInt() - 1));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    static void register() {
        PayloadTypeRegistry.playS2C().register(Now.ID, Now.CODEC);
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> sender.sendPacket(new Now(set)));
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("kata").requires(c -> c.hasPermissionLevel(2)).then(CommandManager.literal("weather")
            .then(CommandManager.argument("kind", StringArgumentType.word()).suggests((c, b) -> CommandSource.suggestMatching(java.util.stream.Stream.concat(NAMES.stream(), java.util.stream.Stream.of("auto")), b)).executes(c -> {
                String n = StringArgumentType.getString(c, "kind");
                int k = NAMES.indexOf(n);
                if (k < 0 && !n.equals("auto")) {
                    c.getSource().sendError(Text.literal("No weather called " + n + " (there's " + String.join(", ", NAMES) + ", auto)"));
                    return 0;
                }
                MinecraftServer s = c.getSource().getServer();
                set = k;
                boolean wet = k >= RAIN;
                s.getOverworld().setWeather(wet ? 0 : 24000, wet ? 24000 : 0, wet, k == STORM);
                for (var p : s.getPlayerManager().getPlayerList()) ServerPlayNetworking.send(p, new Now(k));
                c.getSource().sendFeedback(() -> Text.literal(k < 0 ? "The weather goes its own way again" : "The weather: " + n), true);
                return 1;
            })))));
    }

    private static double luck(long day, int what) {
        long h = (day * 0x9E3779B97F4A7C15L) ^ (what * 0xC2B2AE3D27D4EB4FL);
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return ((h ^ h >>> 31) >>> 11) * 0x1p-53;
    }

    /** How far into a stretch of the day (from, to, in ticks) this is: 0 out of it, 1 well inside, with a minute's easing at each end. */
    private static float in(float t, float from, float to) {
        float k = MathHelper.clamp(Math.min(t - from, to - t) / 1200f, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** How much of each dry sort there is at this time of this world (by its time of day, all its days together). */
    public static void dry(long time, float[] out) {
        java.util.Arrays.fill(out, 0);
        // (a day here runs from noon to noon, so that a night and its morning are one)
        long day = Math.floorDiv(time - 6000, 24000L);
        float t = Math.floorMod(time - 6000, 24000L); // 0 noon, 6000 dusk, 12000 midnight, 18000 dawn
        double sort = luck(day, 1);
        if (sort < .2) out[FOG] = in(t, 14500, 23000); // thick till well into the morning
        else if (sort < .32) out[FOG] = in(t, 6800, 13500) * .8f; // rolls in after dark
        else if (sort < .75) out[MIST] = in(t, 15800, 20500);
        if (luck(day, 2) < .55) out[HAZE] = in(t, 3600, 7400);
        if (luck(day, 3) < .4) out[BREEZE] = Math.max(in(t, 0, 3800), in(t, 20000, 24000 + 1200));
    }

    /** Whether a wet day comes down as snow (one in six). */
    public static boolean cold(long time) { return luck(Math.floorDiv(time - 6000, 24000L), 4) < 1 / 6.0; }
}
