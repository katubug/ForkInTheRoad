package net.shiroha233.roadweaver.mixin.neoforge.dynamicwaters;

import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.shiroha233.roadweaver.config.ConfigService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// stops dynamic waters cancelling structures that lowland rivers reach
@Pseudo
@Mixin(targets = "com.AdamNew.dynamicwaters.RiverClearance")
public class DWRiverClearanceMixin {
    @Inject(remap = false, method = "clear", at = @At("HEAD"), cancellable = true, require = 0)
    private static void roadweaver$keepStructure(StructureStart start, ChunkGenerator generator, RandomState randomState,
                                                 CallbackInfoReturnable<StructureStart> cir) {
        if (!ConfigService.get().compat().dynamicWatersForceStructures()) return;
        // mineshafts only get pieces trimmed, leave that alone or every corridor blocks the river
        if (start.getStructure().type() == StructureType.MINESHAFT) return;
        cir.setReturnValue(start);
    }
}
