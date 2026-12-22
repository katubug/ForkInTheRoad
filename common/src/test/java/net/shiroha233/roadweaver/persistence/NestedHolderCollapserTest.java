package net.shiroha233.roadweaver.persistence;

import com.mojang.serialization.DynamicOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NestedHolderCollapserTest {
    private static HolderLookup.Provider registries;

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registries = VanillaRegistries.createLookup();
    }

    @Test
    void collapsedSettingsEncodeAndStayStable() {
        NoiseGeneratorSettings broken = withNestedHolder(0.5);
        assertThrows(UnsupportedOperationException.class, () -> encode(broken));

        Tag first = encode(NestedHolderCollapser.collapse(broken));
        assertEquals(first, encode(NestedHolderCollapser.collapse(broken)));
        // still notices different terrain
        assertNotEquals(first, encode(NestedHolderCollapser.collapse(withNestedHolder(0.25))));
    }

    private static Tag encode(NoiseGeneratorSettings settings) {
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        return NoiseGeneratorSettings.DIRECT_CODEC.encodeStart(ops, settings).getOrThrow();
    }

    // same shape lithostitched + dynamic waters leave behind: add(holder(holder(original)), x)
    private static NoiseGeneratorSettings withNestedHolder(double extra) {
        NoiseGeneratorSettings s = registries.lookupOrThrow(Registries.NOISE_SETTINGS)
                .getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
        NoiseRouter r = s.noiseRouter();
        DensityFunction nested = holder(holder(r.finalDensity()));
        NoiseRouter router = new NoiseRouter(r.barrierNoise(), r.fluidLevelFloodednessNoise(),
                r.fluidLevelSpreadNoise(), r.lavaNoise(), r.temperature(), r.vegetation(), r.continents(),
                r.erosion(), r.depth(), r.ridges(), r.initialDensityWithoutJaggedness(),
                DensityFunctions.add(nested, DensityFunctions.constant(extra)),
                r.veinToggle(), r.veinRidged(), r.veinGap());
        return new NoiseGeneratorSettings(s.noiseSettings(), s.defaultBlock(), s.defaultFluid(), router,
                s.surfaceRule(), s.spawnTarget(), s.seaLevel(), s.disableMobGeneration(), s.aquifersEnabled(),
                s.oreVeinsEnabled(), s.useLegacyRandomSource());
    }

    private static DensityFunction holder(DensityFunction function) {
        return new DensityFunctions.HolderHolder(Holder.direct(function));
    }
}
