package net.pglol.kata;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleType;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/**
 * Kata's own particles: nothing of Minecraft's is ever shown in a fight. Sent and spawned like any other (from the server
 * too), and drawn by hand (see client Fx): hot streaks, speed lines, a star, a mote of light, drops, and chunks
 * of whatever the ground's made of. Smoke, ash and embers (PUFF, WISP, SOOT, FLAKE, EMBER) are for someone coming, going
 * or dying, and nothing else: never for a blow.
 */
public final class KataFx {
    private KataFx() {
    }

    public static final SimpleParticleType SPARK = simple("spark"), PUFF = simple("puff"), WISP = simple("wisp"), FLAKE = simple("flake"),
        STAR = simple("star"), MOTE = simple("mote"), DROP = simple("drop"), SOOT = simple("soot"), EMBER = simple("ember"), LINE = simple("line");
    public static final ParticleType<BlockStateParticleEffect> CHUNK = Registry.register(Registries.PARTICLE_TYPE, Identifier.of(KataCore.ID, "chunk"),
        FabricParticleTypes.complex(BlockStateParticleEffect::createCodec, BlockStateParticleEffect::createPacketCodec));

    private static SimpleParticleType simple(String id) {
        return Registry.register(Registries.PARTICLE_TYPE, Identifier.of(KataCore.ID, id), FabricParticleTypes.simple());
    }

    /** (Registered as the class loads.) */
    static void init() {
    }
}
