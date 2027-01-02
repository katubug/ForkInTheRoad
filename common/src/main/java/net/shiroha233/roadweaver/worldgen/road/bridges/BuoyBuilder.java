package net.shiroha233.roadweaver.worldgen.road.bridges;

import net.shiroha233.roadweaver.worldgen.road.data.RoadBlock;
import net.shiroha233.roadweaver.worldgen.road.data.RoadDataManager;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.shiroha233.roadweaver.config.ModConfig;
import net.shiroha233.roadweaver.worldgen.road.decoration.system.AboveColumnClearer;

/**
 * 浮标建造器
 */
public final class BuoyBuilder {
    private BuoyBuilder() {}

    public static void placeBuoy(WorldGenLevel world,
                                BlockPos center,
                                int seaLevel,
                                RandomSource random,
                                ModConfig cfg) {
        if (world == null || center == null) return;
        BlockPos basePos = new BlockPos(center.getX(), seaLevel, center.getZ());
        BlockPos postPos = basePos.above();
        BlockPos lightPos = basePos.above(2);

        world.setBlock(basePos, RoadDataManager.block(world, basePos, RoadBlock.BUOY_BASE), 3);
        world.setBlock(postPos, RoadDataManager.block(world, basePos, RoadBlock.BUOY_POST), 3);
        world.setBlock(lightPos, RoadDataManager.block(world, basePos, RoadBlock.BUOY_LIGHT), 3);

        AboveColumnClearer.clearAboveColumn(world, lightPos.above(), cfg);
    }
}
