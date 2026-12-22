package net.shiroha233.roadweaver.persistence;

import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

// lithostitched can leave a HolderHolder inside another one, which can't be encoded
final class NestedHolderCollapser {
    private NestedHolderCollapser() {}

    // returns a copy, the real worldgen settings stay as they are
    static NoiseGeneratorSettings collapse(NoiseGeneratorSettings s) {
        return new NoiseGeneratorSettings(
                s.noiseSettings(), s.defaultBlock(), s.defaultFluid(),
                s.noiseRouter().mapAll(NestedHolderCollapser::unwrap),
                s.surfaceRule(), s.spawnTarget(), s.seaLevel(),
                s.disableMobGeneration(), s.aquifersEnabled(), s.oreVeinsEnabled(), s.useLegacyRandomSource());
    }

    private static DensityFunction unwrap(DensityFunction function) {
        if (function instanceof DensityFunctions.HolderHolder outer
                && outer.function().kind() == Holder.Kind.DIRECT
                && outer.function().value() instanceof DensityFunctions.HolderHolder inner) {
            return inner;
        }
        return function;
    }
}
