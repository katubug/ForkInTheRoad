package net.shiroha233.roadweaver.compat.dynamicwaters;

import com.AdamNew.dynamicwaters.FarLand;
import com.AdamNew.dynamicwaters.HydrologyManager;
import net.minecraft.server.level.ServerLevel;
import net.shiroha233.roadweaver.config.ConfigService;
import net.shiroha233.roadweaver.terrain.api.ExternalWater;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public final class DynamicWatersCompat implements ExternalWater.Source {
    private static final Logger LOGGER = LoggerFactory.getLogger("roadweaver");

    private DynamicWatersCompat() {}

    public static void init() {
        ExternalWater.register(new DynamicWatersCompat());
        LOGGER.info("Dynamic Waters Compat Loaded");
    }

    @Override
    public boolean cancelsStructures() {
        return !ConfigService.get().compat().dynamicWatersForceStructures();
    }

    @Override
    public ExternalWater.Waterline at(ServerLevel level, int x, int z, int ground) {
        if (!ConfigService.get().compat().dynamicWatersBridges()) return null;
        // not set up for this world yet
        if (HydrologyManager.getGlobalGenerator() == null) return null;
        int[] water = FarLand.column(level, level.getChunkSource().getGenerator(),
                level.getChunkSource().randomState(), x, z, 1, ground);
        // dry = river cut with no water in it
        return water == null || water[1] == FarLand.DRY ? null : new ExternalWater.Waterline(water[0], water[1]);
    }
}
