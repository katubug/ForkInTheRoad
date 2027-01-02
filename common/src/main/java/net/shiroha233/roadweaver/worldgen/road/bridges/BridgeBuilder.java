package net.shiroha233.roadweaver.worldgen.road.bridges;

import net.shiroha233.roadweaver.worldgen.road.data.RoadBlock;
import net.shiroha233.roadweaver.worldgen.road.data.RoadDataManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.shiroha233.roadweaver.config.ModConfig;
import net.shiroha233.roadweaver.worldgen.road.decoration.system.AboveColumnClearer;
import net.shiroha233.roadweaver.core.model.RoadSegmentPlacement;

/**
 * 桥梁建造器
 */
public final class BridgeBuilder {
    private BridgeBuilder() {}

    public static void placeSegment(WorldGenLevel world,
                                    RoadSegmentPlacement seg,
                                    BlockPos middle,
                                    BlockPos prev,
                                    BlockPos next,
                                    int roadWidth,
                                    int deckY,
                                    int segmentIndex,
                                    RandomSource random,
                                    ModConfig cfg,
                                    boolean placePier,
                                    boolean placeRail) {
        
        BlockState deck = RoadDataManager.block(world, middle, RoadBlock.BRIDGE_DECK);
        for (BlockPos widthPos : seg.positions()) {
            BlockPos deckPos = new BlockPos(widthPos.getX(), deckY, widthPos.getZ());
            world.setBlock(deckPos, deck, 3);
            AboveColumnClearer.clearAboveColumn(world, deckPos.above(), cfg);
        }

        if (placePier) {
            int interval = Math.max(3, cfg.bridgePierInterval());
            if (segmentIndex % interval == 0) {
                placePierUnder(world, middle.getX(), middle.getZ(), deckY - 1, cfg.bridgePierMaxHeight(), cfg.bridgePierWidth());
            }
        }
    }

    private static void placePierUnder(WorldGenLevel world, int x, int z, int fromY, int maxHeight, int pierWidth) {
        BlockState pier = RoadDataManager.block(world, new BlockPos(x, fromY, z), RoadBlock.BRIDGE_PIER);
        int minY = world.getMinBuildHeight();
        int half = Math.max(0, pierWidth - 1);
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                int y = fromY;
                int h = 0;
                while (y >= minY && h < maxHeight) {
                    BlockPos cur = new BlockPos(x + dx, y, z + dz);
                    if (world.getBlockState(cur).isFaceSturdy(world, cur, Direction.UP)) {
                        break;
                    }
                    world.setBlock(cur, pier, 3);
                    y--;
                    h++;
                }
            }
        }
    }
}
