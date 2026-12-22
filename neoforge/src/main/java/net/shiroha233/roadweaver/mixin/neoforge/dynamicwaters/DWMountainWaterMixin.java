package net.shiroha233.roadweaver.mixin.neoforge.dynamicwaters;

import net.shiroha233.roadweaver.config.ConfigService;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.AdamNew.dynamicwaters.HydrologyManager")
public class DWMountainWaterMixin {
    @Inject(remap = false, method = "isNearMountainWater", at = @At("HEAD"), cancellable = true, require = 0)
    private static void roadweaver$keepStructure(int x, int z, int radius, CallbackInfoReturnable<Boolean> cir) {
        if (ConfigService.get().compat().dynamicWatersForceStructures()) {
            cir.setReturnValue(false);
        }
    }
}
